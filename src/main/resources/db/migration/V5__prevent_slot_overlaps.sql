CREATE EXTENSION IF NOT EXISTS btree_gist;

ALTER TABLE slots
    ADD CONSTRAINT ex_slots_resource_time
    EXCLUDE USING GIST (
    resource_id WITH =,
    tstzrange(start_time, end_time, '[)') WITH &&
);