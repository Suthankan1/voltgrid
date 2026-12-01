import { randomBytes } from "node:crypto";
import { mkdirSync, readdirSync, readFileSync, renameSync, unlinkSync, writeFileSync } from "node:fs";
import path from "node:path";

export type AuthRecord = { expiresAt: number };

export type AuthStore<T extends AuthRecord> = {
  create(record: T): string;
  get(id: string): T | undefined;
  save(id: string, record: T): boolean;
  delete(id: string): void;
};

function newId() {
  return randomBytes(32).toString("base64url");
}

export function createMemoryAuthStore<T extends AuthRecord>(capacity: number): AuthStore<T> {
  const records = new Map<string, T>();

  function removeExpired(now: number) {
    for (const [id, record] of records) {
      if (record.expiresAt <= now) records.delete(id);
    }
  }

  return {
    create(record) {
      if (records.size >= capacity) removeExpired(Date.now());
      if (records.size >= capacity) throw new Error("Authentication store is full");
      const id = newId();
      records.set(id, record);
      return id;
    },
    get(id) {
      const record = records.get(id);
      if (record && record.expiresAt > Date.now()) return record;
      records.delete(id);
    },
    save(id, record) {
      if (!records.has(id)) return false;
      if (record.expiresAt <= Date.now()) {
        records.delete(id);
        return false;
      }
      records.set(id, record);
      return true;
    },
    delete(id) {
      records.delete(id);
    },
  };
}

/**
 * Durable shared store: one JSON file per opaque handle under `directory`.
 * Safe for multiple operator processes sharing a volume (atomic rename writes).
 * Tokens never leave the server; the browser still holds only the opaque id.
 */
export function createDirectoryAuthStore<T extends AuthRecord>(
  capacity: number,
  directory: string,
): AuthStore<T> {
  mkdirSync(directory, { recursive: true });

  function fileFor(id: string) {
    if (!/^[A-Za-z0-9_-]+$/.test(id)) throw new Error("Invalid authentication handle");
    return path.join(directory, `${id}.json`);
  }

  function read(id: string): T | undefined {
    try {
      const record = JSON.parse(readFileSync(fileFor(id), "utf8")) as T;
      if (!record || typeof record.expiresAt !== "number") {
        unlinkSync(fileFor(id));
        return;
      }
      if (record.expiresAt <= Date.now()) {
        unlinkSync(fileFor(id));
        return;
      }
      return record;
    } catch (error) {
      if ((error as NodeJS.ErrnoException).code === "ENOENT") return;
      throw error;
    }
  }

  function writeAtomic(id: string, record: T) {
    const target = fileFor(id);
    const temp = path.join(directory, `.${id}.${process.pid}.${randomBytes(4).toString("hex")}.tmp`);
    writeFileSync(temp, JSON.stringify(record), { encoding: "utf8", mode: 0o600 });
    renameSync(temp, target);
  }

  function removeExpired(now: number) {
    for (const name of readdirSync(directory)) {
      if (!name.endsWith(".json") || name.startsWith(".")) continue;
      try {
        const record = JSON.parse(readFileSync(path.join(directory, name), "utf8")) as AuthRecord;
        if (!record || typeof record.expiresAt !== "number" || record.expiresAt <= now) {
          unlinkSync(path.join(directory, name));
        }
      } catch {
        try {
          unlinkSync(path.join(directory, name));
        } catch {
          // Ignore reclaim races between processes.
        }
      }
    }
  }

  function activeCount() {
    return readdirSync(directory).filter((name) => name.endsWith(".json") && !name.startsWith(".")).length;
  }

  function exists(id: string) {
    try {
      readFileSync(fileFor(id));
      return true;
    } catch {
      return false;
    }
  }

  return {
    create(record) {
      if (activeCount() >= capacity) removeExpired(Date.now());
      if (activeCount() >= capacity) throw new Error("Authentication store is full");
      const id = newId();
      writeAtomic(id, record);
      return id;
    },
    get(id) {
      return read(id);
    },
    save(id, record) {
      if (!exists(id)) return false;
      if (record.expiresAt <= Date.now()) {
        try {
          unlinkSync(fileFor(id));
        } catch {
          // Expired reclaim.
        }
        return false;
      }
      writeAtomic(id, record);
      return true;
    },
    delete(id) {
      try {
        unlinkSync(fileFor(id));
      } catch (error) {
        if ((error as NodeJS.ErrnoException).code !== "ENOENT") throw error;
      }
    },
  };
}

export function createAuthStore<T extends AuthRecord>(
  capacity: number,
  options?: { directory?: string },
): AuthStore<T> {
  const directory = options?.directory?.trim();
  if (directory) return createDirectoryAuthStore<T>(capacity, directory);
  return createMemoryAuthStore<T>(capacity);
}
