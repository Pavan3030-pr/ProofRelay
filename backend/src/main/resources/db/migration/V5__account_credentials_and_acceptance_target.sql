-- Existing credentials and handovers remain valid; new fields are backwards compatible.
ALTER TABLE account ADD COLUMN credential_version bigint NOT NULL DEFAULT 0;
ALTER TABLE handover_record ADD COLUMN acceptance_target timestamptz;
CREATE INDEX handover_acceptance_target_idx ON handover_record(organization_id,acceptance_target)
  WHERE acceptance_target IS NOT NULL AND status NOT IN ('ACCEPTED','CANCELLED');
