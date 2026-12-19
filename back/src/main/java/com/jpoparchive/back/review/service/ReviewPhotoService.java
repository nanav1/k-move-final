package com.jpoparchive.back.review.service;

import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;
import com.jpoparchive.back.review.entity.Review;
import com.jpoparchive.back.review.entity.ReviewPhoto;
import com.jpoparchive.back.review.repository.ReviewPhotoRepository;
import com.jpoparchive.back.storage.service.R2StorageService;

import com.jpoparchive.back.member.entity.Member;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;


import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import software.amazon.awssdk.core.exception.SdkException;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReviewPhotoService {

    private final ReviewPhotoRepository photoRepository;

    private final ObjectProvider<R2StorageService>
            storageProvider;

    private static final String IMAGE_PREFIX =
            "/api/images/";

    private static final int MAX_IMAGE_COUNT = 10;

    private final PlatformTransactionManager transactionManager;
    private final EntityManager entityManager;

    // 후기 이미지 정보 동기화
    public void sync(Review review) {

        List<String> imageUrls = new ArrayList<>();

        collectImages(
                review.getBodyJson(),
                imageUrls
        );

        if (imageUrls.size() > MAX_IMAGE_COUNT) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST);
        }

        Long memberId = review.getMember().getId();

        Set<String> objectKeys =
                new LinkedHashSet<>();

        // 이미지 주소 및 소유권 검증
        for (String url : imageUrls) {

            objectKeys.add(
                    extractObjectKey(url, memberId)
            );
        }

        // 기존에 저장된 이미지 조회
        List<ReviewPhoto> existingPhotos =
                photoRepository.findAllByReview_ReviewId(
                        review.getReviewId());

        Set<String> existingKeys =
                new LinkedHashSet<>();

        for (ReviewPhoto photo : existingPhotos) {

            existingKeys.add(photo.getObjectKey());
        }

        // 신규 이미지 저장
        for (String objectKey : objectKeys) {

            if (existingKeys.contains(objectKey)) {
                continue;
            }

            validateStoredImage(objectKey);

            photoRepository.save(
                    new ReviewPhoto(review, objectKey)
            );
        }

        // 본문에서 제거된 이미지 처리
        Set<String> removedKeys = new LinkedHashSet<>();

        for (ReviewPhoto photo : existingPhotos) {

            if (!objectKeys.contains(photo.getObjectKey())) {

                removedKeys.add(photo.getObjectKey());

                photoRepository.delete(photo);
            }
        }

        // DB 커밋 성공 후 실제 파일 삭제
        deleteAfterCommit(memberId, removedKeys);
    }

    // 후기에 첨부된 전체 이미지 삭제 예약
    public void deleteAll(Review review) {

        Set<String> objectKeys = new LinkedHashSet<>();

        List<ReviewPhoto> photos =
                photoRepository.findAllByReview_ReviewId(
                        review.getReviewId());

        for (ReviewPhoto photo : photos) {

            objectKeys.add(photo.getObjectKey());
        }

        deleteAfterCommit(
                review.getMember().getId(),
                objectKeys
        );
    }

    public void deleteAllByMemberAfterCommit(Long memberId) {
        Set<String> objectKeys =
                new LinkedHashSet<>(photoRepository.findObjectKeysByMemberId(memberId));

        deleteAfterCommit(memberId, objectKeys);
    }

    // DB 커밋 이후 실제 이미지 삭제
    private void deleteAfterCommit(
            Long memberId,
            Set<String> objectKeys
    ) {

        if (objectKeys.isEmpty()) {
            return;
        }

        TransactionSynchronizationManager
                .registerSynchronization(
                        new TransactionSynchronization() {

                            @Override
                            public void afterCommit() {

                                for (String objectKey : objectKeys) {

                                    deleteIfUnused(
                                            memberId,
                                            objectKey
                                    );
                                }
                            }
                        });
    }

    // 미참조 이미지 삭제
    public void deleteIfUnused(
            Long memberId,
            String objectKey
    ) {

        TransactionTemplate transaction =
                new TransactionTemplate(transactionManager);

        transaction.setPropagationBehavior(
                TransactionDefinition.PROPAGATION_REQUIRES_NEW
        );

        try {

            transaction.executeWithoutResult(status -> {

                lockOwner(memberId);

                // 다른 후기에서 사용 중인 이미지는 유지
                if (photoRepository.existsByObjectKey(objectKey)) {
                    return;
                }

                R2StorageService storage =
                        storageProvider.getIfAvailable();

                if (storage == null) {

                    log.warn("R2 저장소 비활성화: {}", objectKey);
                    return;
                }

                storage.delete(objectKey);
            });

        } catch (RuntimeException e) {

            log.warn("이미지 삭제 실패: {}", objectKey, e);
        }
    }

    // 동일 회원의 이미지 저장·삭제 동시 처리 방지
    public void lockOwner(Long memberId) {

        entityManager.find(
                Member.class,
                memberId,
                LockModeType.PESSIMISTIC_WRITE
        );
    }

    // Tiptap 본문에서 이미지 주소 추출
    private void collectImages(
            Object value,
            List<String> imageUrls
    ) {

        if (!(value instanceof Map<?, ?> node)) {
            return;
        }

        if ("image".equals(node.get("type"))) {

            if (!(node.get("attrs")
                    instanceof Map<?, ?> attrs)
                    || !(attrs.get("src")
                    instanceof String src)) {

                throw new BusinessException(
                        ErrorCode.BAD_REQUEST);
            }

            imageUrls.add(src);
        }

        if (node.get("content")
                instanceof List<?> children) {

            for (Object child : children) {
                collectImages(child, imageUrls);
            }
        }
    }


    // 이미지 주소에서 R2 객체 키 추출
    private String extractObjectKey(
            String url,
            Long memberId
    ) {

        String ownerPrefix =
                IMAGE_PREFIX + "reviews/"
                        + memberId + "/";

        if (!url.startsWith(ownerPrefix)) {

            throw new BusinessException(
                    ErrorCode.BAD_REQUEST);
        }

        String fileName =
                url.substring(ownerPrefix.length());

        if (!fileName.matches(
                "[0-9a-f]{8}-[0-9a-f]{4}-"
                        + "[0-9a-f]{4}-[0-9a-f]{4}-"
                        + "[0-9a-f]{12}\\.(jpg|png|webp)"
        )) {

            throw new BusinessException(
                    ErrorCode.BAD_REQUEST);
        }

        return url.substring(IMAGE_PREFIX.length());
    }


    // 실제 R2에 저장된 이미지인지 확인
    private void validateStoredImage(
            String objectKey
    ) {

        R2StorageService storage =
                storageProvider.getIfAvailable();

        if (storage == null) {

            throw new BusinessException(
                    ErrorCode.SERVICE_UNAVAILABLE);
        }

        try {

            if (!storage.exists(objectKey)) {

                throw new BusinessException(
                        ErrorCode.NOT_FOUND);
            }

        } catch (SdkException e) {

            log.error("이미지 존재 여부 확인 실패", e);

            throw new BusinessException(
                    ErrorCode.SERVICE_UNAVAILABLE);
        }
    }
}