ALTER TABLE handover_requirement ADD COLUMN position integer NOT NULL DEFAULT 0;
WITH assigned AS (SELECT handover_id,id,row_number() OVER(PARTITION BY handover_id ORDER BY description,id)-1 AS position FROM handover_requirement)
UPDATE handover_requirement q SET position=assigned.position FROM assigned WHERE q.handover_id=assigned.handover_id AND q.id=assigned.id;
ALTER TABLE handover_requirement ADD CONSTRAINT requirement_position_unique UNIQUE(handover_id,position);
ALTER TABLE handover_record DROP CONSTRAINT handover_record_status_check;
ALTER TABLE handover_record ADD CONSTRAINT handover_status_valid CHECK(status IN ('DRAFT','OFFERED','ACCEPTED','RETURNED','CANCELLED'));
ALTER TABLE handover_record ADD COLUMN version bigint NOT NULL DEFAULT 0 CHECK (version >= 0);
ALTER TABLE handover_record ADD COLUMN updated_at timestamptz NOT NULL DEFAULT now();
CREATE TABLE handover_evidence (
 id uuid PRIMARY KEY, handover_id uuid NOT NULL, requirement_id uuid NOT NULL,
 filename varchar(160) NOT NULL, content bytea NOT NULL CHECK(octet_length(content) BETWEEN 1 AND 1048576),
 digest varchar(64) NOT NULL CHECK(digest ~ '^[a-f0-9]{64}$'),
 uploader_id uuid NOT NULL REFERENCES account(id), created_at timestamptz NOT NULL DEFAULT now(),
 FOREIGN KEY (handover_id, requirement_id) REFERENCES handover_requirement(handover_id,id),
 UNIQUE(handover_id, requirement_id, id)
);
ALTER TABLE handover_requirement ADD COLUMN evidence_id uuid;
ALTER TABLE handover_requirement ADD CONSTRAINT current_evidence_fk
 FOREIGN KEY(handover_id,id,evidence_id) REFERENCES handover_evidence(handover_id,requirement_id,id);
CREATE TABLE handover_event (
 seq bigserial PRIMARY KEY, handover_id uuid NOT NULL REFERENCES handover_record(id),
 actor_id uuid NOT NULL REFERENCES account(id), action varchar(24) NOT NULL,
 evidence_id uuid REFERENCES handover_evidence(id), detail varchar(1000) NOT NULL DEFAULT '', created_at timestamptz NOT NULL DEFAULT now(),
 CHECK(action IN ('CREATED','EVIDENCE_ATTACHED','OFFERED','RETURNED','ACCEPTED','CANCELLED'))
);
CREATE INDEX handover_event_idx ON handover_event(handover_id,seq);
INSERT INTO handover_event(handover_id,actor_id,action,detail,created_at)
SELECT id,sender_id,'CREATED','Draft created before workflow upgrade',created_at FROM handover_record;
