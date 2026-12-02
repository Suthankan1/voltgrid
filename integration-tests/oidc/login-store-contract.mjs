import assert from "node:assert/strict";
import { spawn } from "node:child_process";
import { once } from "node:events";
import { mkdtempSync, readdirSync, rmSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import path from "node:path";
import { test } from "node:test";

const peer = `
  const [moduleUrl, dir] = process.argv.slice(1);
  const { createDirectoryAuthStore } = await import(moduleUrl);
  const store = createDirectoryAuthStore(2, dir);
  process.once("message", id => {
    process.send(store.take(id) ?? null);
    process.disconnect();
  });
  process.send("ready");
`;

export async function testLoginStore(moduleUrl) {
  const { createMemoryAuthStore, createDirectoryAuthStore } = await import(moduleUrl);

  test("memory take consumes a current record once and discards expired records", () => {
    const store = createMemoryAuthStore(1);
    const record = { expiresAt: Date.now() + 60_000, state: "fixture-state" };
    const id = store.create(record);
    assert.deepEqual(store.take(id), record);
    assert.equal(store.take(id), undefined);
    const expired = store.create({ expiresAt: 0 });
    assert.equal(store.take(expired), undefined);
    assert.equal(store.get(expired), undefined);
  });

  test("one of two processes receives the directory record", { timeout: 10_000 }, async t => {
    const dir = mkdtempSync(path.join(tmpdir(), "voltgrid-login-take-"));
    t.after(() => rmSync(dir, { recursive: true, force: true }));
    const store = createDirectoryAuthStore(1, dir);
    const record = { expiresAt: Date.now() + 60_000, state: "fixture-state" };
    const id = store.create(record);
    const peers = [0, 1].map(() => {
      const child = spawn(process.execPath, ["--input-type=module", "-e", peer, moduleUrl.href, dir], {
        stdio: ["ignore", "ignore", "inherit", "ipc"],
      });
      t.after(() => child.kill());
      return child;
    });
    await Promise.all(peers.map(child => once(child, "message")));
    const results = Promise.all(peers.map(child => once(child, "message")));
    for (const child of peers) child.send(id);
    const records = (await results).map(([record]) => record);
    assert.deepEqual(records.filter(value => value !== null), [record]);
    assert.equal(records.filter(value => value === null).length, 1);
    assert.equal(store.get(id), undefined);
    assert.deepEqual(readdirSync(dir), []);
  });

  test("directory take removes expired and unreadable records", t => {
    const dir = mkdtempSync(path.join(tmpdir(), "voltgrid-login-expiry-"));
    t.after(() => rmSync(dir, { recursive: true, force: true }));
    const store = createDirectoryAuthStore(1, dir);
    assert.equal(store.take(store.create({ expiresAt: 0 })), undefined);
    const id = store.create({ expiresAt: Date.now() + 60_000 });
    writeFileSync(path.join(dir, id + ".json"), "{");
    assert.throws(() => store.take(id), SyntaxError);
    assert.equal(store.take(id), undefined);
    assert.deepEqual(readdirSync(dir), []);
    writeFileSync(path.join(dir, ".take-interrupted.json"), JSON.stringify({ expiresAt: 0 }));
    const next = store.create({ expiresAt: Date.now() + 60_000 });
    assert.deepEqual(readdirSync(dir), [next + ".json"]);
  });
}
