# การตั้งค่า Cloudflare

จากโฟลเดอร์ `cloudflare/worker/` ให้ติดตั้ง dependencies ด้วย `npm ci` ทดสอบด้วย `npm test` ตรวจสอบ TypeScript ด้วย `npm run typecheck` และทดลอง build Worker ด้วย `npm run build` จากนั้นใช้ `npx wrangler d1 migrations apply esp32-control-hub --remote` เพื่อใช้ D1 migrations แบบเพิ่มข้อมูล ตั้งค่า `AUTH_SECRET` ด้วย `npx wrangler secret put AUTH_SECRET` และ deploy ด้วย `npm run deploy`

สำหรับการเผยแพร่ข้อมูลใน Release catalog ให้สร้างค่า `RELEASE_TOKEN` แบบสุ่ม ตั้งค่าด้วย `npx wrangler secret put RELEASE_TOKEN` และบันทึกค่าเดียวกันเป็น GitHub Actions secret ชื่อ `CLOUDFLARE_RELEASE_TOKEN` ตั้งค่า repository variable `CLOUDFLARE_WORKER_URL` ให้เป็น origin ของ Worker จากนั้น Release workflow จะเผยแพร่ metadata สำหรับ asset ของแอปและ `esp32dev` ห้ามใส่ token ลงใน `wrangler.toml`, workflow YAML หรือ source control

`POST /api/admin/firmware` จะตรวจสอบ board, version, GitHub Release URL, SHA-256 และขนาดไฟล์เทียบกับ dual-OTA slot ส่วน `POST /api/admin/app` จะตรวจสอบ version code, APK URL และ SHA-256 ทั้งสอง route จะปิดใช้งานหากไม่ได้ตั้งค่า `RELEASE_TOKEN` route ของผู้ใช้และอุปกรณ์จะจำกัดสิทธิ์ตาม signed account session หรือ credential เฉพาะอุปกรณ์

Migration `0003_releases_ota.sql` เพิ่มเฉพาะ columns, indexes และ tables โดยไม่ลบแถวข้อมูลเดิม

[English](CLOUDFLARE_SETUP.md)
