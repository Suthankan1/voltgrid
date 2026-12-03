import { createCipheriv, createDecipheriv, createHash, randomBytes } from "node:crypto";
import { isIP } from "node:net";

type Parameter = string | number | Buffer;
type Row = Record<string, unknown>;
type Connection = {
  query<T extends Row>(sql: string, parameters?: Parameter[]): Promise<{ rows: T[] }>;
};
type Pool = Connection & { connect(): Promise<Connection & { release(destroy?: boolean): void }> };
type AuthRecord = { expiresAt: number };
type Kind = "login" | "session";
type Application = "driver" | "operator";
type Envelope = { expires_at: Date; key_id: string; ciphertext: Buffer; revision: string };

const keyId = /^[A-Za-z0-9._-]{1,64}$/;
const handlePattern = /^[A-Za-z0-9_-]{43}$/;

function unavailable() {
  return new Error("Shared browser authentication is unavailable");
}

export function readSharedSessionConfig(
  app: Application,
  localOidc: boolean,
  env: NodeJS.ProcessEnv = process.env,
) {
  const prefix = `VOLTGRID_${app.toUpperCase()}_SESSION_`;
  const url = env[`${prefix}DATABASE_URL`];
  const keyring = env[`${prefix}KEYS`];
  const activeKey = env[`${prefix}ACTIVE_KEY`];
  const ca = env[`${prefix}DATABASE_CA`];
  if (!url && !keyring && !activeKey && !ca) {
    if (env.NODE_ENV === "production" && !localOidc) throw unavailable();
    return undefined;
  }

  try {
    if (!url || !keyring || !activeKey) throw unavailable();
    const database = new URL(url);
    if (
      !["postgres:", "postgresql:"].includes(database.protocol)
      || !database.hostname || !database.username || !database.password
      || !/^\/[A-Za-z0-9_-]+$/.test(database.pathname)
      || database.search || database.hash
    ) throw unavailable();

    const source = JSON.parse(keyring);
    if (!source || typeof source !== "object" || Array.isArray(source)) throw unavailable();
    const keys = new Map<string, Buffer>();
    for (const [id, value] of Object.entries(source)) {
      if (!keyId.test(id) || typeof value !== "string" || !handlePattern.test(value)) throw unavailable();
      const key = Buffer.from(value, "base64url");
      if (key.length !== 32 || key.toString("base64url") !== value) throw unavailable();
      keys.set(id, key);
    }
    if (!keys.has(activeKey)) throw unavailable();

    const host = database.hostname.replace(/^\[|\]$/g, "");
    const plaintext = localOidc && !ca && ["127.0.0.1", "::1", "localhost"].includes(host);
    if (!localOidc && isIP(host)) throw unavailable();
    return {
      app,
      activeKey,
      keys,
      pool: {
        host,
        port: database.port ? Number(database.port) : 5432,
        user: decodeURIComponent(database.username),
        password: decodeURIComponent(database.password),
        database: database.pathname.slice(1),
        ssl: plaintext ? false as const : { rejectUnauthorized: true as const, ...(ca ? { ca } : {}) },
        max: 8,
        connectionTimeoutMillis: 3000,
        idleTimeoutMillis: 30_000,
        options: "-c lock_timeout=15000 -c statement_timeout=18000 -c idle_in_transaction_session_timeout=20000",
        application_name: `voltgrid-${app}-bff`,
      },
    };
  } catch {
    throw unavailable();
  }
}

function handleHash(handle: string) {
  return createHash("sha256").update(handle, "ascii").digest();
}

export function createPostgresAuthStore<Login extends AuthRecord, Session extends AuthRecord>(
  pool: Pool,
  config: NonNullable<ReturnType<typeof readSharedSessionConfig>>,
) {
  function boundData(kind: Kind, hash: Buffer, id: string) {
    return Buffer.from(JSON.stringify(["voltgrid-bff-envelope-v1", config.app, kind, hash.toString("hex"), id]));
  }

  function seal(kind: Kind, hash: Buffer, record: AuthRecord) {
    const nonce = randomBytes(12);
    const cipher = createCipheriv("aes-256-gcm", config.keys.get(config.activeKey)!, nonce);
    cipher.setAAD(boundData(kind, hash, config.activeKey));
    const encrypted = Buffer.concat([cipher.update(JSON.stringify(record), "utf8"), cipher.final()]);
    return Buffer.concat([nonce, cipher.getAuthTag(), encrypted]);
  }

  function open<T extends AuthRecord>(kind: Kind, hash: Buffer, row: Omit<Envelope, "expires_at" | "revision">) {
    const key = config.keys.get(row.key_id);
    if (!key) throw unavailable();
    const { ciphertext } = row;
    const decipher = createDecipheriv("aes-256-gcm", key, ciphertext.subarray(0, 12));
    decipher.setAAD(boundData(kind, hash, row.key_id));
    decipher.setAuthTag(ciphertext.subarray(12, 28));
    return JSON.parse(Buffer.concat([decipher.update(ciphertext.subarray(28)), decipher.final()]).toString("utf8")) as T;
  }

  function ttl(expiresAt: number, max: number) {
    return Math.min(max, Math.ceil((expiresAt - Date.now()) / 1000));
  }

  async function access<T>(operation: () => Promise<T>): Promise<T> {
    try {
      return await operation();
    } catch {
      // Driver errors may contain connection or SQL parameter details.
      throw unavailable();
    }
  }

  async function withLock<T>(operation: (client: Connection) => Promise<T>) {
    const client = await pool.connect();
    let destroy = false;
    try {
      await client.query("BEGIN ISOLATION LEVEL READ COMMITTED");
      const result = await operation(client);
      await client.query("COMMIT");
      return result;
    } catch (error) {
      try {
        await client.query("ROLLBACK");
      } catch {
        destroy = true;
      }
      throw error;
    } finally {
      client.release(destroy);
    }
  }

  return {
    async issueLogin(record: Login) {
      return access(async () => {
        const handle = randomBytes(32).toString("base64url");
        const hash = handleHash(handle);
        await pool.query("SELECT voltgrid_bff.issue_login($1,$2,$3,$4)", [
          hash, ttl(record.expiresAt, 300), config.activeKey, seal("login", hash, record),
        ]);
        return handle;
      });
    },
    async takeLogin(handle: string) {
      if (!handlePattern.test(handle)) return;
      return access(async () => {
        const hash = handleHash(handle);
        const result = await pool.query<Envelope>("SELECT * FROM voltgrid_bff.take_login($1)", [hash]);
        const row = result.rows[0];
        if (row) return { ...open<Login>("login", hash, row), expiresAt: row.expires_at.getTime() };
      });
    },
    async discardLogin(handle: string) {
      if (!handlePattern.test(handle)) return;
      await access(() => pool.query("SELECT count(*) FROM voltgrid_bff.take_login($1)", [handleHash(handle)]));
    },
    async issueSession(record: Session) {
      return access(async () => {
        const handle = randomBytes(32).toString("base64url");
        const hash = handleHash(handle);
        await pool.query("SELECT voltgrid_bff.purge_expired_sessions()");
        await pool.query("SELECT voltgrid_bff.issue_session($1,$2,$3,$4)", [
          hash, ttl(record.expiresAt, 28800), config.activeKey, seal("session", hash, record),
        ]);
        return handle;
      });
    },
    async readSession(handle: string) {
      if (!handlePattern.test(handle)) return;
      return access(async () => {
        const hash = handleHash(handle);
        const result = await pool.query<Envelope>("SELECT * FROM voltgrid_bff.read_session($1)", [hash]);
        const row = result.rows[0];
        if (row) return { ...open<Session>("session", hash, row), expiresAt: row.expires_at.getTime() };
      });
    },
    async updateSession<T>(
      handle: string,
      change: (current: Session) => Promise<{ value: T; save?: Session; revoke?: boolean }>,
    ) {
      if (!handlePattern.test(handle)) return;
      return access(() => withLock(async client => {
        const hash = handleHash(handle);
        const result = await client.query<Envelope>("SELECT * FROM voltgrid_bff.lock_session($1)", [hash]);
        const row = result.rows[0];
        if (!row) return;
        const decision = await change({ ...open<Session>("session", hash, row), expiresAt: row.expires_at.getTime() });
        if (decision.save) {
          const result = await client.query<{ rotated: boolean }>(
            "SELECT voltgrid_bff.rotate_envelope($1,$2,$3,$4) AS rotated",
            [hash, row.revision, config.activeKey, seal("session", hash, decision.save)],
          );
          if (!result.rows[0]?.rotated) return;
        }
        if (decision.revoke) await client.query("SELECT voltgrid_bff.revoke_grant($1)", [hash]);
        return decision.value;
      }));
    },
    async revokeSession(handle: string) {
      if (!handlePattern.test(handle)) return;
      return access(async () => {
        await pool.query("SELECT voltgrid_bff.revoke_grant($1)", [handleHash(handle)]);
      });
    },
    async collectRevokedSession(handle: string) {
      if (!handlePattern.test(handle)) return;
      return access(async () => {
        const hash = handleHash(handle);
        const result = await pool.query<Envelope>("SELECT * FROM voltgrid_bff.take_revoked_envelope($1)", [hash]);
        const row = result.rows[0];
        if (row) return open<Session>("session", hash, row);
      });
    },
  };
}
