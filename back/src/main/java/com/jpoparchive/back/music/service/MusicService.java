package com.jpoparchive.back.music.service;

import com.jpoparchive.back.external.MusicBrainzClient;
import com.jpoparchive.back.music.dto.SearchRequest;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class MusicService {

    public final MusicBrainzClient musicBrainzClient;

    public MusicService(MusicBrainzClient musicBrainzClient){
        this.musicBrainzClient = musicBrainzClient;
    }
    public Map<?,?> search(SearchRequest request){
        return musicBrainzClient.search(request.type(), request.query());
    }
}
