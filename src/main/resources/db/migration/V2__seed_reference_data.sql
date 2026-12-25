-- =====================================================================
-- V2: Reference data only.
-- Seeds what the specification explicitly provides (name, the two
-- approved hero introductions) plus neutral defaults. No employment,
-- education, project, skill or contact data is invented: those start
-- empty and are entered by the administrator.
-- No administrator account is created here (see AdminBootstrap).
-- =====================================================================

INSERT INTO roles (name) VALUES ('ROLE_ADMIN');

INSERT INTO portfolio_identities (identity_type, display_name, description, created_at, updated_at)
VALUES ('JAVA_BACKEND', 'Java Backend Developer',
        'Warm editorial portfolio focused on backend engineering craftsmanship: Java, Spring and reliable systems.',
        CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
       ('CYBERSECURITY', 'Cybersecurity Enthusiast',
        'Precise, investigative portfolio focused on application security, secure coding and technical curiosity.',
        CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

INSERT INTO portfolio_profile (id, full_name, short_name, created_at, updated_at)
VALUES (1, 'Rudra Prasad Acharya', 'Rudra', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

INSERT INTO identity_content (identity_type, hero_introduction, seo_title, created_at, updated_at)
VALUES ('JAVA_BACKEND',
        'Hello, I''m Rudra — a Java backend developer interested in building reliable software, understanding application security, and exploring what happens behind the scenes of modern systems.',
        'Rudra Prasad Acharya — Java Backend Developer',
        CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
       ('CYBERSECURITY',
        'Hello, I''m Rudra — an engineer interested in application security, secure software development, understanding vulnerabilities, and learning how modern systems can be made more resilient.',
        'Rudra Prasad Acharya — Cybersecurity Enthusiast',
        CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

INSERT INTO terminal_configurations (identity_type, prompt_user, prompt_host, welcome_message, welcome_animation, created_at, updated_at)
VALUES ('JAVA_BACKEND', 'rudra', 'backend',
        'Welcome. This terminal is a small explorer for my portfolio. Type ''help'' to see what it understands.',
        TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
       ('CYBERSECURITY', 'rudra', 'appsec',
        'Welcome. This is a read-only portfolio explorer, not a shell. Type ''help'' to list the commands it allows.',
        TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

INSERT INTO site_settings (id, active_identity, config_version, contact_form_enabled, updated_at, updated_by)
VALUES (1, 'JAVA_BACKEND', 1, TRUE, CURRENT_TIMESTAMP, 'system');

INSERT INTO design_configurations (identity_type, version_number, status, accent, heading_font, body_font, mono_font,
                                   heading_weight, layout_width, motion, terminal_theme, nav_indicator, nav_sticky,
                                   show_portrait, image_treatment, note, created_by, created_at)
VALUES ('JAVA_BACKEND', 1, 'PUBLISHED', 'TERRACOTTA', 'FRAUNCES', 'SOURCE_SANS', 'JETBRAINS_MONO',
        'SEMIBOLD', 'STANDARD', 'SUBTLE', 'INK', 'UNDERLINE', TRUE, TRUE, 'NATURAL', 'Default editorial design', 'system', CURRENT_TIMESTAMP),
       ('CYBERSECURITY', 1, 'PUBLISHED', 'SAGE', 'IBM_PLEX_SANS', 'IBM_PLEX_SANS', 'IBM_PLEX_MONO',
        'SEMIBOLD', 'STANDARD', 'SUBTLE', 'INK', 'BAR', TRUE, TRUE, 'MONOCHROME', 'Default security design', 'system', CURRENT_TIMESTAMP);
