package com.jpoparchive.back.concert.repository;

import com.jpoparchive.back.concert.entity.ConcertSession;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface ConcertSessionRepository
        extends JpaRepository<ConcertSession, Integer> {

    List<ConcertSession> findByConcert_ConcertId(
            Integer concertId
    );

    List<ConcertSession>
    findByConcertDateGreaterThanEqualAndConcertDateLessThan(
            LocalDate startDate,
            LocalDate endDate
    );

    List<ConcertSession>
    findByConcertDateGreaterThanEqualOrderByConcertDateAscStartTimeAsc(
            LocalDate today
    );


    // 아티스트별 예정 공연 회차 조회
    @Query("""
            SELECT s
            FROM ConcertSession s
            JOIN FETCH s.concert c

            WHERE s.concertDate >= :today

              AND s.status NOT IN (
                  'CANCELED', 'CANCELLED',
                  'POSTPONED', 'ENDED'
              )

              AND c.status NOT IN (
                  'CANCELED', 'CANCELLED',
                  'POSTPONED', 'ENDED'
              )

              AND (
                  :countryCode IS NULL
                  OR s.country = :countryCode
              )

              AND EXISTS (
                  SELECT a.concertArtistId
                  FROM ConcertArtist a
                  WHERE a.concert = c
                    AND a.artistId = :artistId
              )

            ORDER BY s.concertDate,
                     s.startTime,
                     s.sessionId
            """)
    List<ConcertSession> findUpcomingByArtistId(

            @Param("artistId") String artistId,

            @Param("today") LocalDate today,

            @Param("countryCode") String countryCode
    );
}