-- Links an apprentice file to its Keycloak account (Employee.userId = sub of the JWT).
-- Nullable until the account is provisioned when the file is created.
ALTER TABLE apprentice ADD COLUMN user_id UUID UNIQUE;
