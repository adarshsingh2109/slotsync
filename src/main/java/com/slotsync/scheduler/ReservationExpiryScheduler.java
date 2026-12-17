package com.slotsync.scheduler;

import com.slotsync.repository.ReservationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ReservationExpiryScheduler {

    private static final Logger log =
            LoggerFactory.getLogger(ReservationExpiryScheduler.class);

    private final ReservationRepository reservationRepository;

    public ReservationExpiryScheduler(
            ReservationRepository reservationRepository) {

        this.reservationRepository = reservationRepository;
    }

    @Scheduled(fixedDelay = 30000)
    @Transactional
    public void expireReservations() {

        int count = reservationRepository.expireConfirmedReservations();

        if (count > 0) {
            log.info("Expired {} reservation(s)", count);
        }
    }
}