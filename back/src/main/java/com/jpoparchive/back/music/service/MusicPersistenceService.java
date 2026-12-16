package com.jpoparchive.back.music.service;

import com.jpoparchive.back.external.musicbrainz.dto.MbDetailResponses;
import com.jpoparchive.back.external.musicbrainz.dto.MbSearchResponses;
import com.jpoparchive.back.music.entity.*;
import com.jpoparchive.back.music.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

// 음악 데이터 저장 및 갱신
@Service
@RequiredArgsConstructor
public class MusicPersistenceService {

    private final ArtistRepository artistRepository;
    private final AlbumRepository albumRepository;
    private final SongRepository songRepository;
    private final AlbumReleaseRepository albumReleaseRepository;
    private final AlbumTrackRepository albumTrackRepository;

    // 아티스트 정보 저장 및 갱신
    @Transactional
    public Artist saveArtist(
            MbDetailResponses.Artist source,
            String imageUrl
    ) {
        Artist artist = artistRepository.findById(source.id())
                .orElseGet(() -> new Artist(
                        source.id(),
                        source.name(),
                        null
                ));

        List<String> aliases = source.aliases() == null
                ? List.of()
                : source.aliases().stream()
                .map(MbDetailResponses.Alias::name)
                .toList();

        String beginDate = source.lifeSpan() == null
                ? null
                : source.lifeSpan().begin();

        artist.updateInfo(
                source.name(),
                aliases,
                source.country(),
                beginDate,
                source.type(),
                source.disambiguation()
        );

        // 이미지 조회 실패 시 기존 이미지 유지
        if (imageUrl != null && !imageUrl.isBlank()) {
            artist.updateImage(imageUrl);
        }

        return artistRepository.save(artist);
    }

    // 앨범 정보 저장 및 갱신
    @Transactional
    public Album saveAlbum(
            MbDetailResponses.ReleaseGroup source,
            String imageUrl
    ) {
        return saveAlbumInfo(source, imageUrl);
    }

    // 곡 정보 저장 및 갱신
    @Transactional
    public Song saveSong(
            MbDetailResponses.Recording source,
            String imageUrl,
            String imageSourceUrl
    ) {
        Song song = songRepository.findById(source.id())
                .orElseGet(() -> new Song(source.id()));

        song.updateInfo(
                source.title(),
                toDuration(source.length()),
                source.firstReleaseDate(),
                imageUrl == null ? song.getImageUrl() : imageUrl,
                imageSourceUrl == null
                        ? song.getImageSourceUrl()
                        : imageSourceUrl,
                toArtistCredits(source.artistCredits())
        );

        return songRepository.save(song);
    }

    // 앨범 및 대표 발매판 저장
    @Transactional
    public AlbumRelease saveAlbumDetail(
            MbDetailResponses.ReleaseGroup albumSource,
            MbDetailResponses.Release releaseSource,
            String imageUrl,
            boolean representative
    ) {
        Album album = saveAlbumInfo(albumSource, imageUrl);

        AlbumRelease release = albumReleaseRepository
                .findById(releaseSource.id())
                .orElseGet(() -> new AlbumRelease(
                        releaseSource.id(),
                        album
                ));

        release.updateInfo(
                releaseSource.date(),
                releaseSource.country(),
                toMediaInfo(releaseSource.media())
        );

        release = albumReleaseRepository.save(release);

        saveTracks(release, releaseSource.media());

        // 발매판 및 수록곡 갱신 완료
        release.markSynced();

        // 대표 발매판인 경우에만 앨범에 연결
        if (representative) {
            album.updateRepresentativeRelease(release.getReleaseId());
        }

        return release;
    }

    // 아티스트 이미지 단독 갱신
    @Transactional
    public Artist updateArtistImage(
            String artistId,
            String imageUrl
    ) {
        Artist artist = artistRepository.findById(artistId)
                .orElseThrow();

        // 이미지 조회 실패 시 기존 이미지 및 갱신 시각 유지
        if (imageUrl != null && !imageUrl.isBlank()) {
            artist.updateImage(imageUrl);
        }

        return artist;
    }

    // 앨범 기본 정보 저장
    private Album saveAlbumInfo(
            MbDetailResponses.ReleaseGroup source,
            String imageUrl
    ) {
        Album album = albumRepository.findById(source.id())
                .orElseGet(() -> new Album(source.id()));

        album.updateInfo(
                source.title(),
                source.firstReleaseDate(),
                source.primaryType(),
                imageUrl == null ? album.getImageUrl() : imageUrl,
                toArtistCredits(source.artistCredits())
        );

        return albumRepository.save(album);
    }

    // 발매판 수록곡 저장
    private void saveTracks(
            AlbumRelease release,
            List<MbDetailResponses.Medium> media
    ) {
        if (media == null) {
            throw new IllegalArgumentException(
                    "발매판 디스크 정보가 없습니다."
            );
        }

        List<AlbumTrack> tracks = new ArrayList<>();

        for (MbDetailResponses.Medium disc : media) {

            if (disc.tracks() == null) {
                throw new IllegalArgumentException(
                        "발매판 수록곡 정보가 없습니다."
                );
            }

            for (MbDetailResponses.Track source : disc.tracks()) {

                Song song = getOrCreateTrackSong(source);

                AlbumTrack track = albumTrackRepository
                        .findById(source.id())
                        .orElseGet(() -> new AlbumTrack(
                                source.id(),
                                release
                        ));

                track.updateInfo(
                        song,
                        source.title(),
                        disc.position(),
                        source.position(),
                        source.number(),
                        toDuration(source.length())
                );

                tracks.add(track);
            }
        }

        albumTrackRepository.saveAll(tracks);
    }

    // 수록곡에 연결된 곡 조회 및 신규 저장
    private Song getOrCreateTrackSong(
            MbDetailResponses.Track track
    ) {
        MbDetailResponses.Recording recording = track.recording();

        if (recording == null || recording.id() == null) {
            return null;
        }

        return songRepository.findById(recording.id())
                .orElseGet(() -> {
                    Song song = new Song(recording.id());

                    song.initializeBasicInfo(
                            recording.title() == null
                                    ? track.title()
                                    : recording.title(),
                            toDuration(recording.length() == null
                                    ? track.length()
                                    : recording.length()),
                            toArtistCredits(recording.artistCredits())
                    );

                    return songRepository.save(song);
                });
    }

    // 참여 아티스트 정보 변환
    private List<ArtistCredit> toArtistCredits(
            List<MbSearchResponses.ArtistCredit> credits
    ) {
        if (credits == null) {
            return List.of();
        }

        return credits.stream()
                .filter(credit -> credit != null
                        && credit.artist() != null)
                .map(credit -> new ArtistCredit(
                        credit.artist().id(),
                        credit.artist().name()
                ))
                .toList();
    }

    // 디스크 구성 정보 변환
    private List<MediaInfo> toMediaInfo(
            List<MbDetailResponses.Medium> media
    ) {
        if (media == null) {
            return List.of();
        }

        return media.stream()
                .map(disc -> new MediaInfo(
                        disc.position(),
                        disc.format(),
                        disc.trackCount()
                ))
                .toList();
    }

    // DB 재생 시간 자료형 변환
    private Integer toDuration(Long duration) {
        return duration == null
                ? null
                : Math.toIntExact(duration);
    }
}