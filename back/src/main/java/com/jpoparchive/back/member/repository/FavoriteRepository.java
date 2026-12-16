package com.jpoparchive.back.member.repository;

import com.jpoparchive.back.member.entity.Favorite;
import com.jpoparchive.back.member.entity.FavoriteId;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface FavoriteRepository
        extends JpaRepository<Favorite, FavoriteId> {

    // 회원별 즐겨찾기 목록 조회
    @EntityGraph(attributePaths = "artist")
    List<Favorite> findAllById_MemberIdOrderByCreatedAtDesc(
            Long memberId
    );

    // 회원 탈퇴 시 즐겨찾기 전체 삭제
    @Modifying
    @Query("""
        DELETE FROM Favorite f
        WHERE f.id.memberId = :memberId
        """)
    int deleteAllByMemberId(
            @Param("memberId") Long memberId
    );

    // 회원이 등록한 아티스트 MBID 목록 조회
    @Query("""
    SELECT f.id.artistId
    FROM Favorite f
    WHERE f.id.memberId = :memberId
    """)
    List<String> findArtistIdsByMemberId(
            @Param("memberId") Long memberId
    );
}