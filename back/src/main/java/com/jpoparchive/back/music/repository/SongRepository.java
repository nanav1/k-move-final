package com.jpoparchive.back.music.repository;

import com.jpoparchive.back.music.entity.Song;
import org.springframework.data.jpa.repository.JpaRepository;

// 곡 데이터 관리
public interface SongRepository
        extends JpaRepository<Song, String> {
}