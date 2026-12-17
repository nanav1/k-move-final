package com.jpoparchive.back.concert.repository;

import com.jpoparchive.back.concert.entity.TicketSale;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.List;

public interface TicketSaleRepository
        extends JpaRepository<TicketSale, Integer> {

    List<TicketSale> findByConcert_ConcertId(Integer concertId);


    List<TicketSale> findByStartAtGreaterThanEqualAndStartAtLessThan(
            LocalDateTime startAt,
            LocalDateTime endAt
    );

    List<TicketSale> findByStartAtGreaterThanEqualOrderByStartAtAsc(
            LocalDateTime now
    );
}