# Cloudflare setup

From `cloudflare/worker/`, install dependencies with `npm ci`, test with `npm test`, type-check with `npm run typecheck`, and dry-run the Worker with `npm run build`. Apply additive D1 migrations with `npx wrangler d1 migrations apply esp32-control-hub --remote`, set `AUTH_SECRET` using `npx wrangler secret put AUTH_SECRET`, and deploy with `npm run deploy`.

For release catalog publishing, create a random `RELEASE_TOKEN`, set it with `npx wrangler secret put RELEASE_TOKEN`, and store the same value as GitHub Actions secret `CLOUDFLARE_RELEASE_TOKEN`. Set repository variable `CLOUDFLARE_WORKER_URL` to the Worker origin. The release workflow then publishes metadata for app and `esp32dev` assets. Do not put the token in `wrangler.toml`, workflow YAML, or source control.

`POST /api/admin/firmware` validates board, version, GitHub Release URL, SHA-256 and size against the dual-OTA slot. `POST /api/admin/app` validates version code, APK URL and SHA-256. Both routes are closed unless `RELEASE_TOKEN` is configured. User and device routes are scoped to a signed account session or a device-specific credential. Migration `0003_releases_ota.sql` only adds columns, indexes and tables; it does not delete existing rows.

[ภาษาไทย](./CLOUDFLARE_SETUP.th.md)
