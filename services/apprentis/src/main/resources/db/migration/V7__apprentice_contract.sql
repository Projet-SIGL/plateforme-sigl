-- Story R01: the file holds the contract and the Keycloak account created with it.
-- user_id may already exist (V4 of the schedule stack adds the same column).
ALTER TABLE apprentice ADD COLUMN IF NOT EXISTS user_id UUID UNIQUE;

-- Nullable for files written before R01; the API requires every field.
ALTER TABLE apprentice ADD COLUMN email VARCHAR(200);
ALTER TABLE apprentice ADD COLUMN contract_start_date DATE;
ALTER TABLE apprentice ADD COLUMN contract_end_date DATE;
ALTER TABLE apprentice ADD COLUMN host_department VARCHAR(150);

ALTER TABLE apprentice ADD CONSTRAINT apprentice_contract_dates
    CHECK (contract_end_date > contract_start_date);
CREATE UNIQUE INDEX apprentice_email_unique_ci ON apprentice (lower(email));
