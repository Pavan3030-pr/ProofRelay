-- Store only a digest of the high-entropy, single-use recovery secret.
ALTER TABLE account ADD COLUMN recovery_code_hash varchar(64);
ALTER TABLE account ADD COLUMN recovery_code_created_at timestamptz;
ALTER TABLE account ADD CONSTRAINT account_recovery_code_pair CHECK ((recovery_code_hash IS NULL) = (recovery_code_created_at IS NULL));
