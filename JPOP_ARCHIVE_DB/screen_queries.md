# J-POP ARCHIVE 화면별 조회 쿼리

16개 일반 사용자 화면 / Q01~Q43 · 검수용 초안

기존 조회 SQL을 기반으로 정리하였다. 동일 SQL은 최초 작성 화면을 참조하고 조회 조건이 다른 경우에는 별도 SQL을 표시한다. SET은 실행 예시이며 실제 회원·대상 ID는 백엔드에서 전달한다. 상태 코드와 더보기의 21건은 기존 초안의 값으로 팀 합의 전이다. 수정본의 실제 MySQL 재실행 및 원본 화면 이미지 대조는 미완료.

기준 자료: J-POP ARCHIVE 요건정의서 공유용 / 2조 WBS / GitHub feature/1.3.1-db-design schema.sql

## SCR-001 메인 화면

### 다가오는 예매 (Q01)

- 가수 이미지 URL
- 가수 이름
- 예매 날짜 및 시간
- 예매 유형
내가 원했던 조건: 회원은 즐겨찾기한 가수의 예매를 우선 표시하고, 부족한 자리는 다른 가수의 예매로 채운다. 비회원은 가까운 예매 일정부터 표시한다. 처음 요청은 3건, 최신 요건정의서는 최대 5건이다.

별칭: a = artists (아티스트), ca = concert_artists (공연 출연자), ts = ticket_sales (예매), c = concerts (공연), cs = concert_sessions (공연 회차), f = favorites (즐겨찾기)


```sql
SET @member_id = 1;
SELECT
    a.image_url,
    COALESCE(a.name, ca.artist_name) AS name,
    ts.start_at,
    ts.sale_type,
    ts.concert_id,
    ts.ticket_sale_id
FROM ticket_sales ts
JOIN concerts c ON ts.concert_id = c.concert_id
LEFT JOIN concert_sessions cs ON ts.session_id = cs.session_id AND cs.concert_id = c.concert_id
LEFT JOIN concert_artists ca ON ca.concert_artist_id = (
    SELECT ca.concert_artist_id
    FROM concert_artists ca
    LEFT JOIN favorites f ON f.artist_id = ca.artist_id AND f.member_id = @member_id
    WHERE ca.concert_id = ts.concert_id
    ORDER BY f.member_id DESC, ca.concert_artist_id
    LIMIT 1
)
LEFT JOIN artists a ON a.artist_id = ca.artist_id
LEFT JOIN favorites f ON f.artist_id = ca.artist_id AND f.member_id = @member_id
WHERE ts.start_at >= NOW()
  AND ts.status NOT IN ('CANCELLED','CANCELED','POSTPONED','COMPLETED')
  AND c.status NOT IN ('CANCELLED','CANCELED','POSTPONED','COMPLETED')
  AND (ts.session_id IS NULL OR cs.status NOT IN ('CANCELLED','CANCELED','POSTPONED','COMPLETED'))
ORDER BY f.member_id DESC, ts.start_at, ts.ticket_sale_id
LIMIT 5;
```

### 다가오는 공연 (Q02)

- 가수 이미지 URL
- 가수 이름
- 공연 날짜
- 공연 장소
내가 원했던 조건: 다가오는 예매와 동일한 우선순위를 적용하여 가까운 공연 일정을 표시한다. 최신 요건정의서 기준 최대 5건이다.

별칭: a = artists (아티스트), ca = concert_artists (공연 출연자), cs = concert_sessions (공연 회차), c = concerts (공연), f = favorites (즐겨찾기)


```sql
SET @member_id = 1;
SELECT
    a.image_url,
    COALESCE(a.name, ca.artist_name) AS name,
    cs.concert_date,
    COALESCE(cs.venue_name, c.venue_name) AS venue_name,
    cs.concert_id,
    cs.session_id
FROM concert_sessions cs
JOIN concerts c ON cs.concert_id = c.concert_id
LEFT JOIN concert_artists ca ON ca.concert_artist_id = (
    SELECT ca.concert_artist_id
    FROM concert_artists ca
    LEFT JOIN favorites f ON f.artist_id = ca.artist_id AND f.member_id = @member_id
    WHERE ca.concert_id = cs.concert_id
    ORDER BY f.member_id DESC, ca.concert_artist_id
    LIMIT 1
)
LEFT JOIN artists a ON a.artist_id = ca.artist_id
LEFT JOIN favorites f ON f.artist_id = ca.artist_id AND f.member_id = @member_id
WHERE (cs.concert_date > CURDATE() OR (cs.concert_date = CURDATE() AND (cs.start_time IS NULL OR cs.start_time >= TIME(NOW()))))
  AND (cs.end_at IS NULL OR cs.end_at > NOW())
  AND cs.status NOT IN ('CANCELLED','CANCELED','POSTPONED','COMPLETED','IN_PROGRESS')
  AND c.status NOT IN ('CANCELLED','CANCELED','POSTPONED','COMPLETED')
ORDER BY f.member_id DESC, cs.concert_date, cs.start_time IS NULL, cs.start_time, cs.session_id
LIMIT 5;
```

### 나의 최근 공연 후기 (Q03)

- 가수 이미지 URL 및 이름
- 내가 작성한 후기 제목
- 작성 날짜
내가 원했던 조건: 로그인한 회원이 작성한 최근 공연 후기 3건을 표시한다. 비회원에게는 표시하지 않는다.

별칭: a = artists (아티스트), r = reviews (공연 후기 및 음악 감상), ca = concert_artists (공연 출연자), rs = review_sessions (후기별 공연 회차), cs = concert_sessions (공연 회차)


```sql
SET @member_id = 1;
SELECT
    a.image_url,
    r.title,
    a.korean_name,
    COALESCE(a.name, ca.artist_name) AS name,
    r.created_at,
    r.review_id
FROM reviews r
JOIN concert_sessions cs ON cs.session_id = (
    SELECT MIN(rs.session_id) FROM review_sessions rs WHERE rs.review_id = r.review_id
)
LEFT JOIN concert_artists ca ON ca.concert_artist_id = (
    SELECT MIN(ca.concert_artist_id) FROM concert_artists ca WHERE ca.concert_id = cs.concert_id
)
LEFT JOIN artists a ON ca.artist_id = a.artist_id
WHERE r.member_id = @member_id AND r.review_type = 'CONCERT'
ORDER BY r.created_at DESC, r.review_id DESC
LIMIT 3;
```

### 캘린더 공연 일정 (Q42)

- 공연명 및 출연 가수
- 공연 이미지
- 공연 날짜·시간 및 장소
- 공연 진행 상태
- 내 후기 작성 여부
내가 원했던 조건: 월별·날짜별 공연 조회, 공연명·가수명 검색, 즐겨찾기 필터링을 지원한다. 내 후기가 있는 회차는 다른 색으로 표시한다.

별칭: c = concerts (공연), cs = concert_sessions (공연 회차), ca = concert_artists (공연 출연자), a = artists (아티스트), r = reviews (공연 후기 및 음악 감상), rs = review_sessions (후기별 공연 회차), f = favorites (즐겨찾기)


```sql
SET @artist_id = NULL, @favorites_only = 0, @from_date = '2026-12-01', @keyword = '', @member_id = 1, @to_date = '2027-01-01';
SELECT
    c.concert_id,
    cs.session_id,
    c.name AS concert_name,
    c.image_url,
    cs.concert_date AS event_date,
    cs.start_time,
    cs.end_at,
    COALESCE(cs.venue_name, c.venue_name) AS venue_name,
    c.status AS concert_status,
    cs.status AS session_status,
    'CONCERT' AS event_type,
    (SELECT JSON_ARRAYAGG(JSON_OBJECT('artist_id', ca.artist_id,
                       'name', COALESCE(a.name, ca.artist_name)))
            FROM concert_artists ca
            LEFT JOIN artists a ON a.artist_id = ca.artist_id
            WHERE ca.concert_id = c.concert_id) AS artist_credits,
    EXISTS (SELECT 1 FROM review_sessions rs
                   JOIN reviews r ON r.review_id = rs.review_id
                   WHERE rs.session_id = cs.session_id
                     AND r.member_id = @member_id
                     AND r.review_type = 'CONCERT') AS is_attended
FROM concert_sessions cs
JOIN concerts c ON c.concert_id = cs.concert_id
WHERE cs.concert_date >= @from_date AND cs.concert_date < @to_date
  AND (@keyword = '' OR LOCATE(LOWER(@keyword), LOWER(c.name)) > 0
       OR EXISTS (SELECT 1 FROM concert_artists ca
                  LEFT JOIN artists a ON a.artist_id = ca.artist_id
                  WHERE ca.concert_id = c.concert_id
                    AND (LOCATE(LOWER(@keyword), LOWER(a.name)) > 0
                      OR LOCATE(LOWER(@keyword), LOWER(a.korean_name)) > 0
                      OR LOCATE(LOWER(@keyword), LOWER(ca.artist_name)) > 0)))
  AND ((@artist_id IS NULL AND @favorites_only = FALSE)
       OR EXISTS (SELECT 1 FROM concert_artists ca
                  LEFT JOIN favorites f ON f.artist_id = ca.artist_id
                    AND f.member_id = @member_id
                  WHERE ca.concert_id = c.concert_id
                    AND (@artist_id IS NULL OR ca.artist_id = @artist_id)
                    AND (@favorites_only = FALSE OR f.member_id IS NOT NULL)))
ORDER BY cs.concert_date, cs.start_time IS NULL, cs.start_time, cs.session_id;
```

### 캘린더 예매 일정 (Q43)

- 공연명 및 출연 가수
- 공연 이미지
- 예매 날짜·시간 및 유형
- 예매처 및 진행 상태
내가 원했던 조건: 월별·날짜별 예매 조회, 공연명·가수명 검색, 즐겨찾기 필터링을 지원한다. 캘린더는 취소·종료 상태도 표시할 수 있도록 상태값을 반환한다.

별칭: ts = ticket_sales (예매), c = concerts (공연), cs = concert_sessions (공연 회차), ca = concert_artists (공연 출연자), a = artists (아티스트), f = favorites (즐겨찾기)


```sql
SET @artist_id = NULL, @favorites_only = 0, @from_date = '2026-12-01', @keyword = '', @member_id = 1, @to_date = '2027-01-01';
SELECT
    ts.ticket_sale_id,
    c.concert_id,
    ts.session_id,
    c.name AS concert_name,
    c.image_url,
    DATE(ts.start_at) AS event_date,
    ts.start_at,
    ts.end_at,
    ts.sale_type,
    ts.vendor,
    ts.sale_url,
    ts.status AS ticket_status,
    c.status AS concert_status,
    cs.status AS session_status,
    'TICKET' AS event_type,
    (SELECT JSON_ARRAYAGG(JSON_OBJECT('artist_id', ca.artist_id,
                       'name', COALESCE(a.name, ca.artist_name)))
            FROM concert_artists ca
            LEFT JOIN artists a ON a.artist_id = ca.artist_id
            WHERE ca.concert_id = c.concert_id) AS artist_credits
FROM ticket_sales ts
JOIN concerts c ON c.concert_id = ts.concert_id
LEFT JOIN concert_sessions cs ON cs.session_id = ts.session_id
                             AND cs.concert_id = c.concert_id
WHERE ts.start_at >= @from_date AND ts.start_at < @to_date
  AND (@keyword = '' OR LOCATE(LOWER(@keyword), LOWER(c.name)) > 0
       OR EXISTS (SELECT 1 FROM concert_artists ca
                  LEFT JOIN artists a ON a.artist_id = ca.artist_id
                  WHERE ca.concert_id = c.concert_id
                    AND (LOCATE(LOWER(@keyword), LOWER(a.name)) > 0
                      OR LOCATE(LOWER(@keyword), LOWER(a.korean_name)) > 0
                      OR LOCATE(LOWER(@keyword), LOWER(ca.artist_name)) > 0)))
  AND ((@artist_id IS NULL AND @favorites_only = FALSE)
       OR EXISTS (SELECT 1 FROM concert_artists ca
                  LEFT JOIN favorites f ON f.artist_id = ca.artist_id
                    AND f.member_id = @member_id
                  WHERE ca.concert_id = c.concert_id
                    AND (@artist_id IS NULL OR ca.artist_id = @artist_id)
                    AND (@favorites_only = FALSE OR f.member_id IS NOT NULL)))
ORDER BY ts.start_at, ts.ticket_sale_id;
```

## SCR-002 음악 정보 검색

### 곡 검색 (Q04)

- 곡 이미지 URL
- 곡명
- 가수명
내가 원했던 조건: 곡을 검색하고 곡 상세 화면으로 이동한다. 완전 일치 결과를 우선 표시하며 실제 검색은 MusicBrainz와 검색 보조 데이터를 활용한다. 곡 이미지는 최초 요청을 유지한다.

별칭: s = songs (곡)


```sql
SET @keyword = 'Lemon';
SELECT
    s.image_url,
    s.name,
    s.artist_credits,
    s.song_id
FROM songs s
WHERE @keyword <> '' AND (LOWER(s.name) LIKE CONCAT('%', LOWER(@keyword), '%')
   OR LOWER(s.korean_name) LIKE CONCAT('%', LOWER(@keyword), '%'))
ORDER BY CASE WHEN LOWER(s.name) = LOWER(@keyword) OR LOWER(s.korean_name) = LOWER(@keyword) THEN 0 ELSE 1 END, s.name, s.song_id;
```

### 아티스트 검색 (Q05)

- 가수 이미지 URL
- 가수명
- 즐겨찾기 여부
내가 원했던 조건: 가수를 검색하고 아티스트 상세 화면으로 이동한다. 회원은 즐겨찾기 여부를 확인한다. 완전 일치를 우선한다.

별칭: a = artists (아티스트), f = favorites (즐겨찾기)


```sql
SET @keyword = 'Ado', @member_id = 1;
SELECT
    a.image_url,
    a.name,
    (f.artist_id IS NOT NULL) AS is_favorite,
    a.artist_id
FROM artists a
LEFT JOIN favorites f ON a.artist_id = f.artist_id
    AND f.member_id = @member_id
WHERE @keyword <> '' AND (LOWER(a.name) LIKE CONCAT('%', LOWER(@keyword), '%')
   OR LOWER(a.korean_name) LIKE CONCAT('%', LOWER(@keyword), '%'))
ORDER BY CASE WHEN LOWER(a.name) = LOWER(@keyword) OR LOWER(a.korean_name) = LOWER(@keyword) THEN 0 ELSE 1 END, a.name, a.artist_id;
```

### 앨범 검색 (Q06)

- 앨범 이미지 URL
- 앨범명
- 가수명
- 발매 연도
내가 원했던 조건: 앨범을 검색하고 앨범 상세 화면으로 이동한다. 완전 일치를 우선한다.

별칭: al = albums (앨범)


```sql
SET @keyword = '테스트 앨범 1';
SELECT
    al.image_url,
    al.name,
    al.artist_credits,
    LEFT(al.first_release_date, 4) AS release_year,
    al.album_id
FROM albums al
WHERE @keyword <> '' AND LOWER(al.name) LIKE CONCAT('%', LOWER(@keyword), '%')
ORDER BY CASE WHEN LOWER(al.name) = LOWER(@keyword) THEN 0 ELSE 1 END, al.name, al.album_id;
```

### 검색 보조 후보 (Q24)

- 한국어 명칭 및 별칭
- 원문 명칭
- 관련 가수명
내가 원했던 조건: 한국어명 및 별칭으로 원문을 찾아 외부 검색어를 보완한다.

별칭: san = search_assist_names (검색 보조 데이터)


```sql
SET @keyword = '요아소비', @target_type = 'ARTIST';
SELECT
    san.original_name,
    san.korean_name,
    san.alias_name,
    san.related_artist_name
FROM search_assist_names san
WHERE san.target_type = @target_type AND @target_type IN ('ARTIST','SONG')
  AND @keyword <> '' AND (LOWER(san.search_name) = LOWER(@keyword)
      OR LOWER(san.korean_name) = LOWER(@keyword) OR LOWER(san.alias_name) = LOWER(@keyword)
      OR LOWER(san.original_name) = LOWER(@keyword))
ORDER BY san.search_id;
```

## SCR-003 아티스트 상세

### 아티스트 기본 정보 (Q07)

- 가수 이미지 URL
- 원문 이름, 한국어 이름 및 별칭
- 국가 및 활동 시작 연도
- 즐겨찾기 여부
내가 원했던 조건: 선택한 가수의 기본 정보를 표시한다. 최신 요건정의서에 따라 별칭도 표시한다.

별칭: a = artists (아티스트), f = favorites (즐겨찾기)


```sql
SET @artist_id = 'A001', @member_id = 1;
SELECT
    a.image_url,
    a.name,
    a.korean_name,
    a.country,
    a.aliases,
    LEFT(a.begin_date, 4) AS begin_year,
    (f.artist_id IS NOT NULL) AS is_favorite,
    a.artist_id
FROM artists a
LEFT JOIN favorites f ON a.artist_id = f.artist_id
    AND f.member_id = @member_id
WHERE a.artist_id = @artist_id;
```

### 아티스트의 예정 공연 (Q08)

- 공연 이미지
- 공연명
- 날짜 및 시간
- 장소
내가 원했던 조건: 선택한 가수의 예정 공연을 가까운 순으로 3건 표시한다.

별칭: c = concerts (공연), cs = concert_sessions (공연 회차), ca = concert_artists (공연 출연자)


```sql
SET @artist_id = 'A001';
SELECT
    c.image_url,
    c.name,
    cs.concert_date,
    cs.start_time,
    COALESCE(cs.venue_name, c.venue_name) AS venue_name,
    c.concert_id,
    cs.session_id
FROM concert_sessions cs
JOIN concerts c ON cs.concert_id = c.concert_id
WHERE EXISTS (SELECT 1 FROM concert_artists ca WHERE ca.concert_id = c.concert_id AND ca.artist_id = @artist_id)
  AND (cs.concert_date > CURDATE() OR (cs.concert_date = CURDATE() AND (cs.start_time IS NULL OR cs.start_time >= TIME(NOW()))))
  AND (cs.end_at IS NULL OR cs.end_at > NOW())
  AND cs.status NOT IN ('CANCELLED','CANCELED','POSTPONED','COMPLETED','IN_PROGRESS')
  AND c.status NOT IN ('CANCELLED','CANCELED','POSTPONED','COMPLETED')
ORDER BY cs.concert_date, cs.start_time IS NULL, cs.start_time, cs.session_id
LIMIT 3;
```

### 아티스트의 지난 공연 (Q09)

- 공연 이미지
- 공연명
- 날짜 및 시간
- 장소
내가 원했던 조건: 처음에는 최근 2건을 오래된 순으로 요청했으나 최신 요건정의서는 최근 3건 내림차순이다. 실제 국내외 과거 공연은 setlist.fm을 통해 조회한다.

별칭: c = concerts (공연), cs = concert_sessions (공연 회차), ca = concert_artists (공연 출연자)


```sql
SET @artist_id = 'A001';
SELECT
    c.image_url,
    c.name,
    cs.concert_date,
    cs.start_time,
    COALESCE(cs.venue_name, c.venue_name) AS venue_name,
    c.concert_id,
    cs.session_id
FROM concert_sessions cs
JOIN concerts c ON cs.concert_id = c.concert_id
WHERE EXISTS (SELECT 1 FROM concert_artists ca WHERE ca.concert_id = c.concert_id AND ca.artist_id = @artist_id)
  AND (cs.concert_date < CURDATE() OR cs.status = 'COMPLETED' OR cs.end_at <= NOW())
  AND cs.status NOT IN ('CANCELLED','CANCELED','POSTPONED')
  AND c.status NOT IN ('CANCELLED','CANCELED','POSTPONED')
ORDER BY cs.concert_date DESC, cs.start_time DESC, cs.session_id DESC
LIMIT 3;
```

### 최근 발매 앨범 (Q10)

- 앨범 이미지
- 앨범명
- 발매 연도
- 발매 유형
내가 원했던 조건: 유형 구분 없이 최근 발매 앨범 3건을 최신순으로 표시한다.

별칭: al = albums (앨범)


```sql
SET @artist_id = 'A001';
SELECT
    al.image_url,
    al.name,
    LEFT(al.first_release_date, 4) AS release_year,
    al.album_type,
    al.album_id
FROM albums al
WHERE JSON_SEARCH(
    al.artist_credits, 'one', @artist_id, NULL, '$[*].artist.id'
) IS NOT NULL
ORDER BY al.first_release_date DESC, al.album_id
LIMIT 3;
```

## SCR-004 앨범 상세

### 앨범 기본 정보 (Q11)

- 앨범 이미지 URL
- 앨범명 및 유형
- 가수명
- 발매일 및 수록곡 수
내가 원했던 조건: 선택한 앨범의 기본 정보를 조회한다. 대표 발매판의 수록곡 수를 표시한다.

별칭: al = albums (앨범), ar = album_releases (개별 발매판), at = album_tracks (앨범 수록곡)


```sql
SET @album_id = 'AL001', @release_id = 'R001';
SELECT
    al.image_url,
    al.album_type,
    al.name,
    al.artist_credits,
    al.first_release_date,
    CASE WHEN ar.release_id IS NULL THEN NULL ELSE
               (SELECT COUNT(*) FROM album_tracks at WHERE at.release_id = ar.release_id)
           END AS track_count,
    ar.release_id,
    al.album_id
FROM albums al
LEFT JOIN album_releases ar ON al.album_id = ar.album_id
    AND ar.release_id = @release_id
WHERE al.album_id = @album_id;
```

### 수록곡 목록 (Q12)

- 곡 순서 및 트랙 번호
- 곡명
- 재생 시간
내가 원했던 조건: 선택한 발매판의 수록곡을 실제 수록 순서대로 표시한다.

별칭: at = album_tracks (앨범 수록곡), ar = album_releases (개별 발매판)


```sql
SET @album_id = 'AL001', @release_id = 'R001';
SELECT
    at.track_number,
    at.disc_no,
    at.track_position,
    at.track_id,
    at.title,
    at.duration_ms,
    at.song_id
FROM album_tracks at
JOIN album_releases ar ON at.release_id = ar.release_id
WHERE ar.album_id = @album_id
  AND at.release_id = @release_id
ORDER BY at.disc_no, at.track_position, at.track_id;
```

### 앨범 감상 목록 (Q18)

- 감상 제목 및 본문
- 작성일 및 공개 여부
- 타인 감상의 프로필·닉네임·좋아요 및 댓글 수
내가 원했던 조건: 본인의 공개·비공개 감상과 다른 사용자의 공개 감상을 탭으로 구분하고 작성일 최신순으로 표시한다.

별칭: r = reviews (공연 후기 및 음악 감상), m = members (회원), rl = review_likes (좋아요), cm = comments (댓글)


```sql
SET @album_id = 'AL001', @member_id = 1, @tab = 'MINE';
SELECT
    r.review_id,
    r.title,
    r.body_json,
    r.created_at,
    r.is_public,
    m.profile_image_url,
    m.nickname,
    (SELECT COUNT(*) FROM review_likes rl WHERE rl.review_id = r.review_id) AS like_count,
    (SELECT COUNT(*) FROM comments cm WHERE cm.review_id = r.review_id) AS comment_count
FROM reviews r
JOIN members m ON r.member_id = m.id
WHERE r.review_type = 'ALBUM' AND r.album_id = @album_id
  AND ((@tab = 'MINE' AND r.member_id = @member_id)
    OR (@tab = 'OTHER' AND r.is_public = TRUE
        AND (@member_id IS NULL OR r.member_id <> @member_id)))
ORDER BY r.created_at DESC, r.review_id DESC;
```

## SCR-005 곡 상세

### 곡 기본 정보 (Q13)

- 곡 이미지 URL
- 곡명
- 가수명
- 최초 발매일
- 재생 시간
내가 원했던 조건: 선택한 곡의 기본 정보를 표시한다.

별칭: s = songs (곡)


```sql
SET @song_id = 'S001';
SELECT
    s.image_url,
    s.name,
    s.artist_credits,
    s.first_release_date,
    s.duration_ms,
    s.song_id
FROM songs s
WHERE s.song_id = @song_id;
```

### 수록 앨범 (Q14)

- 앨범 이미지
- 앨범명
- 발매 연도 및 유형
내가 원했던 조건: 해당 곡의 수록 앨범을 중복 없이 최신순으로 표시한다.

별칭: al = albums (앨범), ar = album_releases (개별 발매판), at = album_tracks (앨범 수록곡)


```sql
SET @song_id = 'S001';
SELECT
    al.image_url,
    al.name,
    al.first_release_date,
    LEFT(al.first_release_date, 4) AS release_year,
    al.album_type,
    al.album_id
FROM albums al
WHERE EXISTS (
    SELECT 1
    FROM album_releases ar
    JOIN album_tracks at ON ar.release_id = at.release_id
    WHERE ar.album_id = al.album_id AND at.song_id = @song_id
)
ORDER BY al.first_release_date DESC, al.album_id;
```

### 곡 감상 목록 (Q25)

- 제목 및 감상 내용
- 작성일 및 공개 여부
- 관련 공연명 또는 앨범명
- 다른 사용자의 프로필·닉네임·좋아요 및 댓글 수
내가 원했던 조건: 독립 곡 감상과 앨범·공연 후기 내 해당 곡의 감상을 통합 조회한다. 본인의 공개·비공개 및 타인의 공개 감상을 탭으로 구분한다.

별칭: r = reviews (공연 후기 및 음악 감상), sr = review_song_reviews (곡별 감상), m = members (회원), rl = review_likes (좋아요), cm = comments (댓글), al = albums (앨범), c = concerts (공연), st = setlist_tracks (세트리스트 연주곡), sl = setlists (세트리스트), cs = concert_sessions (공연 회차)


```sql
SET @member_id = 1, @song_id = 'S001', @tab = 'MINE';
SELECT
    r.review_id,
    sr.block_id,
    r.title,
    CASE WHEN sr.block_id IS NULL THEN r.body_json END AS body_json,
    sr.content AS song_content,
    r.created_at,
    r.is_public,
    m.profile_image_url,
    m.nickname,
    (SELECT COUNT(*) FROM review_likes rl WHERE rl.review_id = r.review_id) AS like_count,
    (SELECT COUNT(*) FROM comments cm WHERE cm.review_id = r.review_id) AS comment_count,
    al.album_id,
    al.name AS album_name,
    c.concert_id,
    c.name AS concert_name
FROM reviews r
JOIN members m ON r.member_id = m.id
LEFT JOIN review_song_reviews sr ON r.review_id = sr.review_id
    AND sr.song_id = @song_id AND r.review_type IN ('ALBUM', 'CONCERT')
LEFT JOIN albums al ON r.album_id = al.album_id
LEFT JOIN setlist_tracks st ON sr.setlist_track_id = st.setlist_track_id
LEFT JOIN setlists sl ON st.setlist_id = sl.setlist_id
LEFT JOIN concert_sessions cs ON sl.session_id = cs.session_id
LEFT JOIN concerts c ON cs.concert_id = c.concert_id
WHERE ((r.review_type = 'SONG' AND r.song_id = @song_id) OR sr.block_id IS NOT NULL)
  AND ((@tab = 'MINE' AND r.member_id = @member_id)
    OR (@tab = 'OTHER' AND r.is_public = TRUE
        AND (@member_id IS NULL OR r.member_id <> @member_id)))
ORDER BY r.created_at DESC, r.review_id DESC, sr.block_id;
```

## SCR-007 공연 상세

### 공연 기본 정보 및 전체 회차 (Q15)

- 공연 이미지 URL
- 공연명 및 가수명
- 공연 날짜·시간 및 장소
- 공연 상태
내가 원했던 조건: 공연의 기본 정보와 확인된 회차를 표시한다. 회차가 확인되지 않으면 임의 생성하지 않는다.

별칭: c = concerts (공연), ca = concert_artists (공연 출연자), a = artists (아티스트), cs = concert_sessions (공연 회차)


```sql
SET @concert_id = 5;
SELECT
    c.concert_id,
    c.image_url,
    c.name,
    (SELECT JSON_ARRAYAGG(JSON_OBJECT(
               'artist_id', ca.artist_id,
               'name', COALESCE(a.name, ca.artist_name)))
            FROM concert_artists ca
            LEFT JOIN artists a ON ca.artist_id = a.artist_id
            WHERE ca.concert_id = c.concert_id) AS artist_credits,
    c.period_start,
    c.period_end,
    cs.session_id,
    cs.concert_date,
    cs.start_time,
    cs.end_at,
    COALESCE(cs.venue_name, c.venue_name) AS venue_name,
    c.status AS concert_status,
    cs.status AS session_status
FROM concerts c
LEFT JOIN concert_sessions cs ON c.concert_id = cs.concert_id
WHERE c.concert_id = @concert_id
ORDER BY cs.concert_date, cs.start_time, cs.session_id;
```

### 예매 및 좌석 가격 (Q16)

- 좌석 등급 및 가격
- 예매 유형 및 일시
- 예매처 및 외부 링크
- 진행 상태
내가 원했던 조건: 해당 공연의 예매 일정 및 가격을 확인하고 예매처로 이동할 수 있도록 한다.

별칭: ts = ticket_sales (예매)


```sql
SET @concert_id = 5;
SELECT
    ts.ticket_sale_id,
    ts.session_id,
    ts.sale_type,
    ts.start_at,
    ts.end_at,
    ts.vendor,
    ts.sale_url,
    ts.status,
    ts.prices
FROM ticket_sales ts
WHERE ts.concert_id = @concert_id
ORDER BY ts.start_at IS NULL, ts.start_at, ts.ticket_sale_id;
```

### 회차별 세트리스트 (Q17)

- 회차별 연주 순서
- 곡명 및 연결 곡 정보
내가 원했던 조건: 선택 회차의 연주 순서와 곡명을 표시한다. 미연계 곡의 원문 명칭을 유지한다.

별칭: sl = setlists (세트리스트), st = setlist_tracks (세트리스트 연주곡), s = songs (곡), cs = concert_sessions (공연 회차)


```sql
SET @concert_id = 5, @session_id = 5;
SELECT
    sl.setlist_id,
    sl.artist_id,
    sl.sections,
    st.section_order,
    st.play_order,
    st.original_title,
    COALESCE(s.name, st.original_title) AS song_name,
    st.song_id,
    st.setlist_track_id
FROM concert_sessions cs
JOIN setlists sl ON cs.session_id = sl.session_id
JOIN setlist_tracks st ON sl.setlist_id = st.setlist_id
LEFT JOIN songs s ON st.song_id = s.song_id
WHERE cs.concert_id = @concert_id AND cs.session_id = @session_id
ORDER BY sl.setlist_id, st.section_order, st.play_order, st.setlist_track_id;
```

### 공연 후기 목록 (Q26)

- 후기 제목 및 본문
- 개인 공연 사진
- 작성일 및 공개 여부
- 실제 관람일
- 타인 후기 작성자 정보와 좋아요 및 댓글 수
내가 원했던 조건: 공연별 본인의 후기와 다른 사용자의 공개 후기를 구분해 작성일 최신순으로 표시한다.

별칭: r = reviews (공연 후기 및 음악 감상), m = members (회원), rl = review_likes (좋아요), cm = comments (댓글), cs = concert_sessions (공연 회차), rs = review_sessions (후기별 공연 회차), rp = review_photos (첨부 사진)


```sql
SET @concert_id = 5, @member_id = 1, @tab = 'MINE';
SELECT
    r.review_id,
    r.title,
    r.body_json,
    r.created_at,
    r.is_public,
    m.profile_image_url,
    m.nickname,
    (SELECT COUNT(*) FROM review_likes rl WHERE rl.review_id = r.review_id) AS like_count,
    (SELECT COUNT(*) FROM comments cm WHERE cm.review_id = r.review_id) AS comment_count,
    (SELECT JSON_ARRAYAGG(JSON_OBJECT('session_id', cs.session_id,
                    'concert_date', cs.concert_date, 'start_time', cs.start_time))
            FROM review_sessions rs
            JOIN concert_sessions cs ON rs.session_id = cs.session_id
            WHERE rs.review_id = r.review_id AND cs.concert_id = @concert_id) AS attended_sessions,
    (SELECT JSON_ARRAYAGG(JSON_OBJECT('photo_id', rp.photo_id, 'object_key', rp.object_key))
            FROM review_photos rp WHERE rp.review_id = r.review_id) AS review_photos
FROM reviews r
JOIN members m ON r.member_id = m.id
WHERE r.review_type = 'CONCERT' AND EXISTS (
    SELECT 1 FROM review_sessions rs
    JOIN concert_sessions cs ON rs.session_id = cs.session_id
    WHERE rs.review_id = r.review_id AND cs.concert_id = @concert_id
)
  AND ((@tab = 'MINE' AND r.member_id = @member_id)
    OR (@tab = 'OTHER' AND r.is_public = TRUE
        AND (@member_id IS NULL OR r.member_id <> @member_id)))
ORDER BY r.created_at DESC, r.review_id DESC;
```

## SCR-008 공연 후기 작성·수정

### 공연 기본 정보 및 전체 회차 (Q15)

- 공연 이미지 URL
- 공연명 및 가수명
- 공연 날짜·시간 및 장소
- 공연 상태
내가 원했던 조건: 공연의 기본 정보와 확인된 회차를 표시한다. 회차가 확인되지 않으면 임의 생성하지 않는다.

별칭: c = concerts (공연), ca = concert_artists (공연 출연자), a = artists (아티스트), cs = concert_sessions (공연 회차)

SQL 재사용: SCR-007 공연 기본 정보 및 전체 회차 (Q15)의 동일 SQL을 사용한다. 입력값은 해당 화면의 대상에 맞게 전달한다.

### 회차별 세트리스트 (Q17)

- 회차별 연주 순서
- 곡명 및 연결 곡 정보
내가 원했던 조건: 선택 회차의 연주 순서와 곡명을 표시한다. 미연계 곡의 원문 명칭을 유지한다.

별칭: sl = setlists (세트리스트), st = setlist_tracks (세트리스트 연주곡), s = songs (곡), cs = concert_sessions (공연 회차)

SQL 재사용: SCR-007 회차별 세트리스트 (Q17)의 동일 SQL을 사용한다. 입력값은 해당 화면의 대상에 맞게 전달한다.

### 작성 가능한 관람 회차 (Q19)

- 후기 작성 가능 공연 회차
- 공연 날짜 및 시간
내가 원했던 조건: 실제로 관람한 종료 회차만 후기 작성 대상으로 선택할 수 있다.

별칭: cs = concert_sessions (공연 회차), c = concerts (공연)


```sql
SET @concert_id = 5, @member_id = 1;
SELECT
    cs.session_id,
    cs.concert_date,
    cs.start_time,
    cs.end_at,
    COALESCE(cs.venue_name, c.venue_name) AS venue_name
FROM concert_sessions cs
JOIN concerts c ON cs.concert_id = c.concert_id
WHERE cs.concert_id = @concert_id AND @member_id IS NOT NULL
  AND cs.status = 'COMPLETED'
  AND c.status NOT IN ('CANCELLED','CANCELED','POSTPONED')
  AND (cs.end_at IS NULL OR cs.end_at <= NOW())
ORDER BY cs.concert_date, cs.start_time, cs.session_id;
```

### 수정할 본인 기록 원문 (Q20)

- 기존 제목 및 본문
- 공개 여부
- 연결 대상 정보
내가 원했던 조건: 수정할 본인 기록의 기존 데이터를 불러온다.

별칭: r = reviews (공연 후기 및 음악 감상)


```sql
SET @member_id = 1, @review_id = 701, @review_type = 'CONCERT';
SELECT
    r.review_id,
    r.review_type,
    r.album_id,
    r.release_id,
    r.song_id,
    r.title,
    r.body_json,
    r.is_public,
    r.created_at,
    r.updated_at
FROM reviews r
WHERE r.review_id = @review_id AND r.member_id = @member_id
  AND r.review_type = @review_type
  AND @review_type IN ('CONCERT', 'ALBUM', 'SONG');
```

### 기존 관람 회차 (Q21)

- 기존 관람 회차
- 관람 날짜
내가 원했던 조건: 수정할 공연 후기의 기존 관람 회차를 불러온다.

별칭: rs = review_sessions (후기별 공연 회차), cs = concert_sessions (공연 회차), r = reviews (공연 후기 및 음악 감상)


```sql
SET @member_id = 1, @review_id = 701;
SELECT
    rs.session_id,
    cs.concert_id,
    cs.concert_date,
    cs.start_time
FROM reviews r
JOIN review_sessions rs ON r.review_id = rs.review_id
JOIN concert_sessions cs ON rs.session_id = cs.session_id
WHERE r.review_id = @review_id AND r.member_id = @member_id AND r.review_type = 'CONCERT'
ORDER BY cs.concert_date, cs.start_time, cs.session_id;
```

### 기존 곡별 감상 (Q22)

- 기존 곡별 감상
- 연결된 곡 및 본문 블록 정보
내가 원했던 조건: 수정할 본인 기록의 곡별 감상을 복원한다.

별칭: sr = review_song_reviews (곡별 감상), r = reviews (공연 후기 및 음악 감상)


```sql
SET @member_id = 1, @review_id = 701, @review_type = 'CONCERT';
SELECT
    sr.block_id,
    sr.song_id,
    sr.setlist_track_id,
    sr.track_id,
    sr.content
FROM reviews r
JOIN review_song_reviews sr ON r.review_id = sr.review_id
WHERE r.review_id = @review_id AND r.member_id = @member_id
  AND r.review_type = @review_type
  AND @review_type IN ('CONCERT', 'ALBUM')
ORDER BY sr.block_id;
```

### 기존 첨부 사진 (Q23)

- 기존 첨부 사진
내가 원했던 조건: 수정할 본인 기록의 첨부 사진을 복원한다.

별칭: rp = review_photos (첨부 사진), r = reviews (공연 후기 및 음악 감상)


```sql
SET @member_id = 1, @review_id = 701, @review_type = 'CONCERT';
SELECT
    rp.photo_id,
    rp.object_key
FROM reviews r
JOIN review_photos rp ON r.review_id = rp.review_id
WHERE r.review_id = @review_id AND r.member_id = @member_id
  AND r.review_type = @review_type
  AND @review_type IN ('CONCERT', 'ALBUM', 'SONG')
ORDER BY rp.photo_id;
```

## SCR-009 음악 감상 작성·수정

### 앨범 기본 정보 (Q11)

- 앨범 이미지 URL
- 앨범명 및 유형
- 가수명
- 발매일 및 수록곡 수
내가 원했던 조건: 선택한 앨범의 기본 정보를 조회한다. 대표 발매판의 수록곡 수를 표시한다.

별칭: al = albums (앨범), ar = album_releases (개별 발매판), at = album_tracks (앨범 수록곡)

SQL 재사용: SCR-004 앨범 기본 정보 (Q11)의 동일 SQL을 사용한다. 입력값은 해당 화면의 대상에 맞게 전달한다.

### 수록곡 목록 (Q12)

- 곡 순서 및 트랙 번호
- 곡명
- 재생 시간
내가 원했던 조건: 선택한 발매판의 수록곡을 실제 수록 순서대로 표시한다.

별칭: at = album_tracks (앨범 수록곡), ar = album_releases (개별 발매판)

SQL 재사용: SCR-004 수록곡 목록 (Q12)의 동일 SQL을 사용한다. 입력값은 해당 화면의 대상에 맞게 전달한다.

### 곡 기본 정보 (Q13)

- 곡 이미지 URL
- 곡명
- 가수명
- 최초 발매일
- 재생 시간
내가 원했던 조건: 선택한 곡의 기본 정보를 표시한다.

별칭: s = songs (곡)

SQL 재사용: SCR-005 곡 기본 정보 (Q13)의 동일 SQL을 사용한다. 입력값은 해당 화면의 대상에 맞게 전달한다.

### 수정할 본인 기록 원문 (Q20)

- 기존 제목 및 본문
- 공개 여부
- 연결 대상 정보
내가 원했던 조건: 수정할 본인 기록의 기존 데이터를 불러온다. 앨범 감상은 ALBUM, 독립 곡 감상은 SONG을 사용한다. Q22는 앨범 곡별 감상에만 사용한다.

별칭: r = reviews (공연 후기 및 음악 감상)

SQL 재사용: SCR-008 수정할 본인 기록 원문 (Q20)의 동일 SQL을 사용한다. 입력값은 해당 화면의 대상에 맞게 전달한다.

### 기존 곡별 감상 (Q22)

- 기존 곡별 감상
- 연결된 곡 및 본문 블록 정보
내가 원했던 조건: 수정할 본인 기록의 곡별 감상을 복원한다. 앨범 감상은 ALBUM, 독립 곡 감상은 SONG을 사용한다. Q22는 앨범 곡별 감상에만 사용한다.

별칭: sr = review_song_reviews (곡별 감상), r = reviews (공연 후기 및 음악 감상)

SQL 재사용: SCR-008 기존 곡별 감상 (Q22)의 동일 SQL을 사용한다. 입력값은 해당 화면의 대상에 맞게 전달한다.

### 기존 첨부 사진 (Q23)

- 기존 첨부 사진
내가 원했던 조건: 수정할 본인 기록의 첨부 사진을 복원한다. 앨범 감상은 ALBUM, 독립 곡 감상은 SONG을 사용한다. Q22는 앨범 곡별 감상에만 사용한다.

별칭: rp = review_photos (첨부 사진), r = reviews (공연 후기 및 음악 감상)

SQL 재사용: SCR-008 기존 첨부 사진 (Q23)의 동일 SQL을 사용한다. 입력값은 해당 화면의 대상에 맞게 전달한다.

## SCR-010 기록 상세

### 앨범 기본 정보 (Q11)

- 앨범 이미지 URL
- 앨범명 및 유형
- 가수명
- 발매일 및 수록곡 수
내가 원했던 조건: 선택한 앨범의 기본 정보를 조회한다. 대표 발매판의 수록곡 수를 표시한다.

별칭: al = albums (앨범), ar = album_releases (개별 발매판), at = album_tracks (앨범 수록곡)

SQL 재사용: SCR-004 앨범 기본 정보 (Q11)의 동일 SQL을 사용한다. 입력값은 해당 화면의 대상에 맞게 전달한다.

### 곡 기본 정보 (Q13)

- 곡 이미지 URL
- 곡명
- 가수명
- 최초 발매일
- 재생 시간
내가 원했던 조건: 선택한 곡의 기본 정보를 표시한다.

별칭: s = songs (곡)

SQL 재사용: SCR-005 곡 기본 정보 (Q13)의 동일 SQL을 사용한다. 입력값은 해당 화면의 대상에 맞게 전달한다.

### 공연 기본 정보 및 전체 회차 (Q15)

- 공연 이미지 URL
- 공연명 및 가수명
- 공연 날짜·시간 및 장소
- 공연 상태
내가 원했던 조건: 공연의 기본 정보와 확인된 회차를 표시한다. 회차가 확인되지 않으면 임의 생성하지 않는다.

별칭: c = concerts (공연), ca = concert_artists (공연 출연자), a = artists (아티스트), cs = concert_sessions (공연 회차)

SQL 재사용: SCR-007 공연 기본 정보 및 전체 회차 (Q15)의 동일 SQL을 사용한다. 입력값은 해당 화면의 대상에 맞게 전달한다.

### 기록 기본 정보 및 좋아요 (Q27)

- 제목 및 본문
- 작성자 이름 및 프로필 사진
- 작성일 및 공개 여부
- 좋아요 수 및 본인 등록 여부
내가 원했던 조건: 기록 전체 내용을 조회한다. 본인 작성 여부에 따라 관리 버튼을 표시하고 비공개 기록은 본인만 열람한다.

별칭: r = reviews (공연 후기 및 음악 감상), m = members (회원), rl = review_likes (좋아요)


```sql
SET @member_id = 1, @review_id = 103;
SELECT
    r.review_id,
    r.review_type,
    r.album_id,
    r.release_id,
    r.song_id,
    r.title,
    m.nickname,
    m.profile_image_url,
    r.created_at,
    r.body_json,
    CASE WHEN r.member_id = @member_id THEN r.is_public END AS is_public,
    COALESCE(r.member_id = @member_id, FALSE) AS is_owner,
    (SELECT COUNT(*) FROM review_likes rl
            WHERE rl.review_id = r.review_id) AS like_count,
    EXISTS (SELECT 1 FROM review_likes rl
                   WHERE rl.review_id = r.review_id AND rl.member_id = @member_id) AS is_liked
FROM reviews r
JOIN members m ON r.member_id = m.id
WHERE r.review_id = @review_id
  AND (r.is_public = TRUE OR r.member_id = @member_id);
```

### 공연 후기의 실제 관람 회차 (Q28)

- 실제 관람 회차 및 공연 날짜
내가 원했던 조건: 후기 작성자가 실제 관람한 회차만 표시한다.

별칭: cs = concert_sessions (공연 회차), r = reviews (공연 후기 및 음악 감상), rs = review_sessions (후기별 공연 회차)


```sql
SET @member_id = 1, @review_id = 701;
SELECT
    cs.concert_id,
    cs.session_id,
    cs.concert_date,
    cs.start_time
FROM reviews r
JOIN review_sessions rs ON r.review_id = rs.review_id
JOIN concert_sessions cs ON rs.session_id = cs.session_id
WHERE r.review_id = @review_id AND r.review_type = 'CONCERT'
  AND (r.is_public = TRUE OR r.member_id = @member_id)
ORDER BY cs.concert_date, cs.start_time, cs.session_id;
```

### 곡별 감상 정보 (Q29)

- 곡별 감상 내용
- 실제 트랙·연주 번호 및 곡명
- 공연 일시
내가 원했던 조건: 곡별 감상과 해당 곡의 트랙 또는 연주 번호를 본문 배치에 맞게 표시한다.

별칭: sr = review_song_reviews (곡별 감상), at = album_tracks (앨범 수록곡), st = setlist_tracks (세트리스트 연주곡), s = songs (곡), cs = concert_sessions (공연 회차), r = reviews (공연 후기 및 음악 감상), sl = setlists (세트리스트)


```sql
SET @member_id = 1, @review_id = 701;
SELECT
    sr.block_id,
    sr.song_id,
    sr.track_id,
    sr.setlist_track_id,
    sr.content,
    COALESCE(at.title, st.original_title, s.name) AS song_name,
    at.disc_no,
    at.track_number,
    st.section_order,
    st.play_order,
    cs.session_id,
    cs.concert_date,
    cs.start_time
FROM reviews r
JOIN review_song_reviews sr ON r.review_id = sr.review_id
LEFT JOIN album_tracks at ON sr.track_id = at.track_id
LEFT JOIN setlist_tracks st ON sr.setlist_track_id = st.setlist_track_id
LEFT JOIN setlists sl ON st.setlist_id = sl.setlist_id
LEFT JOIN concert_sessions cs ON sl.session_id = cs.session_id
LEFT JOIN songs s ON sr.song_id = s.song_id
WHERE r.review_id = @review_id AND r.review_type IN ('ALBUM', 'CONCERT')
  AND (r.is_public = TRUE OR r.member_id = @member_id);
```

### 첨부 사진 (Q30)

- 첨부 사진
내가 원했던 조건: 열람 가능한 기록의 첨부 사진만 조회한다.

별칭: rp = review_photos (첨부 사진), r = reviews (공연 후기 및 음악 감상)


```sql
SET @member_id = 1, @review_id = 701;
SELECT
    rp.photo_id,
    rp.object_key
FROM reviews r
JOIN review_photos rp ON r.review_id = rp.review_id
WHERE r.review_id = @review_id
  AND (r.is_public = TRUE OR r.member_id = @member_id);
```

### 댓글 목록 (Q31)

- 댓글 작성자 및 프로필 사진
- 댓글 내용
- 작성일
내가 원했던 조건: 열람 가능한 기록의 댓글을 작성일 오름차순으로 표시한다.

별칭: cm = comments (댓글), m = members (회원), r = reviews (공연 후기 및 음악 감상)


```sql
SET @member_id = 1, @review_id = 103;
SELECT
    cm.comment_id,
    cm.member_id,
    m.nickname,
    m.profile_image_url,
    cm.content,
    cm.created_at,
    COALESCE(cm.member_id = @member_id, FALSE) AS is_comment_owner,
    COALESCE(cm.member_id = @member_id OR r.member_id = @member_id, FALSE) AS can_delete
FROM reviews r
JOIN comments cm ON r.review_id = cm.review_id
JOIN members m ON cm.member_id = m.id
WHERE r.review_id = @review_id
  AND (r.is_public = TRUE OR r.member_id = @member_id)
ORDER BY cm.created_at, cm.comment_id;
```

## SCR-011 마이페이지

### 다가오는 예매 (관심 아티스트 전용) (Q01)

- 가수 이미지 URL
- 가수 이름
- 예매 날짜 및 시간
- 예매 유형
내가 원했던 조건: 메인 화면과 같은 조회 항목을 사용하되 즐겨찾기한 아티스트의 예정 일정만 가까운 순으로 최대 5건 조회한다.

별칭: a = artists (아티스트), ca = concert_artists (공연 출연자), ts = ticket_sales (예매), c = concerts (공연), cs = concert_sessions (공연 회차), f = favorites (즐겨찾기)


```sql
SET @member_id = 1;
SELECT
    a.image_url,
    COALESCE(a.name, ca.artist_name) AS name,
    ts.start_at,
    ts.sale_type,
    ts.concert_id,
    ts.ticket_sale_id
FROM ticket_sales ts
JOIN concerts c ON ts.concert_id = c.concert_id
LEFT JOIN concert_sessions cs ON ts.session_id = cs.session_id AND cs.concert_id = c.concert_id
JOIN concert_artists ca ON ca.concert_artist_id = (
    SELECT MIN(ca.concert_artist_id)
    FROM concert_artists ca
    JOIN favorites f ON f.artist_id = ca.artist_id AND f.member_id = @member_id
    WHERE ca.concert_id = ts.concert_id
)
LEFT JOIN artists a ON a.artist_id = ca.artist_id
WHERE ts.start_at >= NOW()
  AND ts.status NOT IN ('CANCELLED','CANCELED','POSTPONED','COMPLETED')
  AND c.status NOT IN ('CANCELLED','CANCELED','POSTPONED','COMPLETED')
  AND (ts.session_id IS NULL OR cs.status NOT IN ('CANCELLED','CANCELED','POSTPONED','COMPLETED'))
ORDER BY ts.start_at, ts.ticket_sale_id
LIMIT 5;
```

### 다가오는 공연 (관심 아티스트 전용) (Q02)

- 가수 이미지 URL
- 가수 이름
- 공연 날짜
- 공연 장소
내가 원했던 조건: 메인 화면과 같은 조회 항목을 사용하되 즐겨찾기한 아티스트의 예정 일정만 가까운 순으로 최대 5건 조회한다.

별칭: a = artists (아티스트), ca = concert_artists (공연 출연자), cs = concert_sessions (공연 회차), c = concerts (공연), f = favorites (즐겨찾기)


```sql
SET @member_id = 1;
SELECT
    a.image_url,
    COALESCE(a.name, ca.artist_name) AS name,
    cs.concert_date,
    COALESCE(cs.venue_name, c.venue_name) AS venue_name,
    cs.concert_id,
    cs.session_id
FROM concert_sessions cs
JOIN concerts c ON cs.concert_id = c.concert_id
JOIN concert_artists ca ON ca.concert_artist_id = (
    SELECT MIN(ca.concert_artist_id)
    FROM concert_artists ca
    JOIN favorites f ON f.artist_id = ca.artist_id AND f.member_id = @member_id
    WHERE ca.concert_id = cs.concert_id
)
LEFT JOIN artists a ON a.artist_id = ca.artist_id
WHERE (cs.concert_date > CURDATE() OR (cs.concert_date = CURDATE() AND (cs.start_time IS NULL OR cs.start_time >= TIME(NOW()))))
  AND (cs.end_at IS NULL OR cs.end_at > NOW())
  AND cs.status NOT IN ('CANCELLED','CANCELED','POSTPONED','COMPLETED','IN_PROGRESS')
  AND c.status NOT IN ('CANCELLED','CANCELED','POSTPONED','COMPLETED')
ORDER BY cs.concert_date, cs.start_time IS NULL, cs.start_time, cs.session_id
LIMIT 5;
```

### 회원 기본 정보 (Q32)

- 닉네임
- 프로필 사진
- 이메일
내가 원했던 조건: 로그인한 본인의 회원 정보만 조회한다. 비밀번호는 반환하지 않는다.

별칭: m = members (회원)


```sql
SET @member_id = 1;
SELECT
    m.id,
    m.nickname,
    m.profile_image_url,
    m.email
FROM members m
WHERE m.id = @member_id;
```

### 활동 통계 (Q33)

- 관심 아티스트 수
- 개인 기록 수
- 예정 공연 회차 수
- 다녀온 공연 회차 수
내가 원했던 조건: 본인의 관심·기록·예정 및 관람 회차 수를 집계한다. 회차는 중복 없이 집계한다.

별칭: f = favorites (즐겨찾기), m = members (회원), r = reviews (공연 후기 및 음악 감상), cs = concert_sessions (공연 회차), c = concerts (공연), ca = concert_artists (공연 출연자), rs = review_sessions (후기별 공연 회차)


```sql
SET @member_id = 1;
SELECT
    (SELECT COUNT(*) FROM favorites f WHERE f.member_id = m.id) AS favorite_count,
    (SELECT COUNT(*) FROM reviews r WHERE r.member_id = m.id) AS record_count,
    (SELECT COUNT(*)
         FROM concert_sessions cs
         JOIN concerts c ON cs.concert_id = c.concert_id
         WHERE (cs.concert_date > CURDATE() OR
                (cs.concert_date = CURDATE() AND (cs.start_time IS NULL OR cs.start_time >= TIME(NOW()))))
           AND (cs.end_at IS NULL OR cs.end_at > NOW())
           AND cs.status NOT IN ('CANCELLED','CANCELED','POSTPONED','COMPLETED','IN_PROGRESS')
           AND c.status NOT IN ('CANCELLED','CANCELED','POSTPONED','COMPLETED')
           AND EXISTS (SELECT 1 FROM concert_artists ca
                       JOIN favorites f ON ca.artist_id = f.artist_id
                       WHERE ca.concert_id = c.concert_id AND f.member_id = m.id)
        ) AS upcoming_count,
    (SELECT COUNT(DISTINCT rs.session_id)
         FROM reviews r JOIN review_sessions rs ON r.review_id = rs.review_id
         JOIN concert_sessions cs ON rs.session_id = cs.session_id
         WHERE r.member_id = m.id AND r.review_type = 'CONCERT') AS attended_count
FROM members m
WHERE m.id = @member_id;
```

### 나의 앨범 감상 (Q34)

- 앨범 사진 및 앨범명
- 감상 제목 및 가수명
- 작성일 및 공개 여부
내가 원했던 조건: 본인의 앨범 감상만 조회하고 공개 여부 및 작성일 기준으로 관리한다.

별칭: r = reviews (공연 후기 및 음악 감상), al = albums (앨범)


```sql
SET @is_public = NULL, @member_id = 1;
SELECT
    r.review_id,
    r.review_type,
    r.title,
    al.album_id,
    al.image_url,
    al.name AS album_name,
    al.artist_credits,
    r.created_at,
    r.is_public
FROM reviews r
JOIN albums al ON r.album_id = al.album_id
WHERE r.member_id = @member_id AND r.review_type = 'ALBUM'
  AND (@is_public IS NULL OR r.is_public = @is_public)
ORDER BY r.created_at DESC, r.review_id DESC;
```

### 나의 곡 감상 (Q35)

- 곡 사진 및 곡명
- 감상 제목 및 가수명
- 작성일 및 공개 여부
내가 원했던 조건: 본인의 독립 곡 감상만 게시글 단위로 조회한다.

별칭: r = reviews (공연 후기 및 음악 감상), s = songs (곡)


```sql
SET @is_public = NULL, @member_id = 1;
SELECT
    r.review_id,
    r.review_type,
    r.title,
    s.song_id,
    s.image_url,
    s.name AS song_name,
    s.korean_name,
    s.artist_credits,
    r.created_at,
    r.is_public
FROM reviews r
JOIN songs s ON r.song_id = s.song_id
WHERE r.member_id = @member_id AND r.review_type = 'SONG'
  AND (@is_public IS NULL OR r.is_public = @is_public)
ORDER BY r.created_at DESC, r.review_id DESC;
```

### 나의 공연 후기 (Q36)

- 공연 사진 및 공연명
- 후기 제목 및 관련 공연 정보
- 관람일·작성일 및 공개 여부
내가 원했던 조건: 본인의 공연 후기와 실제 관람일을 조회한다. 공개 여부와 관람일·작성일 기준 검색 및 정렬을 지원한다.

별칭: r = reviews (공연 후기 및 음악 감상), c = concerts (공연), ca = concert_artists (공연 출연자), a = artists (아티스트), cs = concert_sessions (공연 회차), rs = review_sessions (후기별 공연 회차)


```sql
SET @is_public = NULL, @member_id = 1;
SELECT
    r.review_id,
    r.review_type,
    r.title,
    c.concert_id,
    c.image_url,
    c.name AS concert_name,
    c.subtitle,
    c.tour_name,
    (SELECT JSON_ARRAYAGG(JSON_OBJECT('artist_id', ca.artist_id,
                                            'name', COALESCE(a.name, ca.artist_name), 'korean_name', a.korean_name))
            FROM concert_artists ca LEFT JOIN artists a ON ca.artist_id = a.artist_id
            WHERE ca.concert_id = c.concert_id) AS artist_credits,
    (SELECT JSON_ARRAYAGG(JSON_OBJECT('session_id', cs.session_id,
                                            'concert_date', cs.concert_date, 'start_time', cs.start_time))
            FROM review_sessions rs JOIN concert_sessions cs ON rs.session_id = cs.session_id
            WHERE rs.review_id = r.review_id) AS attended_sessions,
    r.created_at,
    r.is_public
FROM reviews r
JOIN concert_sessions cs ON cs.session_id = (
    SELECT MIN(rs.session_id) FROM review_sessions rs WHERE rs.review_id = r.review_id
)
JOIN concerts c ON cs.concert_id = c.concert_id
WHERE r.member_id = @member_id AND r.review_type = 'CONCERT'
  AND (@is_public IS NULL OR r.is_public = @is_public)
ORDER BY r.created_at DESC, r.review_id DESC;
```

### 관심 아티스트 목록 (Q37)

- 가수 프로필 이미지
- 가수명
- 알림 수신 여부
- 즐겨찾기 여부
내가 원했던 조건: 본인의 관심 아티스트 목록 및 알림 수신 설정을 표시한다.

별칭: a = artists (아티스트), f = favorites (즐겨찾기)


```sql
SET @member_id = 1;
SELECT
    a.artist_id,
    a.image_url,
    a.name,
    a.korean_name,
    f.notify_enabled,
    TRUE AS is_favorite
FROM favorites f
JOIN artists a ON f.artist_id = a.artist_id
WHERE f.member_id = @member_id
ORDER BY a.name, a.artist_id;
```

### 기록 검색용 곡별 감상 이름 (Q38)

- 기록 검색에 필요한 곡별 감상 및 곡명
내가 원했던 조건: 기록 검색에 앨범·공연 내 곡별 감상의 곡명도 포함할 수 있도록 한다.

별칭: r = reviews (공연 후기 및 음악 감상), s = songs (곡), at = album_tracks (앨범 수록곡), st = setlist_tracks (세트리스트 연주곡), sr = review_song_reviews (곡별 감상)


```sql
SET @is_public = NULL, @member_id = 1;
SELECT DISTINCT
    r.review_id,
    s.name AS song_name,
    s.korean_name,
    at.title AS album_track_name,
    st.original_title AS setlist_song_name,
    s.artist_credits
FROM reviews r
JOIN review_song_reviews sr ON r.review_id = sr.review_id
LEFT JOIN songs s ON sr.song_id = s.song_id
LEFT JOIN album_tracks at ON sr.track_id = at.track_id
LEFT JOIN setlist_tracks st ON sr.setlist_track_id = st.setlist_track_id
WHERE r.member_id = @member_id AND r.review_type IN ('ALBUM','CONCERT')
  AND (@is_public IS NULL OR r.is_public = @is_public);
```

## SCR-013 알림

### 읽지 않은 알림 수 (Q39)

- 읽지 않은 알림 개수
내가 원했던 조건: 로그인 회원의 읽지 않은 알림 수를 표시한다.

별칭: n = notifications (알림)


```sql
SET @member_id = 13001;
SELECT
    COUNT(*) AS unread_count
FROM notifications n
WHERE n.member_id = @member_id
  AND n.is_read = FALSE;
```

### 알림 목록 (Q40)

- 알림 유형 및 내용
- 알림 날짜 및 시간
- 읽음 여부
- 관련 공연명 또는 게시글 제목
내가 원했던 조건: 본인의 알림만 최신순으로 표시하고 관련 공연 또는 게시글로 이동할 수 있게 한다.

별칭: n = notifications (알림), ts = ticket_sales (예매), c = concerts (공연), r = reviews (공연 후기 및 음악 감상)


```sql
SET @member_id = 13001;
SELECT
    n.notification_id,
    n.notification_type,
    n.content,
    n.created_at,
    n.is_read,
    COALESCE(n.concert_id, ts.concert_id) AS concert_id,
    n.review_id,
    c.name AS concert_name,
    r.title AS review_title
FROM notifications n
LEFT JOIN ticket_sales ts ON n.ticket_sale_id = ts.ticket_sale_id
LEFT JOIN concerts c
    ON c.concert_id = COALESCE(n.concert_id, ts.concert_id)
LEFT JOIN reviews r ON n.review_id = r.review_id
    AND (r.is_public = TRUE OR r.member_id = @member_id)
WHERE n.member_id = @member_id
ORDER BY n.created_at DESC, n.notification_id DESC;
```

## SCR-014 회원가입

사용자 입력 화면이므로 화면 표시용 SELECT 없음. 이메일·닉네임 중복 확인 및 이메일 인증은 백엔드 인증 처리 범위에서 별도로 작성한다.

## SCR-015 로그인

이메일과 비밀번호를 입력하는 화면이므로 화면 표시용 SELECT 없음. 로그인 검증을 위한 조회는 백엔드 인증 처리에서 별도로 작성한다.

## SCR-016 회원정보 관리

### 회원 기본 정보 (Q32)

- 닉네임
- 프로필 사진
- 이메일
내가 원했던 조건: 프로필 사진·이메일·닉네임을 조회한다. 이메일은 변경하지 않으며 비밀번호는 화면에 가져오지 않는다.

별칭: m = members (회원)

SQL 재사용: SCR-011 회원 기본 정보 (Q32)의 동일 SQL을 사용한다. 입력값은 해당 화면의 대상에 맞게 전달한다.

## SCR-024 아티스트별 공연 목록

### 아티스트 기본 정보 (Q07)

- 가수 이미지 URL
- 원문 이름, 한국어 이름 및 별칭
- 국가 및 활동 시작 연도
- 즐겨찾기 여부
내가 원했던 조건: 상단 가수 프로필 이미지 및 이름을 아티스트 상세 화면과 동일하게 표시한다.

별칭: a = artists (아티스트), f = favorites (즐겨찾기)

SQL 재사용: SCR-003 아티스트 기본 정보 (Q07)의 동일 SQL을 사용한다. 입력값은 해당 화면의 대상에 맞게 전달한다.

### 아티스트의 예정 공연 (Q08)

- 공연 이미지
- 공연명
- 날짜 및 시간
- 장소
내가 원했던 조건: 해당 아티스트의 예정 공연을 날짜 오름차순으로 조회한다. 더보기 지원(21건은 기존 테스트 예시).

별칭: c = concerts (공연), cs = concert_sessions (공연 회차), ca = concert_artists (공연 출연자)


```sql
SET @artist_id = 'A02401';
SELECT
    c.image_url,
    c.name,
    cs.concert_date,
    cs.start_time,
    COALESCE(cs.venue_name, c.venue_name) AS venue_name,
    c.concert_id,
    cs.session_id
FROM concert_sessions cs
JOIN concerts c ON cs.concert_id = c.concert_id
WHERE EXISTS (SELECT 1 FROM concert_artists ca WHERE ca.concert_id = c.concert_id AND ca.artist_id = @artist_id)
  AND (cs.concert_date > CURDATE() OR (cs.concert_date = CURDATE() AND (cs.start_time IS NULL OR cs.start_time >= TIME(NOW()))))
  AND (cs.end_at IS NULL OR cs.end_at > NOW())
  AND cs.status NOT IN ('CANCELLED','CANCELED','POSTPONED','COMPLETED','IN_PROGRESS')
  AND c.status NOT IN ('CANCELLED','CANCELED','POSTPONED','COMPLETED')
ORDER BY cs.concert_date, cs.start_time IS NULL, cs.start_time, cs.session_id
LIMIT 21;
```

### 아티스트의 지난 공연 (Q09)

- 공연 이미지
- 공연명
- 날짜 및 시간
- 장소
내가 원했던 조건: 해당 아티스트의 지난 공연을 날짜 내림차순으로 조회한다. 더보기 지원(21건은 기존 테스트 예시). 실제 과거 공연은 setlist.fm 연동 대상이다.

별칭: c = concerts (공연), cs = concert_sessions (공연 회차), ca = concert_artists (공연 출연자)


```sql
SET @artist_id = 'A02401';
SELECT
    c.image_url,
    c.name,
    cs.concert_date,
    cs.start_time,
    COALESCE(cs.venue_name, c.venue_name) AS venue_name,
    c.concert_id,
    cs.session_id
FROM concert_sessions cs
JOIN concerts c ON cs.concert_id = c.concert_id
WHERE EXISTS (SELECT 1 FROM concert_artists ca WHERE ca.concert_id = c.concert_id AND ca.artist_id = @artist_id)
  AND (cs.concert_date < CURDATE() OR cs.status = 'COMPLETED' OR cs.end_at <= NOW())
  AND cs.status NOT IN ('CANCELLED','CANCELED','POSTPONED')
  AND c.status NOT IN ('CANCELLED','CANCELED','POSTPONED')
ORDER BY cs.concert_date DESC, cs.start_time DESC, cs.session_id DESC
LIMIT 21;
```

## SCR-025 아티스트별 앨범 목록

### 아티스트 기본 정보 (Q07)

- 가수 이미지 URL
- 원문 이름, 한국어 이름 및 별칭
- 국가 및 활동 시작 연도
- 즐겨찾기 여부
내가 원했던 조건: 상단 가수 프로필 이미지 및 이름을 아티스트 상세 화면과 동일하게 표시한다.

별칭: a = artists (아티스트), f = favorites (즐겨찾기)

SQL 재사용: SCR-003 아티스트 기본 정보 (Q07)의 동일 SQL을 사용한다. 입력값은 해당 화면의 대상에 맞게 전달한다.

### 아티스트별 앨범 목록 (Q41)

- 앨범 이미지
- 앨범명
- 발매 유형 및 연도
내가 원했던 조건: 전체·Album·Single·EP로 구분하고 발매 그룹 중복 없이 최신순으로 표시한다. 더보기 지원.

별칭: al = albums (앨범)


```sql
SET @album_type = 'ALL', @artist_id = 'A02501';
SELECT
    al.image_url,
    al.name,
    al.album_type,
    LEFT(al.first_release_date, 4) AS release_year,
    al.album_id
FROM albums al
WHERE JSON_SEARCH(al.artist_credits, 'one', @artist_id, NULL,
                  '$[*].artist.id') IS NOT NULL
  AND (@album_type = 'ALL' OR al.album_type = @album_type)
ORDER BY al.first_release_date DESC, al.album_id
LIMIT 21;
```

