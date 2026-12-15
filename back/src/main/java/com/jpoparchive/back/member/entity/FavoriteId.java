package com.jpoparchive.back.member.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.AccessLevel;

import java.io.Serializable;

// 즐겨찾기 복합 기본키
@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@EqualsAndHashCode
public class FavoriteId implements Serializable {

    @Column(name = "member_id")
    private Long memberId;

    @Column(name = "artist_id",
            columnDefinition = "CHAR(36)")
    private String artistId;
}