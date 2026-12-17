package com.jpoparchive.back.concert.repository;

import com.jpoparchive.back.concert.entity.ConcertArtist;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ConcertArtistRepository
        extends JpaRepository<ConcertArtist, Integer> {

    List<ConcertArtist> findByConcert_ConcertId(Integer concertId);
    
}