-- Standards are immutable once created. Archiving stops future use, never changes a record.
CREATE TABLE handover_template (
    id uuid PRIMARY KEY,
    organization_id uuid NOT NULL REFERENCES organization(id),
    name varchar(100) NOT NULL CHECK(length(trim(name))>0),
    description varchar(500) NOT NULL DEFAULT '',
    created_by uuid NOT NULL REFERENCES account(id),
    created_at timestamptz NOT NULL DEFAULT now(),
    archived_by uuid REFERENCES account(id),
    archived_at timestamptz,
    UNIQUE(organization_id,id),
    CHECK((archived_at IS NULL)=(archived_by IS NULL))
);
CREATE UNIQUE INDEX handover_template_active_name ON handover_template(organization_id,lower(name)) WHERE archived_at IS NULL;
CREATE TABLE handover_template_requirement (
    template_id uuid NOT NULL REFERENCES handover_template(id),
    position integer NOT NULL CHECK(position BETWEEN 0 AND 19),
    description varchar(300) NOT NULL CHECK(length(trim(description))>0),
    PRIMARY KEY(template_id,position)
);
ALTER TABLE handover_record ADD COLUMN template_id uuid;
ALTER TABLE handover_record ADD COLUMN site varchar(160) NOT NULL DEFAULT '';
ALTER TABLE handover_record ADD COLUMN work_context varchar(1200) NOT NULL DEFAULT '';
ALTER TABLE handover_record ADD CONSTRAINT handover_template_tenant_fk FOREIGN KEY(organization_id,template_id) REFERENCES handover_template(organization_id,id);
