package com.jpoparchive.back.music.service;

import com.jpoparchive.back.member.entity.FavoriteId;
import com.jpoparchive.back.member.repository.FavoriteRepository;
import com.jpoparchive.back.member.security.MemberPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.Set;

// 로그인 회원의 즐겨찾기 상태 조회
@Service
@RequiredArgsConstructor
public class FavoriteLookupService {

    private final FavoriteRepository favoriteRepository;

    // 특정 아티스트의 즐겨찾기 여부 조회
    public boolean isFavorite(String artistId) {

        Long memberId = getCurrentMemberId();

        if (memberId == null) {
            return false;
        }

        return favoriteRepository.existsById(
                new FavoriteId(memberId, artistId)
        );
    }

    // 회원의 즐겨찾기 아티스트 목록 조회
    public Set<String> getFavoriteArtistIds() {

        Long memberId = getCurrentMemberId();

        if (memberId == null) {
            return Set.of();
        }

        return new HashSet<>(
                favoriteRepository.findArtistIdsByMemberId(memberId)
        );
    }

    // 현재 로그인 회원 ID 확인
    private Long getCurrentMemberId() {

        Authentication authentication =
                SecurityContextHolder.getContext()
                        .getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || !(authentication.getPrincipal()
                instanceof MemberPrincipal principal)) {
            return null;
        }

        return principal.id();
    }
}