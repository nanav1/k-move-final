package com.jpoparchive.back.concert.repository;

import com.jpoparchive.back.concert.entity.ConcertSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.time.LocalDate;
import java.util.List;

public interface ConcertSessionRepository
        extends JpaRepository<ConcertSession, Integer> {

    List<ConcertSession> findByConcert_ConcertId(Integer concertId);

    List<ConcertSession> findByConcertDateGreaterThanEqualAndConcertDateLessThan(
            LocalDate startDate,
            LocalDate endDate
    );

    List<ConcertSession> findByConcertDateGreaterThanEqualOrderByConcertDateAscStartTimeAsc(
            LocalDate today
    );
}