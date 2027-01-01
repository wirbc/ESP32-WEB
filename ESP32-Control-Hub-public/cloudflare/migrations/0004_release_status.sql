ALTER TABLE firmware_versions ADD COLUMN release_status TEXT NOT NULL DEFAULT 'published' CHECK(release_status IN ('published','withdrawn'));
ALTER TABLE app_versions ADD COLUMN release_status TEXT NOT NULL DEFAULT 'published' CHECK(release_status IN ('published','withdrawn'));
