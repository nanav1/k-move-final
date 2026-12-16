package com.jpoparchive.back.music.repository;

import com.jpoparchive.back.music.entity.AlbumRelease;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

// 앨범 발매판 데이터 관리
public interface AlbumReleaseRepository
        extends JpaRepository<AlbumRelease, String> {

    // 앨범에 속한 발매판 목록 조회
    List<AlbumRelease> findAllByAlbum_AlbumId(String albumId);

    // 발매판 있는 지 확인
    boolean existsByReleaseIdAndAlbum_AlbumId(
            String releaseId,
            String albumId
    );
}