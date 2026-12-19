package com.jpoparchive.back.concert.repository;

import com.jpoparchive.back.concert.entity.ConcertSource;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface ConcertSourceRepository
        extends JpaRepository<ConcertSource, Integer> {

    List<ConcertSource> findBySourceNameAndExternalNoticeId(
            String sourceName,
            String externalNoticeId
    );

    List<ConcertSource> findBySourceNameAndExternalProductId(
            String sourceName,
            String externalProductId
    );


    List<ConcertSource> findByConcert_ConcertId(Integer concertId);
    @Query("""
            SELECT DISTINCT s.externalNoticeId
            FROM ConcertSource s
            JOIN s.concert c
            WHERE s.sourceName = 'MELON'
              AND s.externalNoticeId IS NOT NULL
              AND TRIM(s.externalNoticeId) <> ''
              AND (s.externalProductId IS NULL OR TRIM(s.externalProductId) = '')
              AND COALESCE(c.periodEnd, c.periodStart, :today) >= :today
            ORDER BY s.externalNoticeId
            """)
    List<String> findUpcomingMelonNoticeIdsWithoutProductId(@Param("today") LocalDate today);
}