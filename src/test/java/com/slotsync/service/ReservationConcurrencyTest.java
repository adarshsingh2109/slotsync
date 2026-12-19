package com.slotsync.service;

import com.slotsync.dto.CreateReservationRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.server.ResponseStatusException;
import com.slotsync.dto.BookingResult;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class ReservationConcurrencyTest {

    @Autowired
    private ReservationService reservationService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private Long resourceId;
    private Long slotId;

    private final List<Long> userIds = new ArrayList<>();

    @BeforeEach
    void setUp() {
        assertEquals("slotsync_test",
                jdbcTemplate.queryForObject(
                        "SELECT current_database()", String.class));

        resourceId = jdbcTemplate.queryForObject("""
                INSERT INTO resources (name, active)
                VALUES (?, true)
                RETURNING id
                """, Long.class, "Test Resource " + UUID.randomUUID());

        slotId = jdbcTemplate.queryForObject("""
                INSERT INTO slots (resource_id, start_time, end_time)
                VALUES (?, NOW() + INTERVAL '1 day',
                           NOW() + INTERVAL '1 day 1 hour')
                RETURNING id
                """, Long.class, resourceId);

        String hash = passwordEncoder.encode("TestPassword123!");

        for (int i = 0; i < 20; i++) {
            Long userId = jdbcTemplate.queryForObject("""
                    INSERT INTO users (name, email, password_hash, role, created_at)
                    VALUES (?, ?, ?, 'USER', CURRENT_TIMESTAMP)
                    RETURNING id
                    """, Long.class,
                    "Test User " + i,
                    UUID.randomUUID() + "@example.com",
                    hash);

            userIds.add(userId);
        }
    }
    @Test
    void concurrentRequestsWithSameKeyCreateOnlyOneReservation()
            throws Exception {

        int workers = 20;
        Long userId = userIds.getFirst();
        String key = "concurrent-idempotency-test";

        ExecutorService executor =
                Executors.newFixedThreadPool(workers);

        CountDownLatch ready = new CountDownLatch(workers);
        CountDownLatch start = new CountDownLatch(1);

        List<Future<BookingResult>> results = new ArrayList<>();

        try {
            for (int i = 0; i < workers; i++) {
                results.add(executor.submit(() -> {

                    ready.countDown();
                    start.await();

                    return reservationService.createReservation(
                            userId,
                            new CreateReservationRequest(slotId),
                            key
                    );
                }));
            }

            assertTrue(ready.await(10, TimeUnit.SECONDS));
            start.countDown();

            int created = 0;
            int replayed = 0;
            Long reservationId = null;

            for (Future<BookingResult> future : results) {
                BookingResult result =
                        future.get(30, TimeUnit.SECONDS);

                if (result.replayed()) {
                    replayed++;
                } else {
                    created++;
                }

                Long currentId = result.reservation().id();
                assertNotNull(currentId);

                if (reservationId == null) {
                    reservationId = currentId;
                }

                assertEquals(reservationId, currentId);
            }

            assertEquals(1, created);
            assertEquals(19, replayed);

            Long count = jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM reservations
                WHERE slot_id = ?
                """, Long.class, slotId);

            assertEquals(1L, count.longValue());

            System.out.println("New reservations: " + created);
            System.out.println("Replayed requests: " + replayed);
            System.out.println("Shared reservation ID: " + reservationId);
            System.out.println("Database records: " + count);

        } finally {
            start.countDown();
            executor.shutdownNow();
            executor.awaitTermination(10, TimeUnit.SECONDS);
        }
    }
    @Test
    void onlyOneUserCanReserveSameSlot() throws Exception {

        int workers = 20;

        ExecutorService executor =
                Executors.newFixedThreadPool(workers);

        CountDownLatch ready = new CountDownLatch(workers);
        CountDownLatch start = new CountDownLatch(1);

        List<Future<Boolean>> results = new ArrayList<>();

        try {
            for (Long userId : userIds) {
                results.add(executor.submit(() -> {

                    ready.countDown();
                    start.await();

                    try {
                        reservationService.createReservation(
                                userId,
                                new CreateReservationRequest(slotId),
                                null
                        );

                        return true;

                    } catch (ResponseStatusException e) {
                        assertEquals(409, e.getStatusCode().value());
                        assertEquals("Slot is already booked", e.getReason());
                        return false;
                    }
                }));
            }

            assertTrue(ready.await(10, TimeUnit.SECONDS));

            start.countDown();

            int successful = 0;
            int rejected = 0;

            for (Future<Boolean> result : results) {
                if (result.get(30, TimeUnit.SECONDS)) {
                    successful++;
                } else {
                    rejected++;
                }
            }

            assertEquals(1, successful);
            assertEquals(19, rejected);

            Long count = jdbcTemplate.queryForObject("""
                    SELECT COUNT(*) FROM reservations
                    WHERE slot_id = ? AND status = 'CONFIRMED'
                    """, Long.class, slotId);

            assertEquals(1L, count.longValue());

            System.out.println("Successful bookings: " + successful);
            System.out.println("Rejected bookings: " + rejected);
            System.out.println("Confirmed database records: " + count);

        } finally {
            start.countDown();
            executor.shutdownNow();
            executor.awaitTermination(10, TimeUnit.SECONDS);
        }
    }

    @AfterEach
    void cleanUp() {
        if (slotId != null) {
            jdbcTemplate.update(
                    "DELETE FROM reservations WHERE slot_id = ?", slotId);

            jdbcTemplate.update(
                    "DELETE FROM slots WHERE id = ?", slotId);
        }

        if (resourceId != null) {
            jdbcTemplate.update(
                    "DELETE FROM resources WHERE id = ?", resourceId);
        }

        for (Long userId : userIds) {
            jdbcTemplate.update(
                    "DELETE FROM users WHERE id = ?", userId);
        }

        userIds.clear();
    }
}