package com.jpoparchive.back.member.service;

import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;
import com.jpoparchive.back.member.dto.AddFavoriteRequest;
import com.jpoparchive.back.member.dto.FavoriteResponse;
import com.jpoparchive.back.member.dto.FavoriteNotificationRequest;
import com.jpoparchive.back.member.entity.Member;
import com.jpoparchive.back.member.entity.MemberStatus;
import com.jpoparchive.back.member.entity.Favorite;
import com.jpoparchive.back.member.entity.FavoriteId;
import com.jpoparchive.back.member.repository.MemberRepository;
import com.jpoparchive.back.member.repository.FavoriteRepository;
import com.jpoparchive.back.member.security.MemberPrincipal;
import com.jpoparchive.back.music.entity.Artist;
import com.jpoparchive.back.music.repository.ArtistRepository;
import com.jpoparchive.back.music.service.ArtistService;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;

@Service
@RequiredArgsConstructor
public class FavoriteService {

    private final MemberRepository memberRepository;
    private final ArtistRepository artistRepository;
    private final FavoriteRepository favoriteRepository;
    private final ArtistService artistService;
    private final TransactionTemplate transactionTemplate;

    // 1. 즐겨찾기 목록 조회
    @Transactional(readOnly = true)
    public List<FavoriteResponse> getFavorites(
            MemberPrincipal principal
    ) {
        Member member = requireMember(principal, false);

        return favoriteRepository
                .findAllById_MemberIdOrderByCreatedAtDesc(
                        member.getId()
                )
                .stream()
                .map(FavoriteResponse::from)
                .toList();
    }

    // 2. 즐겨찾기 등록
    public FavoriteResponse addFavorite(
            MemberPrincipal principal,
            AddFavoriteRequest request
    ) {
        Member member = requireMember(principal, false);

        String artistId = validateArtistId(request.artistId());

        FavoriteId id = new FavoriteId(
                member.getId(),
                artistId
        );

        // 불필요한 외부 API 호출 방지를 위한 중복 검사
        if (favoriteRepository.existsById(id)) {
            throw new BusinessException(ErrorCode.CONFLICT);
        }

        // 트랜잭션 외부에서 아티스트 정보 확보
        artistService.ensureArtist(artistId);

        // 즐겨찾기 등록 트랜잭션
        return transactionTemplate.execute(status -> {

            Member lockedMember = requireMember(principal, true);

            Artist artist = artistRepository
                    .findById(artistId)
                    .orElseThrow(() -> new BusinessException(
                            ErrorCode.NOT_FOUND
                    ));

            // 동시 등록 방지를 위한 중복 재검사
            if (favoriteRepository.existsById(id)) {
                throw new BusinessException(ErrorCode.CONFLICT);
            }

            Favorite favorite = new Favorite(
                    lockedMember,
                    artist
            );

            return FavoriteResponse.from(
                    favoriteRepository.save(favorite)
            );
        });
    }

    // 3. 즐겨찾기 해제
    @Transactional
    public void removeFavorite(
            MemberPrincipal principal,
            String artistId
    ) {
        Member member = requireMember(principal, true);

        FavoriteId id = new FavoriteId(
                member.getId(),
                validateArtistId(artistId)
        );

        // 등록된 즐겨찾기만 삭제
        favoriteRepository.findById(id)
                .ifPresent(favoriteRepository::delete);
    }

    // 4. 알림 수신 설정 변경
    @Transactional
    public void updateNotification(
            MemberPrincipal principal,
            String artistId,
            FavoriteNotificationRequest request
    ) {
        Member member = requireMember(principal, true);

        FavoriteId id = new FavoriteId(
                member.getId(),
                validateArtistId(artistId)
        );

        Favorite favorite = favoriteRepository
                .findById(id)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.NOT_FOUND
                ));

        // 알림 수신 여부 변경
        favorite.changeNotification(
                request.notificationEnabled()
        );

        favoriteRepository.save(favorite);
    }

    // 아티스트 ID 검증
    private String validateArtistId(String artistId) {

        if (artistId == null
                || artistId.isBlank()
                || artistId.length() > 36) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST
            );
        }

        return artistId;
    }

    // 공통 로그인 회원 확인
    private Member requireMember(
            MemberPrincipal principal,
            boolean lock
    ) {

        if (principal == null) {
            throw new BusinessException(
                    ErrorCode.UNAUTHORIZED
            );
        }

        Member member = (lock
                ? memberRepository.findOneById(principal.id())
                : memberRepository.findById(principal.id()))
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.UNAUTHORIZED
                ));

        if (member.getStatus() == MemberStatus.SUSPENDED) {
            throw new BusinessException(
                    ErrorCode.ACCOUNT_SUSPENDED
            );
        }

        if (!member.isEmailVerified()) {
            throw new BusinessException(
                    ErrorCode.EMAIL_NOT_VERIFIED
            );
        }

        return member;
    }
}