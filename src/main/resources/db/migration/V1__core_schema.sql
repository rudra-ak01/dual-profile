-- =====================================================================
-- V1: Core schema for the dual-identity portfolio.
-- Written to run on MySQL 8 (production) and on H2 in MySQL mode (tests),
-- so table options such as ENGINE / CHARSET are set at database level.
-- Identity columns are VARCHAR + CHECK and reference portfolio_identities,
-- giving strict enum semantics plus referential integrity.
-- =====================================================================

-- ---------- Authentication ----------
CREATE TABLE roles (
    id   BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(40) NOT NULL,
    CONSTRAINT uk_roles_name UNIQUE (name)
);

CREATE TABLE admin_users (
    id              BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    username        VARCHAR(60)  NOT NULL,
    password_hash   VARCHAR(100) NOT NULL,
    enabled         BOOLEAN      NOT NULL DEFAULT TRUE,
    failed_attempts INT          NOT NULL DEFAULT 0,
    locked_until    DATETIME(6)  NULL,
    last_login_at   DATETIME(6)  NULL,
    created_at      DATETIME(6)  NOT NULL,
    updated_at      DATETIME(6)  NOT NULL,
    version         BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT uk_admin_users_username UNIQUE (username)
);

CREATE TABLE admin_user_roles (
    admin_user_id BIGINT NOT NULL,
    role_id       BIGINT NOT NULL,
    PRIMARY KEY (admin_user_id, role_id),
    CONSTRAINT fk_admin_user_roles_user FOREIGN KEY (admin_user_id) REFERENCES admin_users (id) ON DELETE CASCADE,
    CONSTRAINT fk_admin_user_roles_role FOREIGN KEY (role_id) REFERENCES roles (id)
);

-- ---------- Identities ----------
CREATE TABLE portfolio_identities (
    id            BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    identity_type VARCHAR(32)  NOT NULL,
    display_name  VARCHAR(80)  NOT NULL,
    description   VARCHAR(500) NOT NULL,
    created_at    DATETIME(6)  NOT NULL,
    updated_at    DATETIME(6)  NOT NULL,
    version       BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT uk_portfolio_identities_type UNIQUE (identity_type),
    CONSTRAINT ck_portfolio_identities_type CHECK (identity_type IN ('JAVA_BACKEND', 'CYBERSECURITY'))
);

-- ---------- Media ----------
CREATE TABLE media_assets (
    id                BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    stored_filename   VARCHAR(80)  NOT NULL,
    original_filename VARCHAR(255) NOT NULL,
    content_type      VARCHAR(40)  NOT NULL,
    size_bytes        BIGINT       NOT NULL,
    width             INT          NULL,
    height            INT          NULL,
    alt_text          VARCHAR(255) NULL,
    uploaded_by       VARCHAR(60)  NOT NULL,
    created_at        DATETIME(6)  NOT NULL,
    CONSTRAINT uk_media_assets_stored UNIQUE (stored_filename),
    CONSTRAINT ck_media_assets_type CHECK (content_type IN ('image/png', 'image/jpeg', 'image/gif', 'image/webp'))
);

-- ---------- Shared profile (single row) ----------
CREATE TABLE portfolio_profile (
    id               BIGINT       NOT NULL PRIMARY KEY,
    full_name        VARCHAR(120) NOT NULL,
    short_name       VARCHAR(60)  NOT NULL,
    public_email     VARCHAR(160) NULL,
    location         VARCHAR(120) NULL,
    contact_note     TEXT         NULL,
    profile_image_id BIGINT       NULL,
    created_at       DATETIME(6)  NOT NULL,
    updated_at       DATETIME(6)  NOT NULL,
    version          BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT ck_portfolio_profile_singleton CHECK (id = 1),
    CONSTRAINT fk_portfolio_profile_image FOREIGN KEY (profile_image_id) REFERENCES media_assets (id) ON DELETE SET NULL
);

-- ---------- Identity-specific editorial content ----------
CREATE TABLE identity_content (
    id                      BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    identity_type           VARCHAR(32)  NOT NULL,
    hero_introduction       TEXT         NOT NULL,
    biography               TEXT         NULL,
    interests               TEXT         NULL,
    learning_journey        TEXT         NULL,
    experience_intro        TEXT         NULL,
    work_intro              TEXT         NULL,
    technical_profile_intro TEXT         NULL,
    education_intro         TEXT         NULL,
    contact_intro           TEXT         NULL,
    seo_title               VARCHAR(70)  NULL,
    seo_description         VARCHAR(170) NULL,
    created_at              DATETIME(6)  NOT NULL,
    updated_at              DATETIME(6)  NOT NULL,
    version                 BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT uk_identity_content_identity UNIQUE (identity_type),
    CONSTRAINT fk_identity_content_identity FOREIGN KEY (identity_type) REFERENCES portfolio_identities (identity_type)
);

CREATE TABLE terminal_configurations (
    id                BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    identity_type     VARCHAR(32) NOT NULL,
    prompt_user       VARCHAR(24) NOT NULL,
    prompt_host       VARCHAR(24) NOT NULL,
    welcome_message   TEXT        NOT NULL,
    welcome_animation BOOLEAN     NOT NULL DEFAULT TRUE,
    created_at        DATETIME(6) NOT NULL,
    updated_at        DATETIME(6) NOT NULL,
    version           BIGINT      NOT NULL DEFAULT 0,
    CONSTRAINT uk_terminal_configurations_identity UNIQUE (identity_type),
    CONSTRAINT fk_terminal_configurations_identity FOREIGN KEY (identity_type) REFERENCES portfolio_identities (identity_type)
);

-- ---------- Projects (identity-specific) ----------
CREATE TABLE projects (
    id                    BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    identity_type         VARCHAR(32)  NOT NULL,
    slug                  VARCHAR(80)  NOT NULL,
    title                 VARCHAR(140) NOT NULL,
    summary               VARCHAR(400) NOT NULL,
    problem_statement     TEXT         NULL,
    motivation            TEXT         NULL,
    architecture          TEXT         NULL,
    implementation_details TEXT        NULL,
    challenges            TEXT         NULL,
    engineering_decisions TEXT         NULL,
    outcomes              TEXT         NULL,
    technologies          VARCHAR(500) NULL,
    repository_url        VARCHAR(500) NULL,
    live_url              VARCHAR(500) NULL,
    featured              BOOLEAN      NOT NULL DEFAULT FALSE,
    display_order         INT          NOT NULL DEFAULT 0,
    published             BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at            DATETIME(6)  NOT NULL,
    updated_at            DATETIME(6)  NOT NULL,
    version               BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT uk_projects_identity_slug UNIQUE (identity_type, slug),
    CONSTRAINT fk_projects_identity FOREIGN KEY (identity_type) REFERENCES portfolio_identities (identity_type)
);
CREATE INDEX ix_projects_public ON projects (identity_type, published, display_order);

CREATE TABLE project_images (
    id             BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    project_id     BIGINT       NOT NULL,
    media_asset_id BIGINT       NOT NULL,
    caption        VARCHAR(255) NULL,
    alt_text       VARCHAR(255) NOT NULL,
    display_order  INT          NOT NULL DEFAULT 0,
    created_at     DATETIME(6)  NOT NULL,
    CONSTRAINT fk_project_images_project FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE CASCADE,
    CONSTRAINT fk_project_images_media FOREIGN KEY (media_asset_id) REFERENCES media_assets (id),
    CONSTRAINT uk_project_images_media UNIQUE (media_asset_id)
);
CREATE INDEX ix_project_images_project ON project_images (project_id, display_order);

-- ---------- Shared career records ----------
CREATE TABLE experiences (
    id                 BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    organization       VARCHAR(140) NOT NULL,
    position_title     VARCHAR(140) NOT NULL,
    employment_type    VARCHAR(60)  NULL,
    location           VARCHAR(120) NULL,
    start_date         DATE         NOT NULL,
    end_date           DATE         NULL,
    is_current         BOOLEAN      NOT NULL DEFAULT FALSE,
    summary            TEXT         NULL,
    responsibilities   TEXT         NULL,
    accomplishments    TEXT         NULL,
    java_highlight     TEXT         NULL,
    security_highlight TEXT         NULL,
    show_in_java       BOOLEAN      NOT NULL DEFAULT TRUE,
    show_in_security   BOOLEAN      NOT NULL DEFAULT TRUE,
    display_order      INT          NOT NULL DEFAULT 0,
    published          BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at         DATETIME(6)  NOT NULL,
    updated_at         DATETIME(6)  NOT NULL,
    version            BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT ck_experiences_dates CHECK (end_date IS NULL OR end_date >= start_date)
);
CREATE INDEX ix_experiences_order ON experiences (published, display_order, start_date);

CREATE TABLE education (
    id               BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    institution      VARCHAR(160) NOT NULL,
    qualification    VARCHAR(160) NOT NULL,
    field_of_study   VARCHAR(160) NULL,
    location         VARCHAR(120) NULL,
    start_year       INT          NULL,
    end_year         INT          NULL,
    details          TEXT         NULL,
    show_in_java     BOOLEAN      NOT NULL DEFAULT TRUE,
    show_in_security BOOLEAN      NOT NULL DEFAULT TRUE,
    display_order    INT          NOT NULL DEFAULT 0,
    published        BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at       DATETIME(6)  NOT NULL,
    updated_at       DATETIME(6)  NOT NULL,
    version          BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT ck_education_years CHECK (end_year IS NULL OR start_year IS NULL OR end_year >= start_year)
);
CREATE INDEX ix_education_order ON education (published, display_order);

-- ---------- Technical profile (identity-specific) ----------
CREATE TABLE skill_categories (
    id            BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    identity_type VARCHAR(32)  NOT NULL,
    name          VARCHAR(100) NOT NULL,
    description   VARCHAR(400) NULL,
    display_order INT          NOT NULL DEFAULT 0,
    created_at    DATETIME(6)  NOT NULL,
    updated_at    DATETIME(6)  NOT NULL,
    version       BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT uk_skill_categories_identity_name UNIQUE (identity_type, name),
    CONSTRAINT fk_skill_categories_identity FOREIGN KEY (identity_type) REFERENCES portfolio_identities (identity_type)
);

CREATE TABLE technical_skills (
    id             BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    category_id    BIGINT       NOT NULL,
    name           VARCHAR(100) NOT NULL,
    context_note   VARCHAR(300) NULL,
    evidence_level VARCHAR(20)  NOT NULL,
    display_order  INT          NOT NULL DEFAULT 0,
    created_at     DATETIME(6)  NOT NULL,
    updated_at     DATETIME(6)  NOT NULL,
    version        BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT uk_technical_skills_category_name UNIQUE (category_id, name),
    CONSTRAINT fk_technical_skills_category FOREIGN KEY (category_id) REFERENCES skill_categories (id) ON DELETE CASCADE,
    CONSTRAINT ck_technical_skills_evidence CHECK (evidence_level IN ('PRACTICAL', 'ACADEMIC', 'LEARNING'))
);

-- ---------- Social profiles & contact ----------
CREATE TABLE social_profiles (
    id            BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    platform      VARCHAR(20)  NOT NULL,
    label         VARCHAR(80)  NOT NULL,
    url           VARCHAR(500) NOT NULL,
    visible       BOOLEAN      NOT NULL DEFAULT TRUE,
    display_order INT          NOT NULL DEFAULT 0,
    created_at    DATETIME(6)  NOT NULL,
    updated_at    DATETIME(6)  NOT NULL,
    version       BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT ck_social_profiles_platform CHECK (platform IN ('GITHUB', 'LINKEDIN', 'WEBSITE', 'OTHER'))
);

CREATE TABLE contact_messages (
    id                 BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    sender_name        VARCHAR(100) NOT NULL,
    sender_email       VARCHAR(160) NOT NULL,
    subject            VARCHAR(150) NOT NULL,
    message            TEXT         NOT NULL,
    identity_type      VARCHAR(32)  NOT NULL,
    client_fingerprint VARCHAR(64)  NOT NULL,
    is_read            BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at         DATETIME(6)  NOT NULL,
    CONSTRAINT ck_contact_messages_identity CHECK (identity_type IN ('JAVA_BACKEND', 'CYBERSECURITY'))
);
CREATE INDEX ix_contact_messages_created ON contact_messages (created_at);

-- ---------- Publication state ----------
CREATE TABLE site_settings (
    id                   BIGINT       NOT NULL PRIMARY KEY,
    active_identity      VARCHAR(32)  NOT NULL,
    previous_identity    VARCHAR(32)  NULL,
    selected_identity    VARCHAR(32)  NULL,
    config_version       BIGINT       NOT NULL DEFAULT 1,
    base_url             VARCHAR(200) NULL,
    contact_form_enabled BOOLEAN      NOT NULL DEFAULT TRUE,
    updated_at           DATETIME(6)  NOT NULL,
    updated_by           VARCHAR(60)  NOT NULL,
    version              BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT ck_site_settings_singleton CHECK (id = 1),
    CONSTRAINT fk_site_settings_active FOREIGN KEY (active_identity) REFERENCES portfolio_identities (identity_type),
    CONSTRAINT fk_site_settings_previous FOREIGN KEY (previous_identity) REFERENCES portfolio_identities (identity_type),
    CONSTRAINT fk_site_settings_selected FOREIGN KEY (selected_identity) REFERENCES portfolio_identities (identity_type)
);

CREATE TABLE design_configurations (
    id              BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    identity_type   VARCHAR(32)  NOT NULL,
    version_number  INT          NOT NULL,
    status          VARCHAR(12)  NOT NULL,
    accent          VARCHAR(20)  NOT NULL,
    heading_font    VARCHAR(30)  NOT NULL,
    body_font       VARCHAR(30)  NOT NULL,
    mono_font       VARCHAR(30)  NOT NULL,
    heading_weight  VARCHAR(12)  NOT NULL,
    layout_width    VARCHAR(12)  NOT NULL,
    motion          VARCHAR(12)  NOT NULL,
    terminal_theme  VARCHAR(12)  NOT NULL,
    nav_indicator   VARCHAR(12)  NOT NULL,
    nav_sticky      BOOLEAN      NOT NULL DEFAULT TRUE,
    show_portrait   BOOLEAN      NOT NULL DEFAULT TRUE,
    image_treatment VARCHAR(12)  NOT NULL,
    note            VARCHAR(200) NULL,
    created_by      VARCHAR(60)  NOT NULL,
    created_at      DATETIME(6)  NOT NULL,
    CONSTRAINT uk_design_configurations_version UNIQUE (identity_type, version_number),
    CONSTRAINT fk_design_configurations_identity FOREIGN KEY (identity_type) REFERENCES portfolio_identities (identity_type),
    CONSTRAINT ck_design_configurations_status CHECK (status IN ('DRAFT', 'PUBLISHED', 'ARCHIVED'))
);
CREATE INDEX ix_design_configurations_status ON design_configurations (identity_type, status);

CREATE TABLE published_identity_history (
    id                BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    previous_identity VARCHAR(32) NULL,
    new_identity      VARCHAR(32) NOT NULL,
    action            VARCHAR(20) NOT NULL,
    published_by      VARCHAR(60) NOT NULL,
    published_at      DATETIME(6) NOT NULL,
    config_version    BIGINT      NOT NULL,
    CONSTRAINT ck_published_identity_history_action CHECK (action IN ('PUBLISH', 'RESTORE', 'DESIGN_PUBLISH', 'DESIGN_ROLLBACK')),
    CONSTRAINT fk_published_identity_history_new FOREIGN KEY (new_identity) REFERENCES portfolio_identities (identity_type)
);
CREATE INDEX ix_published_identity_history_at ON published_identity_history (published_at);
