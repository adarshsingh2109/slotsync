CREATE TABLE slots (
                       id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

                       resource_id BIGINT NOT NULL,

                       start_time TIMESTAMPTZ NOT NULL,
                       end_time TIMESTAMPTZ NOT NULL,

                       created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

                       CONSTRAINT fk_slot_resource
                           FOREIGN KEY (resource_id) REFERENCES resources(id),

                       CONSTRAINT chk_slot_time
                           CHECK (end_time > start_time),

                       CONSTRAINT uq_resource_slot
                           UNIQUE (resource_id, start_time, end_time)
);