package com.jpoparchive.back.concert.service;

import com.jpoparchive.back.external.musicbrainz.MusicBrainzClient;
import com.jpoparchive.back.external.musicbrainz.dto.MbSearchResponses;
import com.jpoparchive.back.music.search.JapaneseTitleReader;
import com.jpoparchive.back.music.search.LuceneQueryBuilder;
import com.jpoparchive.back.music.search.SearchAssistName;
import com.jpoparchive.back.music.search.SearchDataProvider;
import com.jpoparchive.back.music.search.SearchQueryNormalizer;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;

import java.util.ArrayList;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

// 세트리스트 곡 매칭
@Slf4j
@Service
@RequiredArgsConstructor
public class SetlistSongMatchingService {

    private final SearchDataProvider searchDataProvider;
    private final SearchQueryNormalizer normalizer;
    private final MusicBrainzClient musicBrainzClient;
    private final LuceneQueryBuilder luceneQueryBuilder;
    private final JapaneseTitleReader japaneseTitleReader;

//    // 한 번에 검색할 최대 곡 수
//    private static final int BATCH_SIZE = 5;

    // 일반 음원 발매 유형
    private static final Set<String> ORIGINAL_RELEASE_TYPES =
            Set.of("Album", "Single", "EP");

    // 세트리스트 곡명 기반 검색 후보 생성
    public Set<String> resolveTitles(
            String title,
            String artistName
    ) {
        Set<String> titles = new LinkedHashSet<>();

        if (title == null || title.isBlank()) {
            return titles;
        }

        // 원본 세트리스트 곡명 유지
        addTitle(titles, title);

        // 검색 보조 데이터 조회
        String searchName = normalizer.normalizeForMatch(title);

        List<SearchAssistName> matches =
                searchDataProvider.findExact("SONG", searchName);

        // 동일 아티스트의 검색 보조 데이터만 사용
        for (SearchAssistName match : matches) {

            if (!matchesArtist(artistName, match.relatedArtistName())) {
                continue;
            }

            addTitle(titles, match.originalName());
            addTitle(titles, match.koreanName());
            addTitle(titles, match.aliasName());
        }

        return titles;
    }

    // 아티스트 이름 비교
    private boolean matchesArtist(
            String artistName,
            String relatedArtistName
    ) {
        if (artistName == null
                || artistName.isBlank()
                || relatedArtistName == null
                || relatedArtistName.isBlank()) {
            return false;
        }

        return normalizer.normalizeForMatch(artistName)
                .equals(
                        normalizer.normalizeForMatch(relatedArtistName)
                );
    }

    // 유효한 검색 후보 추가
    private void addTitle(
            Set<String> titles,
            String title
    ) {
        if (title == null || title.isBlank()) {
            return;
        }

        titles.add(normalizer.normalize(title));
    }

    // 아티스트별 로마자 검색 인덱스 생성
    private Map<String, Set<String>> buildRomajiIndex(
            String artistName
    ) {
        Map<String, Set<String>> index =
                new LinkedHashMap<>();

        Set<String> processedTitles =
                new LinkedHashSet<>();

        List<SearchAssistName> searchData =
                searchDataProvider.getSearchData("SONG");

        for (SearchAssistName data : searchData) {

            if (!matchesArtist(
                    artistName,
                    data.relatedArtistName()
            )) {
                continue;
            }

            String originalTitle = data.originalName();

            if (originalTitle == null || originalTitle.isBlank()) {
                continue;
            }

            String title = removeThemeAnnotation(
                    normalizer.normalize(originalTitle)
            );

            if (title.isBlank() || !processedTitles.add(title)) {
                continue;
            }

            String romajiKey =
                    japaneseTitleReader.toRomajiKey(title);

            if (romajiKey == null || romajiKey.isBlank()) {
                continue;
            }

            index.computeIfAbsent(
                    romajiKey,
                    key -> new LinkedHashSet<>()
            ).add(title);
        }

        return index;
    }

    // 곡명 뒤에 붙은 애니메이션 주제가 설명 제거
    private String removeThemeAnnotation(String title) {

        return title.replaceFirst(
                "(?i)\\s*\\([^()]*(?:\\bOP\\b|\\bED\\b"
                        + "|主題歌|挿入歌|オープニング"
                        + "|エンディング)[^()]*\\)\\s*$",
                ""
        ).strip();
    }

    // 세트리스트 곡 일괄 매칭
    public Map<String, String> resolveSongs(
            List<String> originalTitles,
            String artistId,
            String artistName
    ) {
        Map<String, String> results =
                new LinkedHashMap<>();

        if (originalTitles == null
                || originalTitles.isEmpty()
                || artistId == null
                || artistId.isBlank()) {
            return results;
        }

        // 중복 곡명 제거
        List<String> titles = originalTitles.stream()
                .filter(Objects::nonNull)
                .filter(title -> !title.isBlank())
                .distinct()
                .toList();

        // 로마자 검색 인덱스 생성
        Map<String, Set<String>> romajiIndex =
                buildRomajiIndex(artistName);

        Map<String, Set<String>> candidates =
                new LinkedHashMap<>();

        Set<String> searchTitles =
                new LinkedHashSet<>();

        // 전체 곡의 검색 후보 생성
        for (String title : titles) {

            Set<String> resolvedTitles =
                    resolveTitles(title, artistName);

            String romajiKey =
                    japaneseTitleReader.normalizeKey(title);

            Set<String> romajiTitles =
                    romajiKey == null
                            ? Set.of()
                            : romajiIndex.getOrDefault(
                            romajiKey,
                            Set.of()
                    );

            for (String romajiTitle : romajiTitles) {
                addTitle(resolvedTitles, romajiTitle);
            }

            candidates.put(title, resolvedTitles);
            searchTitles.addAll(resolvedTitles);
        }

        if (searchTitles.isEmpty()) {
            return results;
        }

        // 전체 곡 일괄 검색
        var response =
                searchRecordings(searchTitles, artistId);

        // 검색 결과가 불완전하면 잘못된 매칭 방지
        if (!isComplete(response)) {

            log.warn("Recording 검색 결과가 불완전합니다: {}", artistId);

            return results;
        }

        // 확보한 결과에서 곡별 MBID 선택
        for (var entry : candidates.entrySet()) {

            findRecordingId(
                    response,
                    entry.getValue(),
                    artistId
            ).ifPresent(songId ->
                    results.put(entry.getKey(), songId)
            );
        }

        return results;
    }

    // 전체 Recording 검색 결과 확보
    private MbSearchResponses.RecordingSearch searchRecordings(
            Set<String> titles,
            String artistId
    ) {
        String query =
                luceneQueryBuilder.buildRecordingBatchQuery(
                        titles,
                        artistId
                );

        // 첫 페이지 요청
        var first =
                musicBrainzClient.searchRecordingsForMatching(
                        query,
                        0
                );

        if (first == null
                || first.recordings() == null
                || first.count() == null) {
            return first;
        }

        int total = first.count();

        List<MbSearchResponses.Recording> recordings =
                new ArrayList<>(first.recordings());

        // 검색 결과가 더 존재하는 경우만 추가 호출
        while (recordings.size() < total) {

            int offset = recordings.size();

            var next =
                    musicBrainzClient.searchRecordingsForMatching(
                            query,
                            offset
                    );

            if (next == null
                    || next.recordings() == null
                    || next.recordings().isEmpty()
                    || !Objects.equals(first.count(), next.count())
                    || !Objects.equals(next.offset(), offset)) {
                break;
            }

            recordings.addAll(next.recordings());
        }

        log.info(
                "Recording 일괄 검색: 검색어={}, 전체 결과={}, 확보 결과={}",
                titles.size(),
                total,
                recordings.size()
        );

        return new MbSearchResponses.RecordingSearch(
                total,
                0,
                recordings
        );
    }

    // 전체 검색 결과가 반환되었는지 확인
    private boolean isComplete(
            MbSearchResponses.RecordingSearch response
    ) {
        return response != null
                && response.recordings() != null
                && response.count() != null
                && response.count() <= response.recordings().size();
    }

    // Recording 매칭 진입점
    private Optional<String> findRecordingId(
            MbSearchResponses.RecordingSearch response,
            Set<String> titles,
            String artistId
    ) {
        return findRecordingId(
                response,
                titles,
                artistId,
                true
        );
    }

    // 곡명 및 아티스트 MBID 검증
    private Optional<String> findRecordingId(
            MbSearchResponses.RecordingSearch response,
            Set<String> titles,
            String artistId,
            boolean allowTitleExpansion
    ) {
        if (!isComplete(response)) {
            return Optional.empty();
        }

        Map<String, MbSearchResponses.Recording> matches =
                new LinkedHashMap<>();

        for (var recording : response.recordings()) {

            if (recording == null
                    || recording.id() == null
                    || recording.id().isBlank()) {
                continue;
            }

            // 곡명 일치 확인
            if (!matchesRecordingTitle(recording, titles)) {
                continue;
            }

            // 아티스트 MBID 일치 확인
            if (!matchesArtistId(recording, artistId)) {
                continue;
            }

            // 동일 Recording MBID 중복 제거
            matches.putIfAbsent(
                    recording.id(),
                    recording
            );
        }

        log.info(
                "곡 매칭 결과: 검색어={}, 검색 결과={}, 일치 후보={}",
                titles,
                response.recordings().size(),
                matches.size()
        );

        if (matches.size() > 1) {
            matches.values().forEach(this::logRecordingCandidate);
        }

        // 일반 음원 후보 추출
        List<MbSearchResponses.Recording> representativeCandidates =
                matches.values().stream()
                        .filter(this::isRepresentativeRecording)
                        .toList();

        // 번역판 의심 시 일본어 원곡 후보 재검색
        if (allowTitleExpansion) {

            Set<String> expandedTitles =
                    new LinkedHashSet<>(titles);

            for (var recording : representativeCandidates) {

                if (!hasPotentialTranslatedVersion(recording)) {
                    continue;
                }

                recording.releases().stream()
                        .filter(Objects::nonNull)
                        .filter(this::isOriginalRelease)
                        .filter(release ->
                                "Single".equals(
                                        release.releaseGroup().primaryType()
                                )
                        )
                        .filter(release ->
                                hasJapaneseScript(release.title())
                        )
                        .forEach(release ->
                                addTitle(expandedTitles, release.title())
                        );
            }

            // 새롭게 발견한 원곡 제목이 있는 경우에만 재검색
            if (!expandedTitles.equals(titles)) {

                log.info(
                        "원곡 후보 추가 검색: {} -> {}",
                        titles,
                        expandedTitles
                );

                return findRecordingId(
                        searchRecordings(expandedTitles, artistId),
                        expandedTitles,
                        artistId,
                        false
                );
            }
        }

        // 최초 발매일을 기준으로 대표 음원 선택
        Optional<String> selected =
                selectEarliestRecording(representativeCandidates)
                        .filter(recording ->
                                !hasPotentialTranslatedVersion(recording)
                        )
                        .map(MbSearchResponses.Recording::id);

        log.info(
                "대표 음원 매칭 결과: 검색어={}, 후보={}, 선택 MBID={}",
                titles,
                representativeCandidates.size(),
                selected.orElse(null)
        );

        return selected;
    }

    // 아티스트 MBID 비교
    private boolean matchesArtistId(
            MbSearchResponses.Recording recording,
            String artistId
    ) {
        if (recording.artistCredits() == null) {
            return false;
        }

        return recording.artistCredits().stream()
                .filter(Objects::nonNull)
                .anyMatch(credit ->
                        credit.artist() != null
                                && artistId.equals(credit.artist().id())
                );
    }

    // 곡명 완전 일치 여부
    private boolean matchesTitle(
            String title,
            Set<String> titles
    ) {
        return title != null
                && titles.contains(normalizer.normalize(title));
    }

    // Recording 제목, 별칭, 발매판 수록곡명 비교
    private boolean matchesRecordingTitle(
            MbSearchResponses.Recording recording,
            Set<String> titles
    ) {
        // Recording 자체 제목 비교
        if (matchesTitle(recording.title(), titles)) {
            return true;
        }

        // Recording 별칭 비교
        if (recording.aliases() != null) {

            for (var alias : recording.aliases()) {

                if (alias != null
                        && matchesTitle(alias.name(), titles)) {
                    return true;
                }
            }
        }

        // 발매판별 수록곡명 비교
        if (recording.releases() == null) {
            return false;
        }

        for (var release : recording.releases()) {

            if (release == null || release.media() == null) {
                continue;
            }

            for (var medium : release.media()) {

                if (medium == null || medium.tracks() == null) {
                    continue;
                }

                for (var track : medium.tracks()) {

                    if (track != null
                            && matchesTitle(track.title(), titles)) {
                        return true;
                    }
                }
            }
        }

        return false;
    }

    // 대표 음원 여부 판단
    private boolean isRepresentativeRecording(
            MbSearchResponses.Recording recording
    ) {
        // 영상 제외
        if (Boolean.TRUE.equals(recording.video())) {
            return false;
        }

        // 라이브, 믹스 등 별도 구분이 있는 Recording 제외
        if (recording.disambiguation() != null
                && !recording.disambiguation().isBlank()) {
            return false;
        }

        if (recording.releases() == null) {
            return false;
        }

        // 일반 정식 발매판에 포함된 Recording인지 확인
        return recording.releases().stream()
                .filter(Objects::nonNull)
                .anyMatch(this::isOriginalRelease);
    }

    // 일반 정식 발매판 여부
    private boolean isOriginalRelease(
            MbSearchResponses.RecordingRelease release
    ) {
        if (!"Official".equals(release.status())) {
            return false;
        }

        var group = release.releaseGroup();

        if (group == null || group.primaryType() == null) {
            return false;
        }

        if (!ORIGINAL_RELEASE_TYPES.contains(group.primaryType())) {
            return false;
        }

        // 라이브, 컴필레이션, 리믹스 등 별도 발매 유형 제외
        return group.secondaryTypes() == null
                || group.secondaryTypes().isEmpty();
    }

    // 번역판 의심 여부 확인
    private boolean hasPotentialTranslatedVersion(
            MbSearchResponses.Recording recording
    ) {
        if (recording.title() == null
                || !recording.title().matches(".*[A-Za-z].*")
                || hasJapaneseScript(recording.title())
                || recording.releases() == null) {
            return false;
        }

        // 영문 Recording이 일본어 싱글에 수록된 경우
        return recording.releases().stream()
                .filter(Objects::nonNull)
                .filter(this::isOriginalRelease)
                .filter(release ->
                        "Single".equals(
                                release.releaseGroup().primaryType()
                        )
                )
                .anyMatch(release ->
                        hasJapaneseScript(release.title())
                );
    }

    // 일본어 문자 포함 여부
    private boolean hasJapaneseScript(String value) {

        return value != null
                && value.matches(
                ".*[\\p{IsHan}\\p{IsHiragana}\\p{IsKatakana}].*"
        );
    }

    // 최초 발매일 기준 대표 Recording 선택
    private Optional<MbSearchResponses.Recording> selectEarliestRecording(
            List<MbSearchResponses.Recording> candidates
    ) {
        if (candidates.isEmpty()) {
            return Optional.empty();
        }

        if (candidates.size() == 1) {
            return Optional.of(candidates.get(0));
        }

        LocalDate earliestDate = null;

        MbSearchResponses.Recording selected = null;

        for (var candidate : candidates) {

            if (candidate.firstReleaseDate() == null) {
                return Optional.empty();
            }

            LocalDate releaseDate;

            try {
                releaseDate =
                        LocalDate.parse(candidate.firstReleaseDate());

            } catch (DateTimeParseException e) {

                // 발매일이 불완전하면 매칭 보류
                return Optional.empty();
            }

            if (earliestDate == null
                    || releaseDate.isBefore(earliestDate)) {

                earliestDate = releaseDate;
                selected = candidate;

            } else if (releaseDate.equals(earliestDate)) {

                // 최초 발매일이 같은 후보가 존재하면 매칭 보류
                selected = null;
            }
        }

        return Optional.ofNullable(selected);
    }

    // Recording 후보 상세 로그
    private void logRecordingCandidate(
            MbSearchResponses.Recording recording
    ) {
        List<String> releases =
                recording.releases() == null
                        ? List.of()
                        : recording.releases().stream()
                        .filter(Objects::nonNull)
                        .map(release -> {

                            var group = release.releaseGroup();

                            return String.format(
                                    "%s | %s | %s | %s | %s",
                                    release.title(),
                                    release.status(),
                                    release.date(),
                                    group == null
                                            ? null
                                            : group.primaryType(),
                                    group == null
                                            ? null
                                            : group.secondaryTypes()
                            );
                        })
                        .distinct()
                        .limit(5)
                        .toList();

        log.debug(
                "Recording 후보: 제목={}, MBID={}, 구분={}, "
                        + "비디오={}, 최초발매={}, 발매정보={}",
                recording.title(),
                recording.id(),
                recording.disambiguation(),
                recording.video(),
                recording.firstReleaseDate(),
                releases
        );
    }
}