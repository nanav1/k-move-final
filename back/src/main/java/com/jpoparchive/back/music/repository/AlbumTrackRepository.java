package com.jpoparchive.back.music.repository;

import com.jpoparchive.back.music.entity.AlbumTrack;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

// 발매판 수록곡 데이터 관리
public interface AlbumTrackRepository
        extends JpaRepository<AlbumTrack, String> {

    // 발매판 수록곡을 디스크 및 트랙 순서대로 조회
    List<AlbumTrack>
    findAllByRelease_ReleaseIdOrderByDiscNoAscTrackPositionAsc(
            String releaseId
    );
}