CREATE TABLE organization (id uuid PRIMARY KEY, name varchar(160) NOT NULL);
CREATE TABLE account (id uuid PRIMARY KEY, email varchar(254) NOT NULL UNIQUE, password_hash varchar(100) NOT NULL, enabled boolean NOT NULL DEFAULT true);
CREATE TABLE membership (organization_id uuid REFERENCES organization(id), account_id uuid REFERENCES account(id), role varchar(20) NOT NULL CHECK (role IN ('ADMIN','SUPERVISOR','TECHNICIAN')), PRIMARY KEY(organization_id,account_id));
