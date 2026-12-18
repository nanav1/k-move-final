package com.jpoparchive.back.review.service;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;

import com.jpoparchive.back.review.entity.Review;
import com.jpoparchive.back.review.entity.ReviewType;

import com.jpoparchive.back.review.repository.ReviewSongReviewRepository;
import com.jpoparchive.back.review.repository.ReviewSongReviewRepository.TrackTarget;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;


@Service
@RequiredArgsConstructor
public class ReviewSongReviewService {

    private final ReviewSongReviewRepository songReviewRepository;
    private final ObjectMapper objectMapper;


    // 후기의 곡별 감상 동기화
    @Transactional
    public void sync(Review review) {

        List<Map<?, ?>> nodes = new ArrayList<>();

        // 본문에서 곡별 감상 블록 추출
        collectTrackReviews(
                review.getBodyJson(),
                nodes
        );

        Set<String> blockIds = new HashSet<>();

        List<SongReviewData> records = new ArrayList<>();

        // 곡별 감상 데이터 검증
        for (Map<?, ?> node : nodes) {

            SongReviewData data =
                    validateTrackReview(review, node);

            // 중복 블록 방지
            if (!blockIds.add(data.blockId())) {

                throw new BusinessException(
                        ErrorCode.BAD_REQUEST
                );
            }

            records.add(data);
        }

        // 기존 곡별 감상 삭제
        songReviewRepository.deleteAll(
                review.getReviewId()
        );

        // 수정된 본문 기준으로 다시 저장
        for (SongReviewData record : records) {

            songReviewRepository.save(
                    review.getReviewId(),
                    record.blockId(),
                    record.target(),
                    record.content()
            );
        }
    }


    // 후기 삭제 시 곡별 감상 삭제
    @Transactional
    public void deleteAll(Review review) {

        songReviewRepository.deleteAll(
                review.getReviewId()
        );
    }


    // 곡별 감상 저장 데이터
    private record SongReviewData(
            String blockId,
            TrackTarget target,
            String content
    ) {}


    // 본문 내부의 곡별 감상 블록 추출
    private void collectTrackReviews(
            Object value,
            List<Map<?, ?>> nodes
    ) {

        if (!(value instanceof Map<?, ?> node)) {
            return;
        }

        if ("trackReview".equals(node.get("type"))) {

            nodes.add(node);
            return;
        }

        if (node.get("content")
                instanceof List<?> children) {

            for (Object child : children) {

                collectTrackReviews(child, nodes);
            }
        }
    }


    // 곡별 감상 데이터 검증
    private SongReviewData validateTrackReview(
            Review review,
            Map<?, ?> node
    ) {

        if (!(node.get("attrs")
                instanceof Map<?, ?> attrs)) {

            throw new BusinessException(
                    ErrorCode.BAD_REQUEST
            );
        }

        String blockId =
                requireString(attrs, "blockId");

        String sourceType =
                requireString(attrs, "sourceType");

        String sourceId =
                requireString(attrs, "sourceId");

        String sourceItemId =
                requireString(attrs, "sourceItemId");

        // DB 블록 식별자 길이 검증
        if (blockId.length() > 100) {

            throw new BusinessException(
                    ErrorCode.BAD_REQUEST
            );
        }

        // 프론트의 블록 식별자 생성 규칙 검증
        String expectedBlockId =
                sourceType + ":"
                        + sourceId + ":"
                        + sourceItemId;

        if (!expectedBlockId.equals(blockId)) {

            throw new BusinessException(
                    ErrorCode.BAD_REQUEST
            );
        }

        // 실제 DB에 저장된 곡 정보 조회
        TrackTarget target = switch (sourceType) {

            case "ALBUM" -> validateAlbumTrack(
                    review,
                    sourceId,
                    sourceItemId
            );

            case "CONCERT" -> validateConcertTrack(
                    review,
                    sourceId,
                    sourceItemId
            );

            default -> throw new BusinessException(
                    ErrorCode.BAD_REQUEST
            );
        };

        return new SongReviewData(
                blockId,
                target,
                serializeContent(node)
        );
    }


    // 앨범 수록곡 검증
    private TrackTarget validateAlbumTrack(
            Review review,
            String albumId,
            String trackId
    ) {

        // 앨범 후기인지 확인
        if (review.getReviewType() != ReviewType.ALBUM
                || !Objects.equals(
                review.getAlbumId(),
                albumId
        )) {

            throw new BusinessException(
                    ErrorCode.BAD_REQUEST
            );
        }

        // 실제 앨범 및 발매판에 속한 수록곡인지 확인
        return songReviewRepository.getAlbumTrack(
                albumId,
                review.getReleaseId(),
                trackId
        );
    }


    // 공연 셋리스트 곡 검증
    private TrackTarget validateConcertTrack(
            Review review,
            String sourceId,
            String sourceItemId
    ) {

        // 공연 후기인지 확인
        if (review.getReviewType() != ReviewType.CONCERT) {

            throw new BusinessException(
                    ErrorCode.BAD_REQUEST
            );
        }

        Integer sessionId = parseId(sourceId);

        Integer setlistTrackId = parseId(sourceItemId);

        // 작성자가 선택한 관람 회차인지 확인
        if (!review.getSessionIds().contains(sessionId)) {

            throw new BusinessException(
                    ErrorCode.BAD_REQUEST
            );
        }

        // 실제 해당 회차의 셋리스트 곡인지 확인
        return songReviewRepository.getSetlistTrack(
                sessionId,
                setlistTrackId
        );
    }


    // 필수 문자열 검증
    private String requireString(
            Map<?, ?> attrs,
            String key
    ) {

        if (!(attrs.get(key) instanceof String value)
                || value.isBlank()) {

            throw new BusinessException(
                    ErrorCode.BAD_REQUEST
            );
        }

        return value;
    }


    // 공연 회차 및 셋리스트 식별자 변환
    private Integer parseId(String value) {

        try {

            int id = Integer.parseInt(value);

            if (id <= 0) {

                throw new BusinessException(
                        ErrorCode.BAD_REQUEST
                );
            }

            return id;

        } catch (NumberFormatException e) {

            throw new BusinessException(
                    ErrorCode.BAD_REQUEST
            );
        }
    }


    // 곡별 감상 블록 JSON 변환
    private String serializeContent(Map<?, ?> node) {

        try {

            String content =
                    objectMapper.writeValueAsString(node);

            // MySQL TEXT 컬럼의 최대 저장 용량 검증
            if (content.getBytes(
                    java.nio.charset.StandardCharsets.UTF_8
            ).length > 65535) {

                throw new BusinessException(
                        ErrorCode.BAD_REQUEST
                );
            }

            return content;

        } catch (JacksonException e) {

            throw new BusinessException(
                    ErrorCode.BAD_REQUEST
            );
        }
    }
}