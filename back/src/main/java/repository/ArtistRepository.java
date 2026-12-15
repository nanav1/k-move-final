package com.jpoparchive.back.music.repository;

import com.jpoparchive.back.music.entity.Artist;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ArtistRepository
        extends JpaRepository<Artist, String> {

}