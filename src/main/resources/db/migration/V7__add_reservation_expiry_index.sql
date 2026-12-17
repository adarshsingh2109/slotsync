CREATE INDEX idx_reservations_confirmed_expiry
    ON reservations (expires_at)
    WHERE status = 'CONFIRMED';