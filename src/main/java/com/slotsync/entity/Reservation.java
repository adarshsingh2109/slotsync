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

    protected Reservation() {
    }

    public Reservation(User user, Slot slot) {
        this.user = user;
        this.slot = slot;
        this.expiresAt = slot.getEndTime();
    }

    @PrePersist
    private void prePersist() {
        createdAt = Instant.now();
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