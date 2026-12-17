ALTER TABLE reservations
    ADD COLUMN idempotency_key VARCHAR(128);

ALTER TABLE reservations
    ADD CONSTRAINT uq_user_idempotency_key
        UNIQUE (user_id, idempotency_key);