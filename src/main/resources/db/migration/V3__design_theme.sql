-- Colour and typography are no longer configured token by token: one theme
-- now determines the whole design system (palette, typefaces, weights,
-- terminal surface). Existing versions all move to the recommended theme.
ALTER TABLE design_configurations ADD COLUMN theme VARCHAR(20) NOT NULL DEFAULT 'SIGNATURE';
ALTER TABLE design_configurations DROP COLUMN accent;
ALTER TABLE design_configurations DROP COLUMN heading_font;
ALTER TABLE design_configurations DROP COLUMN body_font;
ALTER TABLE design_configurations DROP COLUMN mono_font;
ALTER TABLE design_configurations DROP COLUMN heading_weight;
ALTER TABLE design_configurations DROP COLUMN terminal_theme;
