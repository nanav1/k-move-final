package com.jpoparchive.back.music.repository;

import com.jpoparchive.back.music.entity.Album;
import org.springframework.data.jpa.repository.JpaRepository;

// 앨범 데이터 관리
public interface AlbumRepository
        extends JpaRepository<Album, String> {
}