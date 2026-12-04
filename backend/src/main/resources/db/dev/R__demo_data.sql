-- dev profile only. A repeatable (R__) migration: it runs again whenever its content changes, so it is idempotent.
-- Sample user: sign in as demo@alza36.local with the developer sign-in.
-- It has no fields: on first launch the app starts with creating a field.
INSERT INTO app_user (id, email, display_name) VALUES
    ('00000000-0000-0000-0000-00000000aaaa', 'demo@alza36.local', 'Demo')
ON CONFLICT DO NOTHING;
