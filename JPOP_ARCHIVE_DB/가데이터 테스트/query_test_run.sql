-- J-POP ARCHIVE: Q01~Q52 전체 조회 자동 검증
-- GitHub select_queries.sql SHA 0a21caf27c93a8db6146b0594cd9ff4a3a728e0e
-- 기본 70개 + 추가 조건 25개. seed 실행 및 COMMIT 후 같은 날 실행.
-- 기존 SELECT 로직 유지. 테스트 매개변수만 변경: SCR-009 실제 앨범, 캘린더 상대 기간, 추가 조건.
-- 조회 결과의 행 수 및 대표 ID/값을 검증. 순서, 전체 컬럼, 요건 적합성은 별도 확인.
-- 임시 테이블만 생성하며 실제 서비스 테이블 수정 없음. SQL 오류 발생 시 해당 테스트는 누락되고 최종 FAIL.
USE jpop_archive_query_test;
DROP TEMPORARY TABLE IF EXISTS query_test_results;
CREATE TEMPORARY TABLE query_test_results (
    test_no INT PRIMARY KEY, test_name VARCHAR(100),
    expected_rows INT, actual_rows INT,
    expected_value TEXT, actual_value TEXT,
    result VARCHAR(4)
);
SET SESSION group_concat_max_len = 8192;

-- 01. Q01 / SCR-001
SET @member_id = 1;
INSERT INTO query_test_results
SELECT 1, 'Q01 / SCR-001', 5, a.actual_rows, '10|11|12|14|16', a.actual_value,
       IF(a.actual_rows = 5 AND BINARY a.actual_value = BINARY '10|11|12|14|16', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.ticket_sale_id AS CHAR) ORDER BY CAST(q.ticket_sale_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
LIMIT 5
    ) AS q
) AS a;

-- 02. Q01 / SCR-011
SET @member_id = 1;
INSERT INTO query_test_results
SELECT 2, 'Q01 / SCR-011', 2, a.actual_rows, '10|16', a.actual_value,
       IF(a.actual_rows = 2 AND BINARY a.actual_value = BINARY '10|16', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.ticket_sale_id AS CHAR) ORDER BY CAST(q.ticket_sale_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
LIMIT 5
    ) AS q
) AS a;

-- 03. Q02 / SCR-001
SET @member_id = 1;
INSERT INTO query_test_results
SELECT 3, 'Q02 / SCR-001', 5, a.actual_rows, '10|11|12|14|16', a.actual_value,
       IF(a.actual_rows = 5 AND BINARY a.actual_value = BINARY '10|11|12|14|16', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.session_id AS CHAR) ORDER BY CAST(q.session_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
LIMIT 5
    ) AS q
) AS a;

-- 04. Q02 / SCR-011
SET @member_id = 1;
INSERT INTO query_test_results
SELECT 4, 'Q02 / SCR-011', 2, a.actual_rows, '10|16', a.actual_value,
       IF(a.actual_rows = 2 AND BINARY a.actual_value = BINARY '10|16', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.session_id AS CHAR) ORDER BY CAST(q.session_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
LIMIT 5
    ) AS q
) AS a;

-- 05. Q03
SET @member_id = 1;
INSERT INTO query_test_results
SELECT 5, 'Q03', 1, a.actual_rows, '701', a.actual_value,
       IF(a.actual_rows = 1 AND BINARY a.actual_value = BINARY '701', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.review_id AS CHAR) ORDER BY CAST(q.review_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
LIMIT 3
    ) AS q
) AS a;

-- 06. Q04
SET @keyword = 'Lemon';
INSERT INTO query_test_results
SELECT 6, 'Q04', 2, a.actual_rows, 'S001|S002', a.actual_value,
       IF(a.actual_rows = 2 AND BINARY a.actual_value = BINARY 'S001|S002', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.song_id AS CHAR) ORDER BY CAST(q.song_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
SELECT
    s.image_url,
    s.name,
    s.artist_credits,
    s.song_id
FROM songs s
WHERE @keyword <> '' AND (LOWER(s.name) LIKE CONCAT('%', LOWER(@keyword), '%')
   OR LOWER(s.korean_name) LIKE CONCAT('%', LOWER(@keyword), '%'))
ORDER BY CASE WHEN LOWER(s.name) = LOWER(@keyword) OR LOWER(s.korean_name) = LOWER(@keyword) THEN 0 ELSE 1 END, s.name, s.song_id
    ) AS q
) AS a;

-- 07. Q05
SET @keyword = 'Ado', @member_id = 1;
INSERT INTO query_test_results
SELECT 7, 'Q05', 1, a.actual_rows, 'A001:1', a.actual_value,
       IF(a.actual_rows = 1 AND BINARY a.actual_value = BINARY 'A001:1', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(CONCAT(q.artist_id,':',q.is_favorite) AS CHAR) ORDER BY CAST(CONCAT(q.artist_id,':',q.is_favorite) AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
ORDER BY CASE WHEN LOWER(a.name) = LOWER(@keyword) OR LOWER(a.korean_name) = LOWER(@keyword) THEN 0 ELSE 1 END, a.name, a.artist_id
    ) AS q
) AS a;

-- 08. Q06
SET @keyword = '테스트 앨범 1';
INSERT INTO query_test_results
SELECT 8, 'Q06', 1, a.actual_rows, 'AL001', a.actual_value,
       IF(a.actual_rows = 1 AND BINARY a.actual_value = BINARY 'AL001', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.album_id AS CHAR) ORDER BY CAST(q.album_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
SELECT
    al.image_url,
    al.name,
    al.artist_credits,
    LEFT(al.first_release_date, 4) AS release_year,
    al.album_id
FROM albums al
WHERE @keyword <> '' AND LOWER(al.name) LIKE CONCAT('%', LOWER(@keyword), '%')
ORDER BY CASE WHEN LOWER(al.name) = LOWER(@keyword) THEN 0 ELSE 1 END, al.name, al.album_id
    ) AS q
) AS a;

-- 09. Q07 / SCR-003
SET @artist_id = 'A001', @member_id = 1;
INSERT INTO query_test_results
SELECT 9, 'Q07 / SCR-003', 1, a.actual_rows, 'A001:1', a.actual_value,
       IF(a.actual_rows = 1 AND BINARY a.actual_value = BINARY 'A001:1', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(CONCAT(q.artist_id,':',q.is_favorite) AS CHAR) ORDER BY CAST(CONCAT(q.artist_id,':',q.is_favorite) AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
WHERE a.artist_id = @artist_id
    ) AS q
) AS a;

-- 10. Q07 / SCR-024
SET @artist_id = 'A02401', @member_id = 2401;
INSERT INTO query_test_results
SELECT 10, 'Q07 / SCR-024', 1, a.actual_rows, 'A02401:1', a.actual_value,
       IF(a.actual_rows = 1 AND BINARY a.actual_value = BINARY 'A02401:1', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(CONCAT(q.artist_id,':',q.is_favorite) AS CHAR) ORDER BY CAST(CONCAT(q.artist_id,':',q.is_favorite) AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
WHERE a.artist_id = @artist_id
    ) AS q
) AS a;

-- 11. Q07 / SCR-025
SET @artist_id = 'A02501', @member_id = NULL;
INSERT INTO query_test_results
SELECT 11, 'Q07 / SCR-025', 1, a.actual_rows, 'A02501:0', a.actual_value,
       IF(a.actual_rows = 1 AND BINARY a.actual_value = BINARY 'A02501:0', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(CONCAT(q.artist_id,':',q.is_favorite) AS CHAR) ORDER BY CAST(CONCAT(q.artist_id,':',q.is_favorite) AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
WHERE a.artist_id = @artist_id
    ) AS q
) AS a;

-- 12. Q08 / SCR-003
SET @artist_id = 'A001';
INSERT INTO query_test_results
SELECT 12, 'Q08 / SCR-003', 2, a.actual_rows, '10|16', a.actual_value,
       IF(a.actual_rows = 2 AND BINARY a.actual_value = BINARY '10|16', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.session_id AS CHAR) ORDER BY CAST(q.session_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
LIMIT 3
    ) AS q
) AS a;

-- 13. Q08 / SCR-024
SET @artist_id = 'A02401';
INSERT INTO query_test_results
SELECT 13, 'Q08 / SCR-024', 1, a.actual_rows, '11', a.actual_value,
       IF(a.actual_rows = 1 AND BINARY a.actual_value = BINARY '11', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.session_id AS CHAR) ORDER BY CAST(q.session_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
LIMIT 21
    ) AS q
) AS a;

-- 14. Q09 / SCR-003
SET @artist_id = 'A001';
INSERT INTO query_test_results
SELECT 14, 'Q09 / SCR-003', 2, a.actual_rows, '5|6', a.actual_value,
       IF(a.actual_rows = 2 AND BINARY a.actual_value = BINARY '5|6', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.session_id AS CHAR) ORDER BY CAST(q.session_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
LIMIT 3
    ) AS q
) AS a;

-- 15. Q09 / SCR-024
SET @artist_id = 'A02401';
INSERT INTO query_test_results
SELECT 15, 'Q09 / SCR-024', 1, a.actual_rows, '15', a.actual_value,
       IF(a.actual_rows = 1 AND BINARY a.actual_value = BINARY '15', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.session_id AS CHAR) ORDER BY CAST(q.session_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
LIMIT 21
    ) AS q
) AS a;

-- 16. Q10
SET @artist_id = 'A001';
INSERT INTO query_test_results
SELECT 16, 'Q10', 1, a.actual_rows, 'AL001', a.actual_value,
       IF(a.actual_rows = 1 AND BINARY a.actual_value = BINARY 'AL001', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.album_id AS CHAR) ORDER BY CAST(q.album_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
LIMIT 3
    ) AS q
) AS a;

-- 17. Q11 / SCR-004
SET @album_id = 'AL001', @release_id = 'R001';
INSERT INTO query_test_results
SELECT 17, 'Q11 / SCR-004', 1, a.actual_rows, 'AL001:R001:2', a.actual_value,
       IF(a.actual_rows = 1 AND BINARY a.actual_value = BINARY 'AL001:R001:2', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(CONCAT(q.album_id,':',q.release_id,':',q.track_count) AS CHAR) ORDER BY CAST(CONCAT(q.album_id,':',q.release_id,':',q.track_count) AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
WHERE al.album_id = @album_id
    ) AS q
) AS a;

-- 18. Q11 / SCR-009
SET @album_id = 'AL001', @release_id = 'R001';
INSERT INTO query_test_results
SELECT 18, 'Q11 / SCR-009', 1, a.actual_rows, 'AL001:R001:2', a.actual_value,
       IF(a.actual_rows = 1 AND BINARY a.actual_value = BINARY 'AL001:R001:2', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(CONCAT(q.album_id,':',q.release_id,':',q.track_count) AS CHAR) ORDER BY CAST(CONCAT(q.album_id,':',q.release_id,':',q.track_count) AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
WHERE al.album_id = @album_id
    ) AS q
) AS a;

-- 19. Q11 / SCR-010
SET @album_id = 'AL001', @release_id = 'R001';
INSERT INTO query_test_results
SELECT 19, 'Q11 / SCR-010', 1, a.actual_rows, 'AL001:R001:2', a.actual_value,
       IF(a.actual_rows = 1 AND BINARY a.actual_value = BINARY 'AL001:R001:2', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(CONCAT(q.album_id,':',q.release_id,':',q.track_count) AS CHAR) ORDER BY CAST(CONCAT(q.album_id,':',q.release_id,':',q.track_count) AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
WHERE al.album_id = @album_id
    ) AS q
) AS a;

-- 20. Q12 / SCR-004
SET @album_id = 'AL001', @release_id = 'R001';
INSERT INTO query_test_results
SELECT 20, 'Q12 / SCR-004', 2, a.actual_rows, 'T001:S001|T002:NULL', a.actual_value,
       IF(a.actual_rows = 2 AND BINARY a.actual_value = BINARY 'T001:S001|T002:NULL', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(CONCAT(q.track_id,':',COALESCE(q.song_id,'NULL')) AS CHAR) ORDER BY CAST(CONCAT(q.track_id,':',COALESCE(q.song_id,'NULL')) AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
ORDER BY at.disc_no, at.track_position, at.track_id
    ) AS q
) AS a;

-- 21. Q12 / SCR-009
SET @album_id = 'AL001', @release_id = 'R001';
INSERT INTO query_test_results
SELECT 21, 'Q12 / SCR-009', 2, a.actual_rows, 'T001:S001|T002:NULL', a.actual_value,
       IF(a.actual_rows = 2 AND BINARY a.actual_value = BINARY 'T001:S001|T002:NULL', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(CONCAT(q.track_id,':',COALESCE(q.song_id,'NULL')) AS CHAR) ORDER BY CAST(CONCAT(q.track_id,':',COALESCE(q.song_id,'NULL')) AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
ORDER BY at.disc_no, at.track_position, at.track_id
    ) AS q
) AS a;

-- 22. Q13 / SCR-005
SET @song_id = 'S001';
INSERT INTO query_test_results
SELECT 22, 'Q13 / SCR-005', 1, a.actual_rows, 'S001', a.actual_value,
       IF(a.actual_rows = 1 AND BINARY a.actual_value = BINARY 'S001', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.song_id AS CHAR) ORDER BY CAST(q.song_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
SELECT
    s.image_url,
    s.name,
    s.artist_credits,
    s.first_release_date,
    s.duration_ms,
    s.song_id
FROM songs s
WHERE s.song_id = @song_id
    ) AS q
) AS a;

-- 23. Q13 / SCR-009
SET @song_id = 'S001';
INSERT INTO query_test_results
SELECT 23, 'Q13 / SCR-009', 1, a.actual_rows, 'S001', a.actual_value,
       IF(a.actual_rows = 1 AND BINARY a.actual_value = BINARY 'S001', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.song_id AS CHAR) ORDER BY CAST(q.song_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
SELECT
    s.image_url,
    s.name,
    s.artist_credits,
    s.first_release_date,
    s.duration_ms,
    s.song_id
FROM songs s
WHERE s.song_id = @song_id
    ) AS q
) AS a;

-- 24. Q13 / SCR-010
SET @song_id = 'S001';
INSERT INTO query_test_results
SELECT 24, 'Q13 / SCR-010', 1, a.actual_rows, 'S001', a.actual_value,
       IF(a.actual_rows = 1 AND BINARY a.actual_value = BINARY 'S001', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.song_id AS CHAR) ORDER BY CAST(q.song_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
SELECT
    s.image_url,
    s.name,
    s.artist_credits,
    s.first_release_date,
    s.duration_ms,
    s.song_id
FROM songs s
WHERE s.song_id = @song_id
    ) AS q
) AS a;

-- 25. Q14
SET @song_id = 'S001';
INSERT INTO query_test_results
SELECT 25, 'Q14', 1, a.actual_rows, 'AL001', a.actual_value,
       IF(a.actual_rows = 1 AND BINARY a.actual_value = BINARY 'AL001', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.album_id AS CHAR) ORDER BY CAST(q.album_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
ORDER BY al.first_release_date DESC, al.album_id
    ) AS q
) AS a;

-- 26. Q15 / SCR-007
SET @concert_id = 5;
INSERT INTO query_test_results
SELECT 26, 'Q15 / SCR-007', 2, a.actual_rows, '5|6', a.actual_value,
       IF(a.actual_rows = 2 AND BINARY a.actual_value = BINARY '5|6', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.session_id AS CHAR) ORDER BY CAST(q.session_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
ORDER BY cs.concert_date, cs.start_time, cs.session_id
    ) AS q
) AS a;

-- 27. Q15 / SCR-008
SET @concert_id = 5;
INSERT INTO query_test_results
SELECT 27, 'Q15 / SCR-008', 2, a.actual_rows, '5|6', a.actual_value,
       IF(a.actual_rows = 2 AND BINARY a.actual_value = BINARY '5|6', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.session_id AS CHAR) ORDER BY CAST(q.session_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
ORDER BY cs.concert_date, cs.start_time, cs.session_id
    ) AS q
) AS a;

-- 28. Q15 / SCR-010
SET @concert_id = 5;
INSERT INTO query_test_results
SELECT 28, 'Q15 / SCR-010', 2, a.actual_rows, '5|6', a.actual_value,
       IF(a.actual_rows = 2 AND BINARY a.actual_value = BINARY '5|6', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.session_id AS CHAR) ORDER BY CAST(q.session_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
ORDER BY cs.concert_date, cs.start_time, cs.session_id
    ) AS q
) AS a;

-- 29. Q16
SET @concert_id = 5;
INSERT INTO query_test_results
SELECT 29, 'Q16', 1, a.actual_rows, '5', a.actual_value,
       IF(a.actual_rows = 1 AND BINARY a.actual_value = BINARY '5', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.ticket_sale_id AS CHAR) ORDER BY CAST(q.ticket_sale_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
ORDER BY ts.start_at IS NULL, ts.start_at, ts.ticket_sale_id
    ) AS q
) AS a;

-- 30. Q17 / SCR-007
SET @concert_id = 5, @session_id = 5;
INSERT INTO query_test_results
SELECT 30, 'Q17 / SCR-007', 2, a.actual_rows, '51:S001|52:NULL', a.actual_value,
       IF(a.actual_rows = 2 AND BINARY a.actual_value = BINARY '51:S001|52:NULL', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(CONCAT(q.setlist_track_id,':',COALESCE(q.song_id,'NULL')) AS CHAR) ORDER BY CAST(CONCAT(q.setlist_track_id,':',COALESCE(q.song_id,'NULL')) AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
ORDER BY sl.setlist_id, st.section_order, st.play_order, st.setlist_track_id
    ) AS q
) AS a;

-- 31. Q17 / SCR-008
SET @concert_id = 5, @session_id = 5;
INSERT INTO query_test_results
SELECT 31, 'Q17 / SCR-008', 2, a.actual_rows, '51:S001|52:NULL', a.actual_value,
       IF(a.actual_rows = 2 AND BINARY a.actual_value = BINARY '51:S001|52:NULL', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(CONCAT(q.setlist_track_id,':',COALESCE(q.song_id,'NULL')) AS CHAR) ORDER BY CAST(CONCAT(q.setlist_track_id,':',COALESCE(q.song_id,'NULL')) AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
ORDER BY sl.setlist_id, st.section_order, st.play_order, st.setlist_track_id
    ) AS q
) AS a;

-- 32. Q18
SET @album_id = 'AL001', @member_id = 1, @tab = 'MINE';
INSERT INTO query_test_results
SELECT 32, 'Q18', 1, a.actual_rows, '101', a.actual_value,
       IF(a.actual_rows = 1 AND BINARY a.actual_value = BINARY '101', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.review_id AS CHAR) ORDER BY CAST(q.review_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
ORDER BY r.created_at DESC, r.review_id DESC
    ) AS q
) AS a;

-- 33. Q19
SET @concert_id = 5, @member_id = 1;
INSERT INTO query_test_results
SELECT 33, 'Q19', 2, a.actual_rows, '5|6', a.actual_value,
       IF(a.actual_rows = 2 AND BINARY a.actual_value = BINARY '5|6', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.session_id AS CHAR) ORDER BY CAST(q.session_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
ORDER BY cs.concert_date, cs.start_time, cs.session_id
    ) AS q
) AS a;

-- 34. Q20 / SCR-008
SET @member_id = 1, @review_id = 701, @review_type = 'CONCERT';
INSERT INTO query_test_results
SELECT 34, 'Q20 / SCR-008', 1, a.actual_rows, '701', a.actual_value,
       IF(a.actual_rows = 1 AND BINARY a.actual_value = BINARY '701', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.review_id AS CHAR) ORDER BY CAST(q.review_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
  AND @review_type IN ('CONCERT', 'ALBUM', 'SONG')
    ) AS q
) AS a;

-- 35. Q20 / SCR-009
SET @member_id = 1, @review_id = 101, @review_type = 'ALBUM';
INSERT INTO query_test_results
SELECT 35, 'Q20 / SCR-009', 1, a.actual_rows, '101', a.actual_value,
       IF(a.actual_rows = 1 AND BINARY a.actual_value = BINARY '101', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.review_id AS CHAR) ORDER BY CAST(q.review_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
  AND @review_type IN ('CONCERT', 'ALBUM', 'SONG')
    ) AS q
) AS a;

-- 36. Q21
SET @member_id = 1, @review_id = 701;
INSERT INTO query_test_results
SELECT 36, 'Q21', 2, a.actual_rows, '5|6', a.actual_value,
       IF(a.actual_rows = 2 AND BINARY a.actual_value = BINARY '5|6', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.session_id AS CHAR) ORDER BY CAST(q.session_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
SELECT
    rs.session_id,
    cs.concert_id,
    cs.concert_date,
    cs.start_time
FROM reviews r
JOIN review_sessions rs ON r.review_id = rs.review_id
JOIN concert_sessions cs ON rs.session_id = cs.session_id
WHERE r.review_id = @review_id AND r.member_id = @member_id AND r.review_type = 'CONCERT'
ORDER BY cs.concert_date, cs.start_time, cs.session_id
    ) AS q
) AS a;

-- 37. Q22 / SCR-008
SET @member_id = 1, @review_id = 701, @review_type = 'CONCERT';
INSERT INTO query_test_results
SELECT 37, 'Q22 / SCR-008', 1, a.actual_rows, 'block-live', a.actual_value,
       IF(a.actual_rows = 1 AND BINARY a.actual_value = BINARY 'block-live', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.block_id AS CHAR) ORDER BY CAST(q.block_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
ORDER BY sr.block_id
    ) AS q
) AS a;

-- 38. Q22 / SCR-009
SET @member_id = 1, @review_id = 101, @review_type = 'ALBUM';
INSERT INTO query_test_results
SELECT 38, 'Q22 / SCR-009', 1, a.actual_rows, 'block-album', a.actual_value,
       IF(a.actual_rows = 1 AND BINARY a.actual_value = BINARY 'block-album', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.block_id AS CHAR) ORDER BY CAST(q.block_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
ORDER BY sr.block_id
    ) AS q
) AS a;

-- 39. Q23 / SCR-008
SET @member_id = 1, @review_id = 701, @review_type = 'CONCERT';
INSERT INTO query_test_results
SELECT 39, 'Q23 / SCR-008', 1, a.actual_rows, 'test/review701/photo.png', a.actual_value,
       IF(a.actual_rows = 1 AND BINARY a.actual_value = BINARY 'test/review701/photo.png', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.object_key AS CHAR) ORDER BY CAST(q.object_key AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
SELECT
    rp.photo_id,
    rp.object_key
FROM reviews r
JOIN review_photos rp ON r.review_id = rp.review_id
WHERE r.review_id = @review_id AND r.member_id = @member_id
  AND r.review_type = @review_type
  AND @review_type IN ('CONCERT', 'ALBUM', 'SONG')
ORDER BY rp.photo_id
    ) AS q
) AS a;

-- 40. Q23 / SCR-009
SET @member_id = 1, @review_id = 101, @review_type = 'ALBUM';
INSERT INTO query_test_results
SELECT 40, 'Q23 / SCR-009', 1, a.actual_rows, 'test/review101/photo.png', a.actual_value,
       IF(a.actual_rows = 1 AND BINARY a.actual_value = BINARY 'test/review101/photo.png', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.object_key AS CHAR) ORDER BY CAST(q.object_key AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
SELECT
    rp.photo_id,
    rp.object_key
FROM reviews r
JOIN review_photos rp ON r.review_id = rp.review_id
WHERE r.review_id = @review_id AND r.member_id = @member_id
  AND r.review_type = @review_type
  AND @review_type IN ('CONCERT', 'ALBUM', 'SONG')
ORDER BY rp.photo_id
    ) AS q
) AS a;

-- 41. Q24
SET @keyword = '요아소비', @target_type = 'ARTIST';
INSERT INTO query_test_results
SELECT 41, 'Q24', 1, a.actual_rows, 'YOASOBI', a.actual_value,
       IF(a.actual_rows = 1 AND BINARY a.actual_value = BINARY 'YOASOBI', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.original_name AS CHAR) ORDER BY CAST(q.original_name AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
ORDER BY san.search_id
    ) AS q
) AS a;

-- 42. Q25
SET @member_id = 1, @song_id = 'S001', @tab = 'MINE';
INSERT INTO query_test_results
SELECT 42, 'Q25', 3, a.actual_rows, '101|102|701', a.actual_value,
       IF(a.actual_rows = 3 AND BINARY a.actual_value = BINARY '101|102|701', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.review_id AS CHAR) ORDER BY CAST(q.review_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
ORDER BY r.created_at DESC, r.review_id DESC, sr.block_id
    ) AS q
) AS a;

-- 43. Q26
SET @concert_id = 5, @member_id = 1, @tab = 'MINE';
INSERT INTO query_test_results
SELECT 43, 'Q26', 1, a.actual_rows, '701', a.actual_value,
       IF(a.actual_rows = 1 AND BINARY a.actual_value = BINARY '701', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.review_id AS CHAR) ORDER BY CAST(q.review_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
ORDER BY r.created_at DESC, r.review_id DESC
    ) AS q
) AS a;

-- 44. Q27
SET @member_id = 1, @review_id = 103;
INSERT INTO query_test_results
SELECT 44, 'Q27', 1, a.actual_rows, '103:0:1:1', a.actual_value,
       IF(a.actual_rows = 1 AND BINARY a.actual_value = BINARY '103:0:1:1', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(CONCAT(q.review_id,':',q.is_owner,':',q.is_liked,':',q.like_count) AS CHAR) ORDER BY CAST(CONCAT(q.review_id,':',q.is_owner,':',q.is_liked,':',q.like_count) AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
  AND (r.is_public = TRUE OR r.member_id = @member_id)
    ) AS q
) AS a;

-- 45. Q28
SET @member_id = 1, @review_id = 701;
INSERT INTO query_test_results
SELECT 45, 'Q28', 2, a.actual_rows, '5|6', a.actual_value,
       IF(a.actual_rows = 2 AND BINARY a.actual_value = BINARY '5|6', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.session_id AS CHAR) ORDER BY CAST(q.session_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
ORDER BY cs.concert_date, cs.start_time, cs.session_id
    ) AS q
) AS a;

-- 46. Q29
SET @member_id = 1, @review_id = 701;
INSERT INTO query_test_results
SELECT 46, 'Q29', 1, a.actual_rows, 'block-live', a.actual_value,
       IF(a.actual_rows = 1 AND BINARY a.actual_value = BINARY 'block-live', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.block_id AS CHAR) ORDER BY CAST(q.block_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
  AND (r.is_public = TRUE OR r.member_id = @member_id)
    ) AS q
) AS a;

-- 47. Q30
SET @member_id = 1, @review_id = 701;
INSERT INTO query_test_results
SELECT 47, 'Q30', 1, a.actual_rows, 'test/review701/photo.png', a.actual_value,
       IF(a.actual_rows = 1 AND BINARY a.actual_value = BINARY 'test/review701/photo.png', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.object_key AS CHAR) ORDER BY CAST(q.object_key AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
SELECT
    rp.photo_id,
    rp.object_key
FROM reviews r
JOIN review_photos rp ON r.review_id = rp.review_id
WHERE r.review_id = @review_id
  AND (r.is_public = TRUE OR r.member_id = @member_id)
    ) AS q
) AS a;

-- 48. Q31
SET @member_id = 1, @review_id = 103;
INSERT INTO query_test_results
SELECT 48, 'Q31', 2, a.actual_rows, '1:1:1|2:0:0', a.actual_value,
       IF(a.actual_rows = 2 AND BINARY a.actual_value = BINARY '1:1:1|2:0:0', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(CONCAT(q.member_id,':',q.is_comment_owner,':',q.can_delete) AS CHAR) ORDER BY CAST(CONCAT(q.member_id,':',q.is_comment_owner,':',q.can_delete) AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
ORDER BY cm.created_at, cm.comment_id
    ) AS q
) AS a;

-- 49. Q32 / SCR-011
SET @member_id = 1;
INSERT INTO query_test_results
SELECT 49, 'Q32 / SCR-011', 1, a.actual_rows, '1', a.actual_value,
       IF(a.actual_rows = 1 AND BINARY a.actual_value = BINARY '1', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.id AS CHAR) ORDER BY CAST(q.id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
SELECT
    m.id,
    m.nickname,
    m.profile_image_url,
    m.email
FROM members m
WHERE m.id = @member_id
    ) AS q
) AS a;

-- 50. Q32 / SCR-016
SET @member_id = 1;
INSERT INTO query_test_results
SELECT 50, 'Q32 / SCR-016', 1, a.actual_rows, '1', a.actual_value,
       IF(a.actual_rows = 1 AND BINARY a.actual_value = BINARY '1', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.id AS CHAR) ORDER BY CAST(q.id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
SELECT
    m.id,
    m.nickname,
    m.profile_image_url,
    m.email
FROM members m
WHERE m.id = @member_id
    ) AS q
) AS a;

-- 51. Q33
SET @member_id = 1;
INSERT INTO query_test_results
SELECT 51, 'Q33', 1, a.actual_rows, '1:3:2:2', a.actual_value,
       IF(a.actual_rows = 1 AND BINARY a.actual_value = BINARY '1:3:2:2', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(CONCAT(q.favorite_count,':',q.record_count,':',q.upcoming_count,':',q.attended_count) AS CHAR) ORDER BY CAST(CONCAT(q.favorite_count,':',q.record_count,':',q.upcoming_count,':',q.attended_count) AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
WHERE m.id = @member_id
    ) AS q
) AS a;

-- 52. Q34
SET @is_public = NULL, @member_id = 1;
INSERT INTO query_test_results
SELECT 52, 'Q34', 1, a.actual_rows, '101', a.actual_value,
       IF(a.actual_rows = 1 AND BINARY a.actual_value = BINARY '101', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.review_id AS CHAR) ORDER BY CAST(q.review_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
ORDER BY r.created_at DESC, r.review_id DESC
    ) AS q
) AS a;

-- 53. Q35
SET @is_public = NULL, @member_id = 1;
INSERT INTO query_test_results
SELECT 53, 'Q35', 1, a.actual_rows, '102', a.actual_value,
       IF(a.actual_rows = 1 AND BINARY a.actual_value = BINARY '102', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.review_id AS CHAR) ORDER BY CAST(q.review_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
ORDER BY r.created_at DESC, r.review_id DESC
    ) AS q
) AS a;

-- 54. Q36
SET @is_public = NULL, @member_id = 1;
INSERT INTO query_test_results
SELECT 54, 'Q36', 1, a.actual_rows, '701', a.actual_value,
       IF(a.actual_rows = 1 AND BINARY a.actual_value = BINARY '701', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.review_id AS CHAR) ORDER BY CAST(q.review_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
ORDER BY r.created_at DESC, r.review_id DESC
    ) AS q
) AS a;

-- 55. Q37
SET @member_id = 1;
INSERT INTO query_test_results
SELECT 55, 'Q37', 1, a.actual_rows, 'A001:1', a.actual_value,
       IF(a.actual_rows = 1 AND BINARY a.actual_value = BINARY 'A001:1', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(CONCAT(q.artist_id,':',q.notify_enabled) AS CHAR) ORDER BY CAST(CONCAT(q.artist_id,':',q.notify_enabled) AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
ORDER BY a.name, a.artist_id
    ) AS q
) AS a;

-- 56. Q38
SET @is_public = NULL, @member_id = 1;
INSERT INTO query_test_results
SELECT 56, 'Q38', 2, a.actual_rows, '101|701', a.actual_value,
       IF(a.actual_rows = 2 AND BINARY a.actual_value = BINARY '101|701', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.review_id AS CHAR) ORDER BY CAST(q.review_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
  AND (@is_public IS NULL OR r.is_public = @is_public)
    ) AS q
) AS a;

-- 57. Q39
SET @member_id = 13001;
INSERT INTO query_test_results
SELECT 57, 'Q39', 1, a.actual_rows, '2', a.actual_value,
       IF(a.actual_rows = 1 AND BINARY a.actual_value = BINARY '2', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.unread_count AS CHAR) ORDER BY CAST(q.unread_count AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
SELECT
    COUNT(*) AS unread_count
FROM notifications n
WHERE n.member_id = @member_id
  AND n.is_read = FALSE
    ) AS q
) AS a;

-- 58. Q40
SET @member_id = 13001;
INSERT INTO query_test_results
SELECT 58, 'Q40', 3, a.actual_rows, 'COMMENT:1|CONCERT:0|TICKET:0', a.actual_value,
       IF(a.actual_rows = 3 AND BINARY a.actual_value = BINARY 'COMMENT:1|CONCERT:0|TICKET:0', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(CONCAT(q.notification_type,':',q.is_read) AS CHAR) ORDER BY CAST(CONCAT(q.notification_type,':',q.is_read) AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
ORDER BY n.created_at DESC, n.notification_id DESC
    ) AS q
) AS a;

-- 59. Q41
SET @album_type = 'ALL', @artist_id = 'A02501';
INSERT INTO query_test_results
SELECT 59, 'Q41', 2, a.actual_rows, 'AL002|AL003', a.actual_value,
       IF(a.actual_rows = 2 AND BINARY a.actual_value = BINARY 'AL002|AL003', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.album_id AS CHAR) ORDER BY CAST(q.album_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
LIMIT 21
    ) AS q
) AS a;

-- 60. Q42
SET @artist_id = NULL, @favorites_only = 0, @from_date = CURDATE() - INTERVAL 30 DAY, @keyword = '', @member_id = 1, @to_date = CURDATE() + INTERVAL 30 DAY;
INSERT INTO query_test_results
SELECT 60, 'Q42', 9, a.actual_rows, '10:0|11:0|12:0|13:0|14:0|15:0|16:0|5:1|6:1', a.actual_value,
       IF(a.actual_rows = 9 AND BINARY a.actual_value = BINARY '10:0|11:0|12:0|13:0|14:0|15:0|16:0|5:1|6:1', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(CONCAT(q.session_id,':',q.is_attended) AS CHAR) ORDER BY CAST(CONCAT(q.session_id,':',q.is_attended) AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
ORDER BY cs.concert_date, cs.start_time IS NULL, cs.start_time, cs.session_id
    ) AS q
) AS a;

-- 61. Q43
SET @artist_id = NULL, @favorites_only = 0, @from_date = CURDATE() - INTERVAL 30 DAY, @keyword = '', @member_id = 1, @to_date = CURDATE() + INTERVAL 30 DAY;
INSERT INTO query_test_results
SELECT 61, 'Q43', 7, a.actual_rows, '10|11|12|13|14|16|5', a.actual_value,
       IF(a.actual_rows = 7 AND BINARY a.actual_value = BINARY '10|11|12|13|14|16|5', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.ticket_sale_id AS CHAR) ORDER BY CAST(q.ticket_sale_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
ORDER BY ts.start_at, ts.ticket_sale_id
    ) AS q
) AS a;

-- 62. Q44 / SCR-017

INSERT INTO query_test_results
SELECT 62, 'Q44 / SCR-017', 1, a.actual_rows, '5:8:8', a.actual_value,
       IF(a.actual_rows = 1 AND BINARY a.actual_value = BINARY '5:8:8', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(CONCAT(q.member_count,':',q.review_count,':',q.concert_count) AS CHAR) ORDER BY CAST(CONCAT(q.member_count,':',q.review_count,':',q.concert_count) AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
SELECT
    (SELECT COUNT(*) FROM members) AS member_count,
    (SELECT COUNT(*) FROM reviews) AS review_count,
    (SELECT COUNT(*) FROM concerts) AS concert_count
    ) AS q
) AS a;

-- 63. Q45 / SCR-017

INSERT INTO query_test_results
SELECT 63, 'Q45 / SCR-017', 2, a.actual_rows, 'MusicBrainz:2:1:1|setlist.fm:1:1:0', a.actual_value,
       IF(a.actual_rows = 2 AND BINARY a.actual_value = BINARY 'MusicBrainz:2:1:1|setlist.fm:1:1:0', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(CONCAT(q.api_name,':',q.call_count,':',q.success_count,':',q.fail_count) AS CHAR) ORDER BY CAST(CONCAT(q.api_name,':',q.call_count,':',q.success_count,':',q.fail_count) AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
SELECT acl.api_name,
       COUNT(*) AS call_count,
       SUM(acl.success = TRUE) AS success_count,
       SUM(acl.success = FALSE) AS fail_count
FROM api_call_logs acl
WHERE DATE(acl.called_at) = CURDATE()
GROUP BY acl.api_name
    ) AS q
) AS a;

-- 64. Q46 / SCR-017

INSERT INTO query_test_results
SELECT 64, 'Q46 / SCR-017', 2, a.actual_rows, 'FAIL|SUCCESS', a.actual_value,
       IF(a.actual_rows = 2 AND BINARY a.actual_value = BINARY 'FAIL|SUCCESS', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.result AS CHAR) ORDER BY CAST(q.result AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
SELECT cl.started_at,
       cl.collection_target,
       cl.run_type,
       cl.result,
       cl.inserted_count,
       cl.updated_count,
       cl.error_summary
FROM collection_logs cl
ORDER BY cl.started_at DESC
    ) AS q
) AS a;

-- 65. Q47 / SCR-017

INSERT INTO query_test_results
SELECT 65, 'Q47 / SCR-017', 1, a.actual_rows, '9001:5', a.actual_value,
       IF(a.actual_rows = 1 AND BINARY a.actual_value = BINARY '9001:5', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(CONCAT(q.admin_id,':',q.target_id) AS CHAR) ORDER BY CAST(CONCAT(q.admin_id,':',q.target_id) AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
SELECT aa.admin_id,
       aa.target_type,
       aa.target_id,
       aa.action_summary,
       aa.created_at
FROM admin_actions aa
ORDER BY aa.created_at DESC
    ) AS q
) AS a;

-- 66. Q48 / SCR-018
SET @keyword = '';
INSERT INTO query_test_results
SELECT 66, 'Q48 / SCR-018', 5, a.actual_rows, '1|13001|2|2401|9001', a.actual_value,
       IF(a.actual_rows = 5 AND BINARY a.actual_value = BINARY '1|13001|2|2401|9001', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.id AS CHAR) ORDER BY CAST(q.id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
SELECT m.id,
       m.email,
       m.nickname,
       m.created_at,
       m.status
FROM members m
WHERE m.email LIKE CONCAT('%', @keyword, '%')
   OR m.nickname LIKE CONCAT('%', @keyword, '%')
ORDER BY m.created_at DESC
    ) AS q
) AS a;

-- 67. Q49 / SCR-019

INSERT INTO query_test_results
SELECT 67, 'Q49 / SCR-019', 4, a.actual_rows, '101|103|201|203', a.actual_value,
       IF(a.actual_rows = 4 AND BINARY a.actual_value = BINARY '101|103|201|203', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.review_id AS CHAR) ORDER BY CAST(q.review_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
SELECT r.review_id,
       r.review_type,
       r.title,
       m.nickname,
       r.created_at
FROM reviews r
JOIN members m ON r.member_id = m.id
WHERE r.is_public = TRUE
ORDER BY r.created_at DESC
    ) AS q
) AS a;

-- 68. Q50 / SCR-019

INSERT INTO query_test_results
SELECT 68, 'Q50 / SCR-019', 2, a.actual_rows, '103:테스트회원1|103:테스트회원2', a.actual_value,
       IF(a.actual_rows = 2 AND BINARY a.actual_value = BINARY '103:테스트회원1|103:테스트회원2', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(CONCAT(q.review_id,':',q.nickname) AS CHAR) ORDER BY CAST(CONCAT(q.review_id,':',q.nickname) AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
ORDER BY cm.created_at DESC
    ) AS q
) AS a;

-- 69. Q51 / SCR-020

INSERT INTO query_test_results
SELECT 69, 'Q51 / SCR-020', 8, a.actual_rows, '10|11|12|13|14|15|16|5', a.actual_value,
       IF(a.actual_rows = 8 AND BINARY a.actual_value = BINARY '10|11|12|13|14|15|16|5', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.concert_id AS CHAR) ORDER BY CAST(q.concert_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
    ) AS q
) AS a;

-- 70. Q52 / SCR-020

INSERT INTO query_test_results
SELECT 70, 'Q52 / SCR-020', 2, a.actual_rows, '14|16', a.actual_value,
       IF(a.actual_rows = 2 AND BINARY a.actual_value = BINARY '14|16', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.concert_id AS CHAR) ORDER BY CAST(q.concert_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
HAVING COUNT(ca.artist_id) < COUNT(*)
    ) AS q
) AS a;

-- 71. Q01 / 비회원
SET @member_id = 1;
SET @member_id = NULL;
INSERT INTO query_test_results
SELECT 71, 'Q01 / 비회원', 5, a.actual_rows, '10|11|12|14|16', a.actual_value,
       IF(a.actual_rows = 5 AND BINARY a.actual_value = BINARY '10|11|12|14|16', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.ticket_sale_id AS CHAR) ORDER BY CAST(q.ticket_sale_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
LIMIT 5
    ) AS q
) AS a;

-- 72. Q02 / 비회원
SET @member_id = 1;
SET @member_id = NULL;
INSERT INTO query_test_results
SELECT 72, 'Q02 / 비회원', 5, a.actual_rows, '10|11|12|14|16', a.actual_value,
       IF(a.actual_rows = 5 AND BINARY a.actual_value = BINARY '10|11|12|14|16', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.session_id AS CHAR) ORDER BY CAST(q.session_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
LIMIT 5
    ) AS q
) AS a;

-- 73. Q18 / 타인 공개만
SET @album_id = 'AL001', @member_id = 1, @tab = 'MINE';
SET @tab = 'OTHER';
INSERT INTO query_test_results
SELECT 73, 'Q18 / 타인 공개만', 1, a.actual_rows, '201', a.actual_value,
       IF(a.actual_rows = 1 AND BINARY a.actual_value = BINARY '201', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.review_id AS CHAR) ORDER BY CAST(q.review_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
ORDER BY r.created_at DESC, r.review_id DESC
    ) AS q
) AS a;

-- 74. Q18 / 비회원 공개만
SET @album_id = 'AL001', @member_id = 1, @tab = 'MINE';
SET @tab = 'OTHER', @member_id = NULL;
INSERT INTO query_test_results
SELECT 74, 'Q18 / 비회원 공개만', 2, a.actual_rows, '101|201', a.actual_value,
       IF(a.actual_rows = 2 AND BINARY a.actual_value = BINARY '101|201', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.review_id AS CHAR) ORDER BY CAST(q.review_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
ORDER BY r.created_at DESC, r.review_id DESC
    ) AS q
) AS a;

-- 75. Q19 / 비회원
SET @concert_id = 5, @member_id = 1;
SET @member_id = NULL;
INSERT INTO query_test_results
SELECT 75, 'Q19 / 비회원', 0, a.actual_rows, '', a.actual_value,
       IF(a.actual_rows = 0 AND BINARY a.actual_value = BINARY '', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.session_id AS CHAR) ORDER BY CAST(q.session_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
ORDER BY cs.concert_date, cs.start_time, cs.session_id
    ) AS q
) AS a;

-- 76. Q20 / 타인 수정 차단
SET @member_id = 1, @review_id = 701, @review_type = 'CONCERT';
SET @member_id = 2;
INSERT INTO query_test_results
SELECT 76, 'Q20 / 타인 수정 차단', 0, a.actual_rows, '', a.actual_value,
       IF(a.actual_rows = 0 AND BINARY a.actual_value = BINARY '', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.review_id AS CHAR) ORDER BY CAST(q.review_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
  AND @review_type IN ('CONCERT', 'ALBUM', 'SONG')
    ) AS q
) AS a;

-- 77. Q22 / 타인 수정 차단
SET @member_id = 1, @review_id = 701, @review_type = 'CONCERT';
SET @member_id = 2;
INSERT INTO query_test_results
SELECT 77, 'Q22 / 타인 수정 차단', 0, a.actual_rows, '', a.actual_value,
       IF(a.actual_rows = 0 AND BINARY a.actual_value = BINARY '', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.block_id AS CHAR) ORDER BY CAST(q.block_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
ORDER BY sr.block_id
    ) AS q
) AS a;

-- 78. Q23 / 타인 수정 차단
SET @member_id = 1, @review_id = 701, @review_type = 'CONCERT';
SET @member_id = 2;
INSERT INTO query_test_results
SELECT 78, 'Q23 / 타인 수정 차단', 0, a.actual_rows, '', a.actual_value,
       IF(a.actual_rows = 0 AND BINARY a.actual_value = BINARY '', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.object_key AS CHAR) ORDER BY CAST(q.object_key AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
SELECT
    rp.photo_id,
    rp.object_key
FROM reviews r
JOIN review_photos rp ON r.review_id = rp.review_id
WHERE r.review_id = @review_id AND r.member_id = @member_id
  AND r.review_type = @review_type
  AND @review_type IN ('CONCERT', 'ALBUM', 'SONG')
ORDER BY rp.photo_id
    ) AS q
) AS a;

-- 79. Q25 / 타인 공개만
SET @member_id = 1, @song_id = 'S001', @tab = 'MINE';
SET @tab = 'OTHER';
INSERT INTO query_test_results
SELECT 79, 'Q25 / 타인 공개만', 1, a.actual_rows, '103', a.actual_value,
       IF(a.actual_rows = 1 AND BINARY a.actual_value = BINARY '103', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.review_id AS CHAR) ORDER BY CAST(q.review_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
ORDER BY r.created_at DESC, r.review_id DESC, sr.block_id
    ) AS q
) AS a;

-- 80. Q26 / 타인 공개만
SET @concert_id = 5, @member_id = 1, @tab = 'MINE';
SET @tab = 'OTHER';
INSERT INTO query_test_results
SELECT 80, 'Q26 / 타인 공개만', 1, a.actual_rows, '203', a.actual_value,
       IF(a.actual_rows = 1 AND BINARY a.actual_value = BINARY '203', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.review_id AS CHAR) ORDER BY CAST(q.review_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
ORDER BY r.created_at DESC, r.review_id DESC
    ) AS q
) AS a;

-- 81. Q27 / 비공개 타인 차단
SET @member_id = 1, @review_id = 103;
SET @review_id = 701, @member_id = 2;
INSERT INTO query_test_results
SELECT 81, 'Q27 / 비공개 타인 차단', 0, a.actual_rows, '', a.actual_value,
       IF(a.actual_rows = 0 AND BINARY a.actual_value = BINARY '', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.review_id AS CHAR) ORDER BY CAST(q.review_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
  AND (r.is_public = TRUE OR r.member_id = @member_id)
    ) AS q
) AS a;

-- 82. Q28 / 비공개 타인 차단
SET @member_id = 1, @review_id = 701;
SET @member_id = 2;
INSERT INTO query_test_results
SELECT 82, 'Q28 / 비공개 타인 차단', 0, a.actual_rows, '', a.actual_value,
       IF(a.actual_rows = 0 AND BINARY a.actual_value = BINARY '', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.session_id AS CHAR) ORDER BY CAST(q.session_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
ORDER BY cs.concert_date, cs.start_time, cs.session_id
    ) AS q
) AS a;

-- 83. Q29 / 비공개 타인 차단
SET @member_id = 1, @review_id = 701;
SET @member_id = 2;
INSERT INTO query_test_results
SELECT 83, 'Q29 / 비공개 타인 차단', 0, a.actual_rows, '', a.actual_value,
       IF(a.actual_rows = 0 AND BINARY a.actual_value = BINARY '', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.block_id AS CHAR) ORDER BY CAST(q.block_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
  AND (r.is_public = TRUE OR r.member_id = @member_id)
    ) AS q
) AS a;

-- 84. Q30 / 비공개 타인 차단
SET @member_id = 1, @review_id = 701;
SET @member_id = 2;
INSERT INTO query_test_results
SELECT 84, 'Q30 / 비공개 타인 차단', 0, a.actual_rows, '', a.actual_value,
       IF(a.actual_rows = 0 AND BINARY a.actual_value = BINARY '', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.object_key AS CHAR) ORDER BY CAST(q.object_key AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
SELECT
    rp.photo_id,
    rp.object_key
FROM reviews r
JOIN review_photos rp ON r.review_id = rp.review_id
WHERE r.review_id = @review_id
  AND (r.is_public = TRUE OR r.member_id = @member_id)
    ) AS q
) AS a;

-- 85. Q31 / 비회원 댓글 권한
SET @member_id = 1, @review_id = 103;
SET @member_id = NULL;
INSERT INTO query_test_results
SELECT 85, 'Q31 / 비회원 댓글 권한', 2, a.actual_rows, '1:0:0|2:0:0', a.actual_value,
       IF(a.actual_rows = 2 AND BINARY a.actual_value = BINARY '1:0:0|2:0:0', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(CONCAT(q.member_id,':',q.is_comment_owner,':',q.can_delete) AS CHAR) ORDER BY CAST(CONCAT(q.member_id,':',q.is_comment_owner,':',q.can_delete) AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
ORDER BY cm.created_at, cm.comment_id
    ) AS q
) AS a;

-- 86. Q34 / 비공개 필터
SET @is_public = NULL, @member_id = 1;
SET @is_public = FALSE;
INSERT INTO query_test_results
SELECT 86, 'Q34 / 비공개 필터', 0, a.actual_rows, '', a.actual_value,
       IF(a.actual_rows = 0 AND BINARY a.actual_value = BINARY '', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.review_id AS CHAR) ORDER BY CAST(q.review_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
ORDER BY r.created_at DESC, r.review_id DESC
    ) AS q
) AS a;

-- 87. Q35 / 공개 필터
SET @is_public = NULL, @member_id = 1;
SET @is_public = TRUE;
INSERT INTO query_test_results
SELECT 87, 'Q35 / 공개 필터', 0, a.actual_rows, '', a.actual_value,
       IF(a.actual_rows = 0 AND BINARY a.actual_value = BINARY '', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.review_id AS CHAR) ORDER BY CAST(q.review_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
ORDER BY r.created_at DESC, r.review_id DESC
    ) AS q
) AS a;

-- 88. Q36 / 비공개 필터
SET @is_public = NULL, @member_id = 1;
SET @is_public = FALSE;
INSERT INTO query_test_results
SELECT 88, 'Q36 / 비공개 필터', 1, a.actual_rows, '701', a.actual_value,
       IF(a.actual_rows = 1 AND BINARY a.actual_value = BINARY '701', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.review_id AS CHAR) ORDER BY CAST(q.review_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
ORDER BY r.created_at DESC, r.review_id DESC
    ) AS q
) AS a;

-- 89. Q39 / 알림 없는 회원
SET @member_id = 13001;
SET @member_id = 1;
INSERT INTO query_test_results
SELECT 89, 'Q39 / 알림 없는 회원', 1, a.actual_rows, '0', a.actual_value,
       IF(a.actual_rows = 1 AND BINARY a.actual_value = BINARY '0', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.unread_count AS CHAR) ORDER BY CAST(q.unread_count AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
SELECT
    COUNT(*) AS unread_count
FROM notifications n
WHERE n.member_id = @member_id
  AND n.is_read = FALSE
    ) AS q
) AS a;

-- 90. Q41 / 싱글 필터
SET @album_type = 'ALL', @artist_id = 'A02501';
SET @album_type = 'SINGLE';
INSERT INTO query_test_results
SELECT 90, 'Q41 / 싱글 필터', 1, a.actual_rows, 'AL003', a.actual_value,
       IF(a.actual_rows = 1 AND BINARY a.actual_value = BINARY 'AL003', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.album_id AS CHAR) ORDER BY CAST(q.album_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
LIMIT 21
    ) AS q
) AS a;

-- 91. Q42 / 즐겨찾기만
SET @artist_id = NULL, @favorites_only = 0, @from_date = CURDATE() - INTERVAL 30 DAY, @keyword = '', @member_id = 1, @to_date = CURDATE() + INTERVAL 30 DAY;
SET @favorites_only = 1;
INSERT INTO query_test_results
SELECT 91, 'Q42 / 즐겨찾기만', 5, a.actual_rows, '10|13|16|5|6', a.actual_value,
       IF(a.actual_rows = 5 AND BINARY a.actual_value = BINARY '10|13|16|5|6', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.session_id AS CHAR) ORDER BY CAST(q.session_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
ORDER BY cs.concert_date, cs.start_time IS NULL, cs.start_time, cs.session_id
    ) AS q
) AS a;

-- 92. Q43 / 즐겨찾기만
SET @artist_id = NULL, @favorites_only = 0, @from_date = CURDATE() - INTERVAL 30 DAY, @keyword = '', @member_id = 1, @to_date = CURDATE() + INTERVAL 30 DAY;
SET @favorites_only = 1;
INSERT INTO query_test_results
SELECT 92, 'Q43 / 즐겨찾기만', 4, a.actual_rows, '10|13|16|5', a.actual_value,
       IF(a.actual_rows = 4 AND BINARY a.actual_value = BINARY '10|13|16|5', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.ticket_sale_id AS CHAR) ORDER BY CAST(q.ticket_sale_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
ORDER BY ts.start_at, ts.ticket_sale_id
    ) AS q
) AS a;

-- 93. Q42 / 아티스트 검색
SET @artist_id = NULL, @favorites_only = 0, @from_date = CURDATE() - INTERVAL 30 DAY, @keyword = '', @member_id = 1, @to_date = CURDATE() + INTERVAL 30 DAY;
SET @keyword = '요아소비';
INSERT INTO query_test_results
SELECT 93, 'Q42 / 아티스트 검색', 2, a.actual_rows, '11|15', a.actual_value,
       IF(a.actual_rows = 2 AND BINARY a.actual_value = BINARY '11|15', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.session_id AS CHAR) ORDER BY CAST(q.session_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
ORDER BY cs.concert_date, cs.start_time IS NULL, cs.start_time, cs.session_id
    ) AS q
) AS a;

-- 94. Q43 / 아티스트 검색
SET @artist_id = NULL, @favorites_only = 0, @from_date = CURDATE() - INTERVAL 30 DAY, @keyword = '', @member_id = 1, @to_date = CURDATE() + INTERVAL 30 DAY;
SET @keyword = '요아소비';
INSERT INTO query_test_results
SELECT 94, 'Q43 / 아티스트 검색', 1, a.actual_rows, '11', a.actual_value,
       IF(a.actual_rows = 1 AND BINARY a.actual_value = BINARY '11', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.ticket_sale_id AS CHAR) ORDER BY CAST(q.ticket_sale_id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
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
ORDER BY ts.start_at, ts.ticket_sale_id
    ) AS q
) AS a;

-- 95. Q48 / 회원 검색
SET @keyword = '';
SET @keyword = 'member2401';
INSERT INTO query_test_results
SELECT 95, 'Q48 / 회원 검색', 1, a.actual_rows, '2401', a.actual_value,
       IF(a.actual_rows = 1 AND BINARY a.actual_value = BINARY '2401', 'PASS', 'FAIL')
FROM (
    SELECT COUNT(*) AS actual_rows, COALESCE(GROUP_CONCAT(CAST(q.id AS CHAR) ORDER BY CAST(q.id AS CHAR) SEPARATOR '|'), '') AS actual_value
    FROM (
SELECT m.id,
       m.email,
       m.nickname,
       m.created_at,
       m.status
FROM members m
WHERE m.email LIKE CONCAT('%', @keyword, '%')
   OR m.nickname LIKE CONCAT('%', @keyword, '%')
ORDER BY m.created_at DESC
    ) AS q
) AS a;

-- 실패 상세 (오류로 실행되지 않은 항목은 마지막 SUMMARY의 missing_count에 나타남)
SELECT * FROM query_test_results WHERE result = 'FAIL' ORDER BY test_no;
SELECT * FROM query_test_results ORDER BY test_no;
SELECT 95 AS expected_tests, COUNT(*) AS executed_tests,
       95 - COUNT(*) AS missing_count,
       COALESCE(SUM(result = 'PASS'),0) AS pass_count,
       COALESCE(SUM(result = 'FAIL'),0) AS fail_count,
       IF(COUNT(*) = 95 AND SUM(result = 'FAIL') = 0, 'PASS', 'FAIL') AS TOTAL
FROM query_test_results;
