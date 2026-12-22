-- Recovery is restricted to a non-administrator member of one organization.
ALTER TABLE account ADD COLUMN password_change_required boolean NOT NULL DEFAULT false;
ALTER TABLE account ADD COLUMN temporary_password_expires_at timestamptz;
ALTER TABLE account ADD CONSTRAINT account_temporary_password_expiry CHECK (password_change_required=(temporary_password_expires_at IS NOT NULL));
CREATE TABLE account_recovery_event (
    id uuid PRIMARY KEY,
    organization_id uuid NOT NULL REFERENCES organization(id),
    actor_id uuid NOT NULL REFERENCES account(id),
    target_id uuid NOT NULL REFERENCES account(id),
    created_at timestamptz NOT NULL DEFAULT now(),
    CHECK(actor_id<>target_id)
);
CREATE INDEX account_recovery_org_time_idx ON account_recovery_event(organization_id,created_at DESC);
