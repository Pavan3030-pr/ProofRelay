-- Support recent-first, tenant-scoped register paging without limiting record visibility.
CREATE INDEX handover_register_updated_idx ON handover_record(organization_id,updated_at DESC,id);
