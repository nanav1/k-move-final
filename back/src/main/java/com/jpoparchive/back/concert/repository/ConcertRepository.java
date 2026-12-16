package com.jpoparchive.back.concert.repository;

import com.jpoparchive.back.concert.entity.Concert;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConcertRepository
        extends JpaRepository<Concert, Integer> {
}