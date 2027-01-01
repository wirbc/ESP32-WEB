import { describe, it, expect } from "vitest";
import { readFileSync } from "node:fs";
import { resolve } from "node:path";

describe("D1 migrations", () => {
  it("keeps the OTA and release migration additive and preserves existing rows", () => {
    const sql = readFileSync(resolve(process.cwd(), "../migrations/0003_releases_ota.sql"), "utf8").toUpperCase();
    expect(sql).toContain("ALTER TABLE FIRMWARE_VERSIONS ADD COLUMN BOARD");
    expect(sql).toContain("CREATE TABLE FIRMWARE_UPDATE_HISTORY");
    expect(sql).toContain("CREATE TABLE APP_VERSIONS");
    expect(sql).not.toMatch(/\bDROP\s+TABLE\b/);
    expect(sql).not.toMatch(/\bDELETE\s+FROM\b/);
  });
  it("adds explicit published or withdrawn state for catalog entries", () => {
    const sql = readFileSync(resolve(process.cwd(), "../migrations/0004_release_status.sql"), "utf8").toLowerCase();
    expect(sql.match(/alter table/g)).toHaveLength(2);
    expect(sql).toContain("release_status text not null default 'published'");
    expect(sql).toContain("'published','withdrawn'");
    expect(sql).not.toMatch(/\bdrop\s+table\b/);
  });
});
