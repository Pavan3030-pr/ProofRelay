-- Serialize public provisioning and bound the number of free demonstration workspaces.
CREATE TABLE public_signup_budget (
    id integer PRIMARY KEY CHECK (id = 1),
    registrations integer NOT NULL CHECK (registrations >= 0)
);
INSERT INTO public_signup_budget(id, registrations) VALUES (1, 0);
