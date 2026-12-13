-- 원문 SELECT 결과 확인용. 테스트 데이터 준비 후 실행.
USE jpop_archive_query_test;

-- 01. Q01 / SCR-001 / 기대 행 수 5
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

-- 02. Q01 / SCR-011 / 기대 행 수 2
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

-- 03. Q02 / SCR-001 / 기대 행 수 5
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

-- 04. Q02 / SCR-011 / 기대 행 수 2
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

-- 05. Q03 / 기대 행 수 1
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

-- 06. Q04 / 기대 행 수 2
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

-- 07. Q05 / 기대 행 수 1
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

-- 08. Q06 / 기대 행 수 1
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

-- 09. Q07 / SCR-003 / 기대 행 수 1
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

-- 10. Q07 / SCR-024 / 기대 행 수 1
SET @artist_id = 'A02401', @member_id = 2401;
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

-- 11. Q07 / SCR-025 / 기대 행 수 1
SET @artist_id = 'A02501', @member_id = NULL;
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

-- 12. Q08 / SCR-003 / 기대 행 수 2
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

-- 13. Q08 / SCR-024 / 기대 행 수 1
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

-- 14. Q09 / SCR-003 / 기대 행 수 2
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

-- 15. Q09 / SCR-024 / 기대 행 수 1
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

-- 16. Q10 / 기대 행 수 1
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

-- 17. Q11 / SCR-004 / 기대 행 수 1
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

-- 18. Q11 / SCR-009 / 기대 행 수 1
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

-- 19. Q11 / SCR-010 / 기대 행 수 1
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

-- 20. Q12 / SCR-004 / 기대 행 수 2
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

-- 21. Q12 / SCR-009 / 기대 행 수 2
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

-- 22. Q13 / SCR-005 / 기대 행 수 1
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

-- 23. Q13 / SCR-009 / 기대 행 수 1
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

-- 24. Q13 / SCR-010 / 기대 행 수 1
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

-- 25. Q14 / 기대 행 수 1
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

-- 26. Q15 / SCR-007 / 기대 행 수 2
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

-- 27. Q15 / SCR-008 / 기대 행 수 2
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

-- 28. Q15 / SCR-010 / 기대 행 수 2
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

-- 29. Q16 / 기대 행 수 1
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

-- 30. Q17 / SCR-007 / 기대 행 수 2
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

-- 31. Q17 / SCR-008 / 기대 행 수 2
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

-- 32. Q18 / 기대 행 수 1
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

-- 33. Q19 / 기대 행 수 2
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

-- 34. Q20 / SCR-008 / 기대 행 수 1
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

-- 35. Q20 / SCR-009 / 기대 행 수 1
SET @member_id = 1, @review_id = 101, @review_type = 'ALBUM';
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

-- 36. Q21 / 기대 행 수 2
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

-- 37. Q22 / SCR-008 / 기대 행 수 1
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

-- 38. Q22 / SCR-009 / 기대 행 수 1
SET @member_id = 1, @review_id = 101, @review_type = 'ALBUM';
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

-- 39. Q23 / SCR-008 / 기대 행 수 1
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

-- 40. Q23 / SCR-009 / 기대 행 수 1
SET @member_id = 1, @review_id = 101, @review_type = 'ALBUM';
SELECT
    rp.photo_id,
    rp.object_key
FROM reviews r
JOIN review_photos rp ON r.review_id = rp.review_id
WHERE r.review_id = @review_id AND r.member_id = @member_id
  AND r.review_type = @review_type
  AND @review_type IN ('CONCERT', 'ALBUM', 'SONG')
ORDER BY rp.photo_id;

-- 41. Q24 / 기대 행 수 1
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

-- 42. Q25 / 기대 행 수 3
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

-- 43. Q26 / 기대 행 수 1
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

-- 44. Q27 / 기대 행 수 1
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

-- 45. Q28 / 기대 행 수 2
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

-- 46. Q29 / 기대 행 수 1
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

-- 47. Q30 / 기대 행 수 1
SET @member_id = 1, @review_id = 701;
SELECT
    rp.photo_id,
    rp.object_key
FROM reviews r
JOIN review_photos rp ON r.review_id = rp.review_id
WHERE r.review_id = @review_id
  AND (r.is_public = TRUE OR r.member_id = @member_id);

-- 48. Q31 / 기대 행 수 2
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

-- 49. Q32 / SCR-011 / 기대 행 수 1
SET @member_id = 1;
SELECT
    m.id,
    m.nickname,
    m.profile_image_url,
    m.email
FROM members m
WHERE m.id = @member_id;

-- 50. Q32 / SCR-016 / 기대 행 수 1
SET @member_id = 1;
SELECT
    m.id,
    m.nickname,
    m.profile_image_url,
    m.email
FROM members m
WHERE m.id = @member_id;

-- 51. Q33 / 기대 행 수 1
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

-- 52. Q34 / 기대 행 수 1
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

-- 53. Q35 / 기대 행 수 1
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

-- 54. Q36 / 기대 행 수 1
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

-- 55. Q37 / 기대 행 수 1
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

-- 56. Q38 / 기대 행 수 2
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

-- 57. Q39 / 기대 행 수 1
SET @member_id = 13001;
SELECT
    COUNT(*) AS unread_count
FROM notifications n
WHERE n.member_id = @member_id
  AND n.is_read = FALSE;

-- 58. Q40 / 기대 행 수 3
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

-- 59. Q41 / 기대 행 수 2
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

-- 60. Q42 / 기대 행 수 9
SET @artist_id = NULL, @favorites_only = 0, @from_date = CURDATE() - INTERVAL 30 DAY, @keyword = '', @member_id = 1, @to_date = CURDATE() + INTERVAL 30 DAY;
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

-- 61. Q43 / 기대 행 수 7
SET @artist_id = NULL, @favorites_only = 0, @from_date = CURDATE() - INTERVAL 30 DAY, @keyword = '', @member_id = 1, @to_date = CURDATE() + INTERVAL 30 DAY;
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

-- 62. Q44 / SCR-017 / 기대 행 수 1

SELECT
    (SELECT COUNT(*) FROM members) AS member_count,
    (SELECT COUNT(*) FROM reviews) AS review_count,
    (SELECT COUNT(*) FROM concerts) AS concert_count;

-- 63. Q45 / SCR-017 / 기대 행 수 2

SELECT acl.api_name,
       COUNT(*) AS call_count,
       SUM(acl.success = TRUE) AS success_count,
       SUM(acl.success = FALSE) AS fail_count
FROM api_call_logs acl
WHERE DATE(acl.called_at) = CURDATE()
GROUP BY acl.api_name;

-- 64. Q46 / SCR-017 / 기대 행 수 2

SELECT cl.started_at,
       cl.collection_target,
       cl.run_type,
       cl.result,
       cl.inserted_count,
       cl.updated_count,
       cl.error_summary
FROM collection_logs cl
ORDER BY cl.started_at DESC;

-- 65. Q47 / SCR-017 / 기대 행 수 1

SELECT aa.admin_id,
       aa.target_type,
       aa.target_id,
       aa.action_summary,
       aa.created_at
FROM admin_actions aa
ORDER BY aa.created_at DESC;

-- 66. Q48 / SCR-018 / 기대 행 수 5
SET @keyword = '';
SELECT m.id,
       m.email,
       m.nickname,
       m.created_at,
       m.status
FROM members m
WHERE m.email LIKE CONCAT('%', @keyword, '%')
   OR m.nickname LIKE CONCAT('%', @keyword, '%')
ORDER BY m.created_at DESC;

-- 67. Q49 / SCR-019 / 기대 행 수 4

SELECT r.review_id,
       r.review_type,
       r.title,
       m.nickname,
       r.created_at
FROM reviews r
JOIN members m ON r.member_id = m.id
WHERE r.is_public = TRUE
ORDER BY r.created_at DESC;

-- 68. Q50 / SCR-019 / 기대 행 수 2

SELECT cm.comment_id,
       r.review_id,
       r.title,
       m.nickname,
       cm.content,
       cm.created_at
FROM comments cm
JOIN reviews r ON cm.review_id = r.review_id
JOIN members m ON cm.member_id = m.id
WHERE r.is_public = TRUE
ORDER BY cm.created_at DESC;

-- 69. Q51 / SCR-020 / 기대 행 수 8

SELECT c.concert_id,
       c.name,
       GROUP_CONCAT(DISTINCT COALESCE(a.name, ca.artist_name)) AS artist_name,
       COALESCE(GROUP_CONCAT(DISTINCT cs.concert_date),
                CONCAT_WS(' ~ ', c.period_start, c.period_end)) AS concert_date,
       GROUP_CONCAT(DISTINCT COALESCE(cs.venue_name, c.venue_name)) AS venue_name,
       c.status,
       COALESCE(GROUP_CONCAT(DISTINCT ca.link_status), '미연계') AS link_status
FROM concerts c
LEFT JOIN concert_artists ca ON c.concert_id = ca.concert_id
LEFT JOIN artists a ON ca.artist_id = a.artist_id
LEFT JOIN concert_sessions cs ON c.concert_id = cs.concert_id
GROUP BY c.concert_id;

-- 70. Q52 / SCR-020 / 기대 행 수 2

SELECT c.concert_id,
       c.name,
       GROUP_CONCAT(DISTINCT COALESCE(a.name, ca.artist_name)) AS artist_name,
       COALESCE(GROUP_CONCAT(DISTINCT cs.concert_date),
                CONCAT_WS(' ~ ', c.period_start, c.period_end)) AS concert_date,
       GROUP_CONCAT(DISTINCT COALESCE(cs.venue_name, c.venue_name)) AS venue_name,
       c.status,
       COALESCE(GROUP_CONCAT(DISTINCT ca.link_status), '미연계') AS link_status
FROM concerts c
LEFT JOIN concert_artists ca ON c.concert_id = ca.concert_id
LEFT JOIN artists a ON ca.artist_id = a.artist_id
LEFT JOIN concert_sessions cs ON c.concert_id = cs.concert_id
GROUP BY c.concert_id
HAVING COUNT(ca.artist_id) < COUNT(*);

-- 71. Q01 / 비회원 / 기대 행 수 5
SET @member_id = 1;
SET @member_id = NULL;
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

-- 72. Q02 / 비회원 / 기대 행 수 5
SET @member_id = 1;
SET @member_id = NULL;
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

-- 73. Q18 / 타인 공개만 / 기대 행 수 1
SET @album_id = 'AL001', @member_id = 1, @tab = 'MINE';
SET @tab = 'OTHER';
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

-- 74. Q18 / 비회원 공개만 / 기대 행 수 2
SET @album_id = 'AL001', @member_id = 1, @tab = 'MINE';
SET @tab = 'OTHER', @member_id = NULL;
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

-- 75. Q19 / 비회원 / 기대 행 수 0
SET @concert_id = 5, @member_id = 1;
SET @member_id = NULL;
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

-- 76. Q20 / 타인 수정 차단 / 기대 행 수 0
SET @member_id = 1, @review_id = 701, @review_type = 'CONCERT';
SET @member_id = 2;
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

-- 77. Q22 / 타인 수정 차단 / 기대 행 수 0
SET @member_id = 1, @review_id = 701, @review_type = 'CONCERT';
SET @member_id = 2;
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

-- 78. Q23 / 타인 수정 차단 / 기대 행 수 0
SET @member_id = 1, @review_id = 701, @review_type = 'CONCERT';
SET @member_id = 2;
SELECT
    rp.photo_id,
    rp.object_key
FROM reviews r
JOIN review_photos rp ON r.review_id = rp.review_id
WHERE r.review_id = @review_id AND r.member_id = @member_id
  AND r.review_type = @review_type
  AND @review_type IN ('CONCERT', 'ALBUM', 'SONG')
ORDER BY rp.photo_id;

-- 79. Q25 / 타인 공개만 / 기대 행 수 1
SET @member_id = 1, @song_id = 'S001', @tab = 'MINE';
SET @tab = 'OTHER';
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

-- 80. Q26 / 타인 공개만 / 기대 행 수 1
SET @concert_id = 5, @member_id = 1, @tab = 'MINE';
SET @tab = 'OTHER';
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

-- 81. Q27 / 비공개 타인 차단 / 기대 행 수 0
SET @member_id = 1, @review_id = 103;
SET @review_id = 701, @member_id = 2;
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

-- 82. Q28 / 비공개 타인 차단 / 기대 행 수 0
SET @member_id = 1, @review_id = 701;
SET @member_id = 2;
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

-- 83. Q29 / 비공개 타인 차단 / 기대 행 수 0
SET @member_id = 1, @review_id = 701;
SET @member_id = 2;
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

-- 84. Q30 / 비공개 타인 차단 / 기대 행 수 0
SET @member_id = 1, @review_id = 701;
SET @member_id = 2;
SELECT
    rp.photo_id,
    rp.object_key
FROM reviews r
JOIN review_photos rp ON r.review_id = rp.review_id
WHERE r.review_id = @review_id
  AND (r.is_public = TRUE OR r.member_id = @member_id);

-- 85. Q31 / 비회원 댓글 권한 / 기대 행 수 2
SET @member_id = 1, @review_id = 103;
SET @member_id = NULL;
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

-- 86. Q34 / 비공개 필터 / 기대 행 수 0
SET @is_public = NULL, @member_id = 1;
SET @is_public = FALSE;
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

-- 87. Q35 / 공개 필터 / 기대 행 수 0
SET @is_public = NULL, @member_id = 1;
SET @is_public = TRUE;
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

-- 88. Q36 / 비공개 필터 / 기대 행 수 1
SET @is_public = NULL, @member_id = 1;
SET @is_public = FALSE;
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

-- 89. Q39 / 알림 없는 회원 / 기대 행 수 1
SET @member_id = 13001;
SET @member_id = 1;
SELECT
    COUNT(*) AS unread_count
FROM notifications n
WHERE n.member_id = @member_id
  AND n.is_read = FALSE;

-- 90. Q41 / 싱글 필터 / 기대 행 수 1
SET @album_type = 'ALL', @artist_id = 'A02501';
SET @album_type = 'SINGLE';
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

-- 91. Q42 / 즐겨찾기만 / 기대 행 수 5
SET @artist_id = NULL, @favorites_only = 0, @from_date = CURDATE() - INTERVAL 30 DAY, @keyword = '', @member_id = 1, @to_date = CURDATE() + INTERVAL 30 DAY;
SET @favorites_only = 1;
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

-- 92. Q43 / 즐겨찾기만 / 기대 행 수 4
SET @artist_id = NULL, @favorites_only = 0, @from_date = CURDATE() - INTERVAL 30 DAY, @keyword = '', @member_id = 1, @to_date = CURDATE() + INTERVAL 30 DAY;
SET @favorites_only = 1;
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

-- 93. Q42 / 아티스트 검색 / 기대 행 수 2
SET @artist_id = NULL, @favorites_only = 0, @from_date = CURDATE() - INTERVAL 30 DAY, @keyword = '', @member_id = 1, @to_date = CURDATE() + INTERVAL 30 DAY;
SET @keyword = '요아소비';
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

-- 94. Q43 / 아티스트 검색 / 기대 행 수 1
SET @artist_id = NULL, @favorites_only = 0, @from_date = CURDATE() - INTERVAL 30 DAY, @keyword = '', @member_id = 1, @to_date = CURDATE() + INTERVAL 30 DAY;
SET @keyword = '요아소비';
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

-- 95. Q48 / 회원 검색 / 기대 행 수 1
SET @keyword = '';
SET @keyword = 'member2401';
SELECT m.id,
       m.email,
       m.nickname,
       m.created_at,
       m.status
FROM members m
WHERE m.email LIKE CONCAT('%', @keyword, '%')
   OR m.nickname LIKE CONCAT('%', @keyword, '%')
ORDER BY m.created_at DESC;
