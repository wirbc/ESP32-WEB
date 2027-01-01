import { describe, it, expect } from "vitest";
import app from "../src/index";

class FakeDb {
  users = new Map<string, any>();
  attempts: string[] = [];
  prepare(sql: string) {
    let args: any[] = [];
    const stmt: any = {
      bind: (...values: any[]) => { args = values; return stmt; },
      first: async () => {
        if (sql.includes("COUNT(*) n FROM auth_attempts")) return { n: this.attempts.filter(x => x === args[0]).length };
        if (sql.includes("FROM users WHERE email=?")) return this.users.get(args[0]) ?? null;
        if (sql.includes("FROM users WHERE id=?")) return [...this.users.values()].find(x => x.id === args[0]) ?? null;
        return null;
      },
      all: async () => ({ results: [] }),
      run: async () => {
        if (sql.includes("INSERT INTO auth_attempts")) this.attempts.push(args[0]);
        if (sql.includes("INSERT INTO users")) this.users.set(args[1], { id: args[0], email: args[1], password_hash: args[2], password_salt: args[3] });
        return { meta: { changes: 1 } };
      },
    };
    return stmt;
  }
  batch = async () => [];
}
const env = (DB = new FakeDb(), AUTH_SECRET = "unit-test") => ({ DB, AUTH_SECRET, APP_VERSION: "1.0.0" }) as any;
const request = (path: string, init?: RequestInit) => new Request(`https://unit${path}`, init);

describe("Worker API", () => {
  it("returns public health and update metadata", async () => {
    const e = env();
    expect((await (await app.fetch(request("/api/health"), e)).json() as any).ok).toBe(true);
    expect((await (await app.fetch(request("/api/app/latest"), e)).json() as any).latestVersion).toBe("1.0.0");
    expect((await (await app.fetch(request("/api/app/latest"), e)).json() as any).packageName).toBe("com.esp32controlhub.app");
    expect((await app.fetch(request("/api/firmware/latest?board=esp32dev"), e)).status).toBe(200);
    expect((await app.fetch(request("/api/firmware/latest?board=../private"), e)).status).toBe(400);
  });
  it("requires a signed user session for user APIs", async () => {
    const r = await app.fetch(request("/api/devices"), env());
    expect(r.status).toBe(401);
  });
  it("handles malformed and oversized bodies", async () => {
    const malformed = await app.fetch(request("/api/auth/register", { method: "POST", body: "{" }), env());
    const large = await app.fetch(request("/api/auth/register", { method: "POST", headers: { "content-length": "20000" }, body: "x" }), env());
    expect(malformed.status).toBe(400);
    expect(large.status).toBe(413);
  });
  it("registers and logs in with a salted password hash and expiring session", async () => {
    const e = env();
    const payload = JSON.stringify({ email: "owner@example.invalid", password: ["a", "long", "unit", "test", "password"].join("-") });
    const created = await app.fetch(request("/api/auth/register", { method: "POST", headers: { "content-type": "application/json" }, body: payload }), e);
    const account = await created.json() as any;
    expect(created.status).toBe(201);
    expect(account.user.email).toBe("owner@example.invalid");
    expect(account.accessToken).toContain(".");
    const login = await app.fetch(request("/api/auth/login", { method: "POST", headers: { "content-type": "application/json" }, body: payload }), e);
    expect(login.status).toBe(200);
    const me = await app.fetch(request("/api/auth/me", { headers: { authorization: `Bearer ${account.accessToken}` } }), e);
    expect((await me.json() as any).user.id).toBe(account.user.id);
    const changed = await app.fetch(request("/api/auth/me", { headers: { authorization: `Bearer ${account.accessToken}tampered` } }), e);
    expect(changed.status).toBe(401);
  });
  it("rejects missing worker auth configuration without opening protected routes", async () => {
    const r = await app.fetch(request("/api/auth/register", { method: "POST", body: "{}" }), ({ DB: new FakeDb(), AUTH_SECRET: undefined, APP_VERSION: "1.0.0" } as any));
    expect(r.status).toBe(503);
  });
  it("requires release credentials before publishing firmware or Android metadata", async () => {
    const firmware = await app.fetch(request("/api/admin/firmware", { method: "POST", body: "{}" }), env());
    const android = await app.fetch(request("/api/admin/app", { method: "POST", body: "{}" }), env());
    expect(firmware.status).toBe(401);
    expect(android.status).toBe(401);
  });
  it("requires device credentials to write update history", async () => {
    const r = await app.fetch(request("/api/device/updates", { method: "POST", body: JSON.stringify({ version: "1.0.0", status: "validated", detail: "ok" }) }), env());
    expect(r.status).toBe(401);
  });
});
