-- Downloadable résumé (PDF generated from the published content).
-- Phone: optional, shown only on the résumé, never on the website.
ALTER TABLE portfolio_profile ADD COLUMN phone VARCHAR(40) NULL;

-- Per identity: a résumé headline (job title) and a short professional summary.
-- Both optional: the identity label and the hero introduction are used when empty.
ALTER TABLE identity_content ADD COLUMN resume_headline VARCHAR(100) NULL;
ALTER TABLE identity_content ADD COLUMN resume_summary VARCHAR(1200) NULL;

-- The public "Resume" download can be switched off without losing anything.
ALTER TABLE site_settings ADD COLUMN resume_enabled BOOLEAN NOT NULL DEFAULT TRUE;
