-- The data dictionary makes the address mandatory (R02). The API rejects a blank address;
-- the empty default only keeps rows inserted before this column, and test fixtures, valid.
ALTER TABLE school ADD COLUMN address VARCHAR(255) NOT NULL DEFAULT '';

-- "ESEO" and "eseo " are the same school: refuse the duplicate even under concurrent requests.
CREATE UNIQUE INDEX school_name_unique_ci ON school (lower(trim(name)));

-- Replaced by the case-insensitive index above.
ALTER TABLE school DROP CONSTRAINT IF EXISTS school_name_key;
