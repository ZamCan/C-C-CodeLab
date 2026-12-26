-- Additive session provenance; no existing session or learner is remapped.
ALTER TABLE sessions ADD COLUMN auth_source TEXT NOT NULL DEFAULT 'standard' CHECK(auth_source IN ('standard','appwrite'));
ALTER TABLE sessions ADD COLUMN bound_account_ref TEXT;