package com.jpoparchive.back.review.repository;

import com.jpoparchive.back.review.entity.ReviewPhoto;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ReviewPhotoRepository
        extends JpaRepository<ReviewPhoto, Integer> {

    // 특정 후기에 첨부된 전체 사진 조회
    List<ReviewPhoto> findAllByReview_ReviewId(
            Integer reviewId
    );

    // 해당 파일이 첨부된 후기 사진 조회
    List<ReviewPhoto> findAllByObjectKey(
            String objectKey
    );

    // 특정 후기에 첨부된 사진 삭제
    void deleteAllByReview_ReviewId(
            Integer reviewId
    );

    // 해당 파일의 참조 여부 확인
    boolean existsByObjectKey(
            String objectKey
    );

    // 공개 후기에 첨부된 이미지인지 확인
    boolean existsByObjectKeyAndReview_PublicVisibleTrue(
            String objectKey
    );

    @Query("""
        SELECT DISTINCT photo.objectKey
        FROM ReviewPhoto photo
        WHERE photo.review.member.id = :memberId
        """)
    List<String> findObjectKeysByMemberId(@Param("memberId") Long memberId);
}