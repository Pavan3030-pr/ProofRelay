CREATE TABLE handover_record (
 id uuid PRIMARY KEY, organization_id uuid NOT NULL REFERENCES organization(id),
 title varchar(160) NOT NULL, sender_id uuid NOT NULL REFERENCES account(id),
 receiver_id uuid NOT NULL REFERENCES account(id), status varchar(20) NOT NULL DEFAULT 'DRAFT' CHECK(status IN ('DRAFT','OFFERED','ACCEPTED','RETURNED')),
 created_at timestamptz NOT NULL DEFAULT now(), CHECK(sender_id <> receiver_id)
);
CREATE INDEX handover_org_created ON handover_record(organization_id,created_at DESC);
CREATE TABLE handover_requirement (
 handover_id uuid NOT NULL REFERENCES handover_record(id), id uuid NOT NULL,
 description varchar(300) NOT NULL, evidence_digest varchar(64),
 PRIMARY KEY(handover_id,id), CHECK(evidence_digest IS NULL OR evidence_digest ~ '^[a-f0-9]{64}$')
);
