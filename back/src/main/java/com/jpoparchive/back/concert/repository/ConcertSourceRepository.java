package com.jpoparchive.back.concert.repository;

import com.jpoparchive.back.concert.entity.ConcertSource;
import org.springframework.data.jpa.repository.JpaRepository;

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
}