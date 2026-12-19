package com.jpoparchive.back.concert.repository;

import com.jpoparchive.back.concert.entity.ConcertArtist;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface ConcertArtistRepository
        extends JpaRepository<ConcertArtist, Integer> {


    List<ConcertArtist> findByConcert_ConcertId(
            Integer concertId
    );

    @Query("""
        SELECT DISTINCT a.concert.concertId
        FROM ConcertArtist a
        WHERE a.artistId IN :artistIds
        """)
    List<Integer> findConcertIdsByArtistIds(@Param("artistIds") List<String> artistIds);


    // MBID가 연결되지 않은 아티스트 조회
    List<ConcertArtist>
    findByConcert_ConcertIdAndArtistIdIsNullAndLinkStatus(
            Integer concertId,
            String linkStatus
    );


    // 미연결 아티스트 MBID 등록
    @Modifying
    @Transactional
    @Query("""
            UPDATE ConcertArtist a

            SET a.artistId = :artistId,
                a.linkStatus = 'LINKED'

            WHERE a.concertArtistId = :id
              AND a.artistId IS NULL
              AND a.linkStatus = 'UNLINKED'
            """)
    int linkArtist(

            @Param("id") Integer id,

            @Param("artistId") String artistId
    );

    // 미연결 아티스트가 존재하는 공연 ID 목록
    @Query("""
        SELECT DISTINCT a.concert.concertId
        FROM ConcertArtist a
        WHERE a.artistId IS NULL
          AND a.linkStatus = 'UNLINKED'
        ORDER BY a.concert.concertId
        """)
    List<Integer> findUnmatchedConcertIds();
}
