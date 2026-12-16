CREATE TABLE reservations (
                              id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

                              user_id BIGINT NOT NULL,
                              slot_id BIGINT NOT NULL,

                              status VARCHAR(20) NOT NULL DEFAULT 'CONFIRMED',

                              created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
                              expires_at TIMESTAMPTZ NOT NULL,

                              CONSTRAINT fk_reservation_user
                                  FOREIGN KEY (user_id) REFERENCES users(id),

                              CONSTRAINT fk_reservation_slot
                                  FOREIGN KEY (slot_id) REFERENCES slots(id),

                              CONSTRAINT chk_reservation_status
                                  CHECK (status IN ('CONFIRMED', 'CANCELLED', 'EXPIRED')),

                              CONSTRAINT chk_reservation_expiry
                                  CHECK (expires_at > created_at)
);

CREATE UNIQUE INDEX uq_active_reservation_per_slot
    ON reservations (slot_id)
    WHERE status = 'CONFIRMED';

CREATE INDEX idx_reservations_user
    ON reservations (user_id);