package com.slotsync.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "reservations")
public class Reservation {

    public enum Status {
        CONFIRMED,
        CANCELLED,
        EXPIRED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "slot_id", nullable = false)
    private Slot slot;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status = Status.CONFIRMED;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;
    @Column(name = "idempotency_key", length = 128, updatable = false)
    private String idempotencyKey;

    protected Reservation() {
    }

    public Reservation(User user, Slot slot) {
        this(user, slot, null);
    }

    public Reservation(User user, Slot slot, String idempotencyKey) {
        this.user = user;
        this.slot = slot;
        this.expiresAt = slot.getEndTime();
        this.idempotencyKey = idempotencyKey;
    }
    @PrePersist
    private void prePersist() {
        createdAt = Instant.now();
    }
    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public Slot getSlot() {
        return slot;
    }

    public Status getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public void cancel() {
        if (status != Status.CONFIRMED) {
            throw new IllegalStateException(
                    "Only confirmed reservations can be cancelled");
        }
        status = Status.CANCELLED;
    }

    public void expire() {
        if (status != Status.CONFIRMED) {
            throw new IllegalStateException(
                    "Only confirmed reservations can expire");
        }
        status = Status.EXPIRED;
    }
}