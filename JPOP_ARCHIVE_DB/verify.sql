-- J-POP ARCHIVE | 최종 DB 구조 검증 SQL (2026-12-13)
-- 기준: 최종 schema.sql 및 최종 DB 설계서 (26개 테이블 / 193개 컬럼).
-- MySQL 8.0 이상 / 읽기 전용: SELECT, WITH만 사용. 데이터 및 구조 변경 없음.
-- MySQL Workbench에서 대상 테스트 DB를 선택한 후 전체 실행하십시오.
-- Flyway 사용 시 생성되는 flyway_schema_history는 검증 범위에서 제외합니다.
-- 1번 결과: 현재 연결 DB와 버전. 2번: SUMMARY의 TOTAL이 PASS인지 확인.
-- DETAIL 행은 불일치 항목만 표시. 3번: 실제 인덱스 현황(참고용).
-- 컬럼 DEFAULT가 NULL이면 명시적 DEFAULT NULL과 미지정은 메타데이터에서 구분하지 않습니다.
-- INT/BIGINT의 구버전 표시 폭은 무시하되, UNSIGNED 등 실제 타입 차이는 검사합니다.
-- FK의 ON UPDATE NO ACTION과 RESTRICT는 MySQL에서 동일하게 처리합니다.
-- PK/UNIQUE/FK 제약 이름 자체가 아니라 실제 컬럼 조합과 참조 관계를 검사합니다.
-- 추가 INDEX는 보류이므로 인덱스 목록만 조회하며, 자동/수동 생성 여부는 단정하지 않습니다.
-- 실제 INSERT/DELETE 동작, 백엔드 검증, R2 파일 삭제, 성능은 별도 테스트 대상입니다.

-- 1. 연결 환경 확인
SELECT DATABASE() AS selected_database,
       VERSION() AS mysql_version,
       @@SESSION.foreign_key_checks AS foreign_key_checks;

-- 2. 전체 구조 자동 비교
WITH
expected_columns (table_name, column_name, ordinal_position, column_type, is_nullable, default_value, extra, charset_name) AS (
    SELECT 'members', 'id', 1, 'bigint', 'NO', NULL, 'auto_increment', NULL
    UNION ALL SELECT 'members', 'email', 2, 'varchar(255)', 'NO', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'members', 'nickname', 3, 'varchar(20)', 'NO', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'members', 'password_hash', 4, 'varchar(255)', 'NO', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'members', 'profile_image_url', 5, 'varchar(2048)', 'YES', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'members', 'role', 6, 'varchar(20)', 'NO', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'members', 'status', 7, 'varchar(20)', 'NO', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'members', 'email_verified', 8, 'tinyint(1)', 'NO', NULL, '', NULL
    UNION ALL SELECT 'members', 'created_at', 9, 'datetime', 'NO', NULL, '', NULL
    UNION ALL SELECT 'email_verification_tokens', 'id', 1, 'bigint', 'NO', NULL, 'auto_increment', NULL
    UNION ALL SELECT 'email_verification_tokens', 'member_id', 2, 'bigint', 'NO', NULL, '', NULL
    UNION ALL SELECT 'email_verification_tokens', 'token_hash', 3, 'varchar(64)', 'NO', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'email_verification_tokens', 'expires_at', 4, 'datetime', 'NO', NULL, '', NULL
    UNION ALL SELECT 'email_verification_tokens', 'used', 5, 'tinyint(1)', 'NO', NULL, '', NULL
    UNION ALL SELECT 'email_verification_tokens', 'invalidated', 6, 'tinyint(1)', 'NO', NULL, '', NULL
    UNION ALL SELECT 'email_verification_tokens', 'failed_attempts', 7, 'int', 'NO', '0', '', NULL
    UNION ALL SELECT 'email_verification_tokens', 'created_at', 8, 'datetime', 'NO', NULL, '', NULL
    UNION ALL SELECT 'favorites', 'member_id', 1, 'bigint', 'NO', NULL, '', NULL
    UNION ALL SELECT 'favorites', 'artist_id', 2, 'char(36)', 'NO', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'favorites', 'notify_enabled', 3, 'tinyint(1)', 'NO', '1', '', NULL
    UNION ALL SELECT 'favorites', 'created_at', 4, 'datetime', 'NO', NULL, '', NULL
    UNION ALL SELECT 'notifications', 'notification_id', 1, 'int', 'NO', NULL, 'auto_increment', NULL
    UNION ALL SELECT 'notifications', 'member_id', 2, 'bigint', 'NO', NULL, '', NULL
    UNION ALL SELECT 'notifications', 'notification_type', 3, 'varchar(30)', 'NO', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'notifications', 'content', 4, 'text', 'NO', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'notifications', 'concert_id', 5, 'int', 'YES', NULL, '', NULL
    UNION ALL SELECT 'notifications', 'ticket_sale_id', 6, 'int', 'YES', NULL, '', NULL
    UNION ALL SELECT 'notifications', 'review_id', 7, 'int', 'YES', NULL, '', NULL
    UNION ALL SELECT 'notifications', 'dedupe_key', 8, 'varchar(255)', 'NO', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'notifications', 'is_read', 9, 'tinyint(1)', 'NO', '0', '', NULL
    UNION ALL SELECT 'notifications', 'created_at', 10, 'datetime', 'NO', NULL, '', NULL
    UNION ALL SELECT 'artists', 'artist_id', 1, 'char(36)', 'NO', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'artists', 'name', 2, 'varchar(255)', 'NO', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'artists', 'korean_name', 3, 'varchar(255)', 'YES', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'artists', 'aliases', 4, 'json', 'YES', NULL, '', NULL
    UNION ALL SELECT 'artists', 'country', 5, 'char(2)', 'YES', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'artists', 'begin_date', 6, 'varchar(10)', 'YES', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'artists', 'artist_type', 7, 'varchar(20)', 'YES', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'artists', 'disambiguation', 8, 'varchar(255)', 'YES', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'artists', 'image_url', 9, 'text', 'YES', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'albums', 'album_id', 1, 'char(36)', 'NO', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'albums', 'name', 2, 'varchar(255)', 'NO', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'albums', 'first_release_date', 3, 'varchar(10)', 'YES', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'albums', 'album_type', 4, 'varchar(30)', 'YES', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'albums', 'image_url', 5, 'text', 'YES', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'albums', 'artist_credits', 6, 'json', 'NO', NULL, '', NULL
    UNION ALL SELECT 'songs', 'song_id', 1, 'char(36)', 'NO', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'songs', 'name', 2, 'varchar(255)', 'NO', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'songs', 'korean_name', 3, 'varchar(255)', 'YES', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'songs', 'duration_ms', 4, 'int', 'YES', NULL, '', NULL
    UNION ALL SELECT 'songs', 'first_release_date', 5, 'varchar(10)', 'YES', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'songs', 'image_url', 6, 'text', 'YES', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'songs', 'image_source_url', 7, 'text', 'YES', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'songs', 'artist_credits', 8, 'json', 'NO', NULL, '', NULL
    UNION ALL SELECT 'album_releases', 'release_id', 1, 'char(36)', 'NO', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'album_releases', 'album_id', 2, 'char(36)', 'NO', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'album_releases', 'release_date', 3, 'varchar(10)', 'YES', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'album_releases', 'release_country', 4, 'char(2)', 'YES', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'album_releases', 'media_info', 5, 'json', 'YES', NULL, '', NULL
    UNION ALL SELECT 'album_tracks', 'track_id', 1, 'char(36)', 'NO', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'album_tracks', 'release_id', 2, 'char(36)', 'NO', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'album_tracks', 'song_id', 3, 'char(36)', 'YES', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'album_tracks', 'title', 4, 'varchar(255)', 'NO', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'album_tracks', 'disc_no', 5, 'int', 'NO', NULL, '', NULL
    UNION ALL SELECT 'album_tracks', 'track_position', 6, 'int', 'NO', NULL, '', NULL
    UNION ALL SELECT 'album_tracks', 'track_number', 7, 'varchar(20)', 'NO', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'album_tracks', 'duration_ms', 8, 'int', 'YES', NULL, '', NULL
    UNION ALL SELECT 'search_assist_names', 'search_id', 1, 'int', 'NO', NULL, 'auto_increment', NULL
    UNION ALL SELECT 'search_assist_names', 'target_type', 2, 'varchar(10)', 'NO', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'search_assist_names', 'original_name', 3, 'varchar(255)', 'NO', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'search_assist_names', 'korean_name', 4, 'varchar(255)', 'YES', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'search_assist_names', 'search_name', 5, 'varchar(255)', 'NO', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'search_assist_names', 'alias_name', 6, 'varchar(255)', 'YES', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'search_assist_names', 'related_artist_name', 7, 'varchar(255)', 'YES', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'concerts', 'concert_id', 1, 'int', 'NO', NULL, 'auto_increment', NULL
    UNION ALL SELECT 'concerts', 'name', 2, 'varchar(255)', 'YES', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'concerts', 'subtitle', 3, 'varchar(255)', 'YES', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'concerts', 'tour_name', 4, 'varchar(255)', 'YES', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'concerts', 'period_start', 5, 'date', 'YES', NULL, '', NULL
    UNION ALL SELECT 'concerts', 'period_end', 6, 'date', 'YES', NULL, '', NULL
    UNION ALL SELECT 'concerts', 'venue_name', 7, 'varchar(255)', 'YES', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'concerts', 'venue_address', 8, 'varchar(500)', 'YES', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'concerts', 'region', 9, 'varchar(100)', 'YES', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'concerts', 'image_url', 10, 'text', 'YES', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'concerts', 'organizer', 11, 'varchar(255)', 'YES', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'concerts', 'status', 12, 'varchar(20)', 'NO', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'concerts', 'protected_fields', 13, 'json', 'NO', NULL, '', NULL
    UNION ALL SELECT 'concert_artists', 'concert_artist_id', 1, 'int', 'NO', NULL, 'auto_increment', NULL
    UNION ALL SELECT 'concert_artists', 'concert_id', 2, 'int', 'NO', NULL, '', NULL
    UNION ALL SELECT 'concert_artists', 'artist_id', 3, 'char(36)', 'YES', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'concert_artists', 'artist_name', 4, 'varchar(255)', 'YES', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'concert_artists', 'link_status', 5, 'varchar(20)', 'NO', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'concert_sessions', 'session_id', 1, 'int', 'NO', NULL, 'auto_increment', NULL
    UNION ALL SELECT 'concert_sessions', 'concert_id', 2, 'int', 'NO', NULL, '', NULL
    UNION ALL SELECT 'concert_sessions', 'concert_date', 3, 'date', 'NO', NULL, '', NULL
    UNION ALL SELECT 'concert_sessions', 'start_time', 4, 'time', 'YES', NULL, '', NULL
    UNION ALL SELECT 'concert_sessions', 'end_at', 5, 'datetime', 'YES', NULL, '', NULL
    UNION ALL SELECT 'concert_sessions', 'venue_name', 6, 'varchar(255)', 'YES', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'concert_sessions', 'region', 7, 'varchar(100)', 'YES', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'concert_sessions', 'country', 8, 'char(2)', 'YES', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'concert_sessions', 'external_venue_id', 9, 'varchar(100)', 'YES', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'concert_sessions', 'status', 10, 'varchar(20)', 'NO', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'concert_sessions', 'protected_fields', 11, 'json', 'NO', NULL, '', NULL
    UNION ALL SELECT 'concert_sources', 'source_id', 1, 'int', 'NO', NULL, 'auto_increment', NULL
    UNION ALL SELECT 'concert_sources', 'concert_id', 2, 'int', 'NO', NULL, '', NULL
    UNION ALL SELECT 'concert_sources', 'source_name', 3, 'varchar(50)', 'NO', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'concert_sources', 'external_notice_id', 4, 'varchar(100)', 'YES', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'concert_sources', 'external_product_id', 5, 'varchar(100)', 'YES', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'concert_sources', 'original_url', 6, 'text', 'NO', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'concert_sources', 'first_collected_at', 7, 'datetime', 'NO', NULL, '', NULL
    UNION ALL SELECT 'concert_sources', 'last_collected_at', 8, 'datetime', 'NO', NULL, '', NULL
    UNION ALL SELECT 'ticket_sales', 'ticket_sale_id', 1, 'int', 'NO', NULL, 'auto_increment', NULL
    UNION ALL SELECT 'ticket_sales', 'concert_id', 2, 'int', 'NO', NULL, '', NULL
    UNION ALL SELECT 'ticket_sales', 'session_id', 3, 'int', 'YES', NULL, '', NULL
    UNION ALL SELECT 'ticket_sales', 'sale_type', 4, 'varchar(20)', 'YES', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'ticket_sales', 'start_at', 5, 'datetime', 'YES', NULL, '', NULL
    UNION ALL SELECT 'ticket_sales', 'end_at', 6, 'datetime', 'YES', NULL, '', NULL
    UNION ALL SELECT 'ticket_sales', 'vendor', 7, 'varchar(100)', 'YES', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'ticket_sales', 'sale_url', 8, 'text', 'YES', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'ticket_sales', 'conditions', 9, 'text', 'YES', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'ticket_sales', 'status', 10, 'varchar(20)', 'NO', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'ticket_sales', 'prices', 11, 'json', 'YES', NULL, '', NULL
    UNION ALL SELECT 'ticket_sales', 'protected_fields', 12, 'json', 'NO', NULL, '', NULL
    UNION ALL SELECT 'setlists', 'setlist_id', 1, 'varchar(100)', 'NO', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'setlists', 'session_id', 2, 'int', 'NO', NULL, '', NULL
    UNION ALL SELECT 'setlists', 'artist_id', 3, 'char(36)', 'NO', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'setlists', 'version_id', 4, 'varchar(100)', 'NO', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'setlists', 'last_updated_at', 5, 'datetime', 'YES', NULL, '', NULL
    UNION ALL SELECT 'setlists', 'source_url', 6, 'text', 'NO', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'setlists', 'sections', 7, 'json', 'NO', NULL, '', NULL
    UNION ALL SELECT 'setlist_tracks', 'setlist_track_id', 1, 'int', 'NO', NULL, 'auto_increment', NULL
    UNION ALL SELECT 'setlist_tracks', 'setlist_id', 2, 'varchar(100)', 'NO', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'setlist_tracks', 'section_order', 3, 'int', 'NO', NULL, '', NULL
    UNION ALL SELECT 'setlist_tracks', 'play_order', 4, 'int', 'NO', NULL, '', NULL
    UNION ALL SELECT 'setlist_tracks', 'original_title', 5, 'varchar(255)', 'NO', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'setlist_tracks', 'song_id', 6, 'char(36)', 'YES', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'setlist_tracks', 'matching_artist_id', 7, 'char(36)', 'YES', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'setlist_tracks', 'original_artist', 8, 'varchar(255)', 'YES', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'setlist_tracks', 'collaborators', 9, 'json', 'YES', NULL, '', NULL
    UNION ALL SELECT 'setlist_tracks', 'extra_info', 10, 'text', 'YES', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'reviews', 'review_id', 1, 'int', 'NO', NULL, 'auto_increment', NULL
    UNION ALL SELECT 'reviews', 'member_id', 2, 'bigint', 'NO', NULL, '', NULL
    UNION ALL SELECT 'reviews', 'review_type', 3, 'varchar(10)', 'NO', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'reviews', 'album_id', 4, 'char(36)', 'YES', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'reviews', 'release_id', 5, 'char(36)', 'YES', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'reviews', 'song_id', 6, 'char(36)', 'YES', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'reviews', 'title', 7, 'varchar(255)', 'NO', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'reviews', 'body_json', 8, 'json', 'NO', NULL, '', NULL
    UNION ALL SELECT 'reviews', 'is_public', 9, 'tinyint(1)', 'NO', '0', '', NULL
    UNION ALL SELECT 'reviews', 'created_at', 10, 'datetime', 'NO', NULL, '', NULL
    UNION ALL SELECT 'reviews', 'updated_at', 11, 'datetime', 'NO', NULL, '', NULL
    UNION ALL SELECT 'review_sessions', 'review_id', 1, 'int', 'NO', NULL, '', NULL
    UNION ALL SELECT 'review_sessions', 'session_id', 2, 'int', 'NO', NULL, '', NULL
    UNION ALL SELECT 'review_song_reviews', 'review_id', 1, 'int', 'NO', NULL, '', NULL
    UNION ALL SELECT 'review_song_reviews', 'block_id', 2, 'varchar(100)', 'NO', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'review_song_reviews', 'song_id', 3, 'char(36)', 'YES', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'review_song_reviews', 'setlist_track_id', 4, 'int', 'YES', NULL, '', NULL
    UNION ALL SELECT 'review_song_reviews', 'track_id', 5, 'char(36)', 'YES', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'review_song_reviews', 'content', 6, 'text', 'NO', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'review_photos', 'photo_id', 1, 'int', 'NO', NULL, 'auto_increment', NULL
    UNION ALL SELECT 'review_photos', 'review_id', 2, 'int', 'NO', NULL, '', NULL
    UNION ALL SELECT 'review_photos', 'object_key', 3, 'varchar(1024)', 'NO', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'comments', 'comment_id', 1, 'int', 'NO', NULL, 'auto_increment', NULL
    UNION ALL SELECT 'comments', 'review_id', 2, 'int', 'NO', NULL, '', NULL
    UNION ALL SELECT 'comments', 'member_id', 3, 'bigint', 'NO', NULL, '', NULL
    UNION ALL SELECT 'comments', 'content', 4, 'varchar(500)', 'NO', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'comments', 'created_at', 5, 'datetime', 'NO', NULL, '', NULL
    UNION ALL SELECT 'comments', 'updated_at', 6, 'datetime', 'NO', NULL, '', NULL
    UNION ALL SELECT 'review_likes', 'review_id', 1, 'int', 'NO', NULL, '', NULL
    UNION ALL SELECT 'review_likes', 'member_id', 2, 'bigint', 'NO', NULL, '', NULL
    UNION ALL SELECT 'review_likes', 'created_at', 3, 'datetime', 'NO', NULL, '', NULL
    UNION ALL SELECT 'admin_actions', 'action_id', 1, 'int', 'NO', NULL, 'auto_increment', NULL
    UNION ALL SELECT 'admin_actions', 'admin_id', 2, 'bigint', 'YES', NULL, '', NULL
    UNION ALL SELECT 'admin_actions', 'action_type', 3, 'varchar(50)', 'NO', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'admin_actions', 'target_type', 4, 'varchar(50)', 'NO', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'admin_actions', 'target_id', 5, 'varchar(100)', 'NO', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'admin_actions', 'action_summary', 6, 'text', 'NO', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'admin_actions', 'created_at', 7, 'datetime', 'NO', NULL, '', NULL
    UNION ALL SELECT 'api_call_logs', 'api_log_id', 1, 'int', 'NO', NULL, 'auto_increment', NULL
    UNION ALL SELECT 'api_call_logs', 'api_name', 2, 'varchar(50)', 'NO', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'api_call_logs', 'called_at', 3, 'datetime', 'NO', NULL, '', NULL
    UNION ALL SELECT 'api_call_logs', 'success', 4, 'tinyint(1)', 'NO', NULL, '', NULL
    UNION ALL SELECT 'collection_logs', 'collection_id', 1, 'int', 'NO', NULL, 'auto_increment', NULL
    UNION ALL SELECT 'collection_logs', 'source_name', 2, 'varchar(50)', 'NO', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'collection_logs', 'collection_target', 3, 'varchar(100)', 'NO', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'collection_logs', 'run_type', 4, 'varchar(10)', 'NO', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'collection_logs', 'started_at', 5, 'datetime', 'NO', NULL, '', NULL
    UNION ALL SELECT 'collection_logs', 'ended_at', 6, 'datetime', 'YES', NULL, '', NULL
    UNION ALL SELECT 'collection_logs', 'collected_count', 7, 'int', 'NO', NULL, '', NULL
    UNION ALL SELECT 'collection_logs', 'inserted_count', 8, 'int', 'NO', NULL, '', NULL
    UNION ALL SELECT 'collection_logs', 'updated_count', 9, 'int', 'NO', NULL, '', NULL
    UNION ALL SELECT 'collection_logs', 'result', 10, 'varchar(20)', 'NO', NULL, '', 'utf8mb4'
    UNION ALL SELECT 'collection_logs', 'error_summary', 11, 'text', 'YES', NULL, '', 'utf8mb4'
),
expected_keys (table_name, key_type, key_columns) AS (
    SELECT 'members', 'UNIQUE', 'email'
    UNION ALL SELECT 'members', 'UNIQUE', 'nickname'
    UNION ALL SELECT 'members', 'PRIMARY KEY', 'id'
    UNION ALL SELECT 'email_verification_tokens', 'UNIQUE', 'token_hash'
    UNION ALL SELECT 'email_verification_tokens', 'PRIMARY KEY', 'id'
    UNION ALL SELECT 'favorites', 'PRIMARY KEY', 'member_id,artist_id'
    UNION ALL SELECT 'notifications', 'PRIMARY KEY', 'notification_id'
    UNION ALL SELECT 'notifications', 'UNIQUE', 'member_id,dedupe_key'
    UNION ALL SELECT 'artists', 'PRIMARY KEY', 'artist_id'
    UNION ALL SELECT 'albums', 'PRIMARY KEY', 'album_id'
    UNION ALL SELECT 'songs', 'PRIMARY KEY', 'song_id'
    UNION ALL SELECT 'album_releases', 'PRIMARY KEY', 'release_id'
    UNION ALL SELECT 'album_tracks', 'PRIMARY KEY', 'track_id'
    UNION ALL SELECT 'search_assist_names', 'PRIMARY KEY', 'search_id'
    UNION ALL SELECT 'concerts', 'PRIMARY KEY', 'concert_id'
    UNION ALL SELECT 'concert_artists', 'PRIMARY KEY', 'concert_artist_id'
    UNION ALL SELECT 'concert_sessions', 'PRIMARY KEY', 'session_id'
    UNION ALL SELECT 'concert_sources', 'PRIMARY KEY', 'source_id'
    UNION ALL SELECT 'ticket_sales', 'PRIMARY KEY', 'ticket_sale_id'
    UNION ALL SELECT 'setlists', 'PRIMARY KEY', 'setlist_id'
    UNION ALL SELECT 'setlist_tracks', 'PRIMARY KEY', 'setlist_track_id'
    UNION ALL SELECT 'reviews', 'PRIMARY KEY', 'review_id'
    UNION ALL SELECT 'review_sessions', 'PRIMARY KEY', 'review_id,session_id'
    UNION ALL SELECT 'review_song_reviews', 'PRIMARY KEY', 'review_id,block_id'
    UNION ALL SELECT 'review_song_reviews', 'UNIQUE', 'review_id,setlist_track_id'
    UNION ALL SELECT 'review_song_reviews', 'UNIQUE', 'review_id,track_id'
    UNION ALL SELECT 'review_photos', 'PRIMARY KEY', 'photo_id'
    UNION ALL SELECT 'comments', 'PRIMARY KEY', 'comment_id'
    UNION ALL SELECT 'review_likes', 'PRIMARY KEY', 'review_id,member_id'
    UNION ALL SELECT 'admin_actions', 'PRIMARY KEY', 'action_id'
    UNION ALL SELECT 'api_call_logs', 'PRIMARY KEY', 'api_log_id'
    UNION ALL SELECT 'collection_logs', 'PRIMARY KEY', 'collection_id'
),
expected_fks (fk_no, table_name, child_columns, parent_table, parent_columns, delete_rule) AS (
    SELECT 1, 'email_verification_tokens', 'member_id', 'members', 'id', 'CASCADE'
    UNION ALL SELECT 2, 'favorites', 'member_id', 'members', 'id', 'CASCADE'
    UNION ALL SELECT 3, 'favorites', 'artist_id', 'artists', 'artist_id', 'RESTRICT'
    UNION ALL SELECT 4, 'notifications', 'member_id', 'members', 'id', 'CASCADE'
    UNION ALL SELECT 5, 'notifications', 'concert_id', 'concerts', 'concert_id', 'SET NULL'
    UNION ALL SELECT 6, 'notifications', 'ticket_sale_id', 'ticket_sales', 'ticket_sale_id', 'SET NULL'
    UNION ALL SELECT 7, 'notifications', 'review_id', 'reviews', 'review_id', 'SET NULL'
    UNION ALL SELECT 8, 'album_releases', 'album_id', 'albums', 'album_id', 'RESTRICT'
    UNION ALL SELECT 9, 'album_tracks', 'release_id', 'album_releases', 'release_id', 'RESTRICT'
    UNION ALL SELECT 10, 'album_tracks', 'song_id', 'songs', 'song_id', 'RESTRICT'
    UNION ALL SELECT 11, 'concert_artists', 'concert_id', 'concerts', 'concert_id', 'RESTRICT'
    UNION ALL SELECT 12, 'concert_artists', 'artist_id', 'artists', 'artist_id', 'RESTRICT'
    UNION ALL SELECT 13, 'concert_sessions', 'concert_id', 'concerts', 'concert_id', 'RESTRICT'
    UNION ALL SELECT 14, 'concert_sources', 'concert_id', 'concerts', 'concert_id', 'RESTRICT'
    UNION ALL SELECT 15, 'ticket_sales', 'concert_id', 'concerts', 'concert_id', 'RESTRICT'
    UNION ALL SELECT 16, 'ticket_sales', 'session_id', 'concert_sessions', 'session_id', 'RESTRICT'
    UNION ALL SELECT 17, 'setlists', 'session_id', 'concert_sessions', 'session_id', 'RESTRICT'
    UNION ALL SELECT 18, 'setlists', 'artist_id', 'artists', 'artist_id', 'RESTRICT'
    UNION ALL SELECT 19, 'setlist_tracks', 'setlist_id', 'setlists', 'setlist_id', 'RESTRICT'
    UNION ALL SELECT 20, 'setlist_tracks', 'song_id', 'songs', 'song_id', 'RESTRICT'
    UNION ALL SELECT 21, 'setlist_tracks', 'matching_artist_id', 'artists', 'artist_id', 'RESTRICT'
    UNION ALL SELECT 22, 'reviews', 'member_id', 'members', 'id', 'CASCADE'
    UNION ALL SELECT 23, 'reviews', 'album_id', 'albums', 'album_id', 'RESTRICT'
    UNION ALL SELECT 24, 'reviews', 'release_id', 'album_releases', 'release_id', 'RESTRICT'
    UNION ALL SELECT 25, 'reviews', 'song_id', 'songs', 'song_id', 'RESTRICT'
    UNION ALL SELECT 26, 'review_sessions', 'review_id', 'reviews', 'review_id', 'CASCADE'
    UNION ALL SELECT 27, 'review_sessions', 'session_id', 'concert_sessions', 'session_id', 'RESTRICT'
    UNION ALL SELECT 28, 'review_song_reviews', 'review_id', 'reviews', 'review_id', 'CASCADE'
    UNION ALL SELECT 29, 'review_song_reviews', 'song_id', 'songs', 'song_id', 'RESTRICT'
    UNION ALL SELECT 30, 'review_song_reviews', 'setlist_track_id', 'setlist_tracks', 'setlist_track_id', 'RESTRICT'
    UNION ALL SELECT 31, 'review_song_reviews', 'track_id', 'album_tracks', 'track_id', 'RESTRICT'
    UNION ALL SELECT 32, 'review_photos', 'review_id', 'reviews', 'review_id', 'CASCADE'
    UNION ALL SELECT 33, 'comments', 'review_id', 'reviews', 'review_id', 'CASCADE'
    UNION ALL SELECT 34, 'comments', 'member_id', 'members', 'id', 'CASCADE'
    UNION ALL SELECT 35, 'review_likes', 'review_id', 'reviews', 'review_id', 'CASCADE'
    UNION ALL SELECT 36, 'review_likes', 'member_id', 'members', 'id', 'CASCADE'
    UNION ALL SELECT 37, 'admin_actions', 'admin_id', 'members', 'id', 'SET NULL'
)
, expected_tables AS (
    SELECT DISTINCT table_name FROM expected_columns
), actual_tables AS (
    SELECT TABLE_NAME AS table_name, ENGINE AS engine, TABLE_COLLATION AS table_collation
    FROM information_schema.TABLES
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_TYPE = 'BASE TABLE'
      AND TABLE_NAME <> 'flyway_schema_history'
), actual_columns AS (
    SELECT c.TABLE_NAME AS table_name, c.COLUMN_NAME AS column_name,
           c.ORDINAL_POSITION AS ordinal_position,
           CASE WHEN LOWER(c.COLUMN_TYPE) IN ('int(11)', 'bigint(20)')
                THEN LOWER(c.DATA_TYPE) ELSE LOWER(c.COLUMN_TYPE) END AS column_type,
           c.IS_NULLABLE AS is_nullable, c.COLUMN_DEFAULT AS default_value,
           LOWER(c.EXTRA) AS extra, c.CHARACTER_SET_NAME AS charset_name
    FROM information_schema.COLUMNS c
    JOIN actual_tables t ON t.table_name = c.TABLE_NAME
    WHERE c.TABLE_SCHEMA = DATABASE()
), actual_keys AS (
    SELECT s.TABLE_NAME AS table_name, s.INDEX_NAME AS index_name,
           CASE WHEN s.INDEX_NAME = 'PRIMARY' THEN 'PRIMARY KEY' ELSE 'UNIQUE' END AS key_type,
           GROUP_CONCAT(CONCAT(COALESCE(s.COLUMN_NAME, '[expression]'),
               IF(s.SUB_PART IS NULL, '', CONCAT('(', s.SUB_PART, ')')))
               ORDER BY s.SEQ_IN_INDEX SEPARATOR ',') AS key_columns,
           COUNT(*) AS column_count
    FROM information_schema.STATISTICS s
    JOIN actual_tables t ON t.table_name = s.TABLE_NAME
    WHERE s.TABLE_SCHEMA = DATABASE() AND s.NON_UNIQUE = 0
    GROUP BY s.TABLE_NAME, s.INDEX_NAME
), actual_fks AS (
    SELECT k.TABLE_NAME AS table_name, k.CONSTRAINT_NAME AS constraint_name,
           GROUP_CONCAT(k.COLUMN_NAME ORDER BY k.ORDINAL_POSITION SEPARATOR ',') AS child_columns,
           k.REFERENCED_TABLE_SCHEMA AS parent_schema, k.REFERENCED_TABLE_NAME AS parent_table,
           GROUP_CONCAT(k.REFERENCED_COLUMN_NAME ORDER BY k.ORDINAL_POSITION SEPARATOR ',') AS parent_columns,
           CASE WHEN r.DELETE_RULE = 'NO ACTION' THEN 'RESTRICT' ELSE r.DELETE_RULE END AS delete_rule,
           CASE WHEN r.UPDATE_RULE = 'NO ACTION' THEN 'RESTRICT' ELSE r.UPDATE_RULE END AS update_rule
    FROM information_schema.KEY_COLUMN_USAGE k
    JOIN information_schema.REFERENTIAL_CONSTRAINTS r
      ON r.CONSTRAINT_SCHEMA = k.CONSTRAINT_SCHEMA
     AND r.TABLE_NAME = k.TABLE_NAME AND r.CONSTRAINT_NAME = k.CONSTRAINT_NAME
    JOIN actual_tables t ON t.table_name = k.TABLE_NAME
    WHERE k.TABLE_SCHEMA = DATABASE() AND k.REFERENCED_TABLE_NAME IS NOT NULL
    GROUP BY k.TABLE_NAME, k.CONSTRAINT_NAME, k.REFERENCED_TABLE_SCHEMA,
             k.REFERENCED_TABLE_NAME, r.DELETE_RULE, r.UPDATE_RULE
), actual_checks AS (
    SELECT tc.TABLE_NAME AS table_name, tc.CONSTRAINT_NAME AS constraint_name
    FROM information_schema.TABLE_CONSTRAINTS tc
    JOIN actual_tables t ON t.table_name = tc.TABLE_NAME
    WHERE tc.TABLE_SCHEMA = DATABASE() AND tc.CONSTRAINT_TYPE = 'CHECK'
), metrics AS (
    SELECT 1 AS seq, 'DATABASE selected' AS item, 1 AS expected_count, IF(DATABASE() IS NULL,0,1) AS actual_count
    UNION ALL SELECT 2,'FK checks enabled',1,@@SESSION.foreign_key_checks
    UNION ALL SELECT 3,'TABLES',26,(SELECT COUNT(*) FROM actual_tables)
    UNION ALL SELECT 4,'COLUMNS',193,(SELECT COUNT(*) FROM actual_columns)
    UNION ALL SELECT 5,'PK single',22,(SELECT COUNT(*) FROM actual_keys WHERE key_type='PRIMARY KEY' AND column_count=1)
    UNION ALL SELECT 6,'PK composite',4,(SELECT COUNT(*) FROM actual_keys WHERE key_type='PRIMARY KEY' AND column_count>1)
    UNION ALL SELECT 7,'AUTO_INCREMENT',16,(SELECT COUNT(*) FROM actual_columns WHERE extra LIKE '%auto_increment%')
    UNION ALL SELECT 8,'FK total',37,(SELECT COUNT(*) FROM actual_fks)
    UNION ALL SELECT 9,'ON DELETE CASCADE',11,(SELECT COUNT(*) FROM actual_fks WHERE delete_rule='CASCADE')
    UNION ALL SELECT 10,'ON DELETE SET NULL',4,(SELECT COUNT(*) FROM actual_fks WHERE delete_rule='SET NULL')
    UNION ALL SELECT 11,'ON DELETE RESTRICT',22,(SELECT COUNT(*) FROM actual_fks WHERE delete_rule='RESTRICT')
    UNION ALL SELECT 12,'UNIQUE single',3,(SELECT COUNT(*) FROM actual_keys WHERE key_type='UNIQUE' AND column_count=1)
    UNION ALL SELECT 13,'UNIQUE composite',3,(SELECT COUNT(*) FROM actual_keys WHERE key_type='UNIQUE' AND column_count>1)
    UNION ALL SELECT 14,'DEFAULT non-NULL',4,(SELECT COUNT(*) FROM actual_columns WHERE default_value IS NOT NULL)
    UNION ALL SELECT 15,'CHECK',0,(SELECT COUNT(*) FROM actual_checks)
), differences AS (
    -- 테이블 이름, 엔진, 문자셋
    SELECT 'TABLE missing' AS item, e.table_name AS object_name,
           'exists' AS expected_value, 'missing' AS actual_value
    FROM expected_tables e LEFT JOIN actual_tables a ON a.table_name=e.table_name
    WHERE a.table_name IS NULL
    UNION ALL
    SELECT 'TABLE unexpected', a.table_name, 'not present', 'exists'
    FROM actual_tables a LEFT JOIN expected_tables e ON e.table_name=a.table_name
    WHERE e.table_name IS NULL
    UNION ALL
    SELECT 'TABLE engine/charset', a.table_name, 'InnoDB / utf8mb4', CONCAT_WS(' / ',a.engine,a.table_collation)
    FROM actual_tables a JOIN expected_tables e ON e.table_name=a.table_name
    WHERE LOWER(COALESCE(a.engine,'')) <> 'innodb' OR LEFT(COALESCE(a.table_collation,''),8) <> 'utf8mb4_'
    -- 전체 컬럼 이름, 순서, 자료형, NULL 여부, 기본값 및 AI
    UNION ALL
    SELECT 'COLUMN missing', CONCAT(e.table_name,'.',e.column_name), 'exists', 'missing'
    FROM expected_columns e LEFT JOIN actual_columns a ON a.table_name=e.table_name AND a.column_name=e.column_name
    WHERE a.column_name IS NULL
    UNION ALL
    SELECT 'COLUMN unexpected', CONCAT(a.table_name,'.',a.column_name), 'not present', 'exists'
    FROM actual_columns a LEFT JOIN expected_columns e ON a.table_name=e.table_name AND a.column_name=e.column_name
    WHERE e.column_name IS NULL
    UNION ALL
    SELECT 'COLUMN definition', CONCAT(e.table_name,'.',e.column_name),
           CONCAT('pos=',e.ordinal_position,'; type=',e.column_type,'; nullable=',e.is_nullable,
                  '; default=',COALESCE(e.default_value,'NULL'),'; extra=',e.extra,
                  '; charset=',COALESCE(e.charset_name,'-')),
           CONCAT('pos=',a.ordinal_position,'; type=',a.column_type,'; nullable=',a.is_nullable,
                  '; default=',COALESCE(a.default_value,'NULL'),'; extra=',a.extra,
                  '; charset=',COALESCE(a.charset_name,'-'))
    FROM expected_columns e JOIN actual_columns a ON a.table_name=e.table_name AND a.column_name=e.column_name
    WHERE e.ordinal_position<>a.ordinal_position OR e.column_type<>a.column_type
       OR e.is_nullable<>a.is_nullable OR NOT(e.default_value <=> a.default_value)
       OR e.extra<>a.extra OR (e.charset_name IS NOT NULL AND NOT(e.charset_name <=> a.charset_name))
    -- PK 및 UNIQUE: 컬럼 조합과 순서를 비교 (PK와 UNIQUE는 별도)
    UNION ALL
    SELECT CONCAT(e.key_type,' missing'), CONCAT(e.table_name,'(',e.key_columns,')'), 'exists', 'missing'
    FROM expected_keys e LEFT JOIN actual_keys a ON a.table_name=e.table_name AND a.key_type=e.key_type AND a.key_columns=e.key_columns
    WHERE a.table_name IS NULL
    UNION ALL
    SELECT CONCAT(a.key_type,' unexpected'), CONCAT(a.table_name,'(',a.key_columns,')'), 'not present', a.index_name
    FROM actual_keys a LEFT JOIN expected_keys e ON a.table_name=e.table_name AND a.key_type=e.key_type AND a.key_columns=e.key_columns
    WHERE e.table_name IS NULL
    -- FK: 자식/부모 컬럼 조합, 동일 DB 참조 및 삭제·갱신 규칙 비교
    UNION ALL
    SELECT 'FK missing/mismatch', CONCAT(LPAD(e.fk_no,2,'0'),' ',e.table_name,'(',e.child_columns,')'),
           CONCAT(e.parent_table,'(',e.parent_columns,') ON DELETE ',e.delete_rule,' ON UPDATE RESTRICT'),
           'no exact match (see unexpected FK if present)'
    FROM expected_fks e LEFT JOIN actual_fks a
      ON a.table_name=e.table_name AND a.child_columns=e.child_columns
     AND a.parent_schema=DATABASE() AND a.parent_table=e.parent_table AND a.parent_columns=e.parent_columns
     AND a.delete_rule=e.delete_rule AND a.update_rule='RESTRICT'
    WHERE a.table_name IS NULL
    UNION ALL
    SELECT 'FK unexpected/mismatch', CONCAT(a.table_name,'(',a.child_columns,')'),
           'no such FK definition', CONCAT(a.constraint_name,': ',a.parent_schema,'.',a.parent_table,'(',a.parent_columns,') ON DELETE ',a.delete_rule,' ON UPDATE ',a.update_rule)
    FROM actual_fks a LEFT JOIN expected_fks e
      ON a.table_name=e.table_name AND a.child_columns=e.child_columns
     AND a.parent_schema=DATABASE() AND a.parent_table=e.parent_table AND a.parent_columns=e.parent_columns
     AND a.delete_rule=e.delete_rule AND a.update_rule='RESTRICT'
    WHERE e.table_name IS NULL
    UNION ALL
    SELECT 'CHECK unexpected', CONCAT(table_name,'.',constraint_name), 'not present', 'exists'
    FROM actual_checks
), results AS (
    SELECT 0 AS seq, 'SUMMARY' AS section, 'TOTAL' AS item, '-' AS object_name,
           'all checks pass' AS expected_value,
           CONCAT((SELECT COUNT(*) FROM metrics WHERE actual_count<>expected_count),' count mismatches; ',
                  (SELECT COUNT(*) FROM differences),' detail mismatches') AS actual_value,
           CASE WHEN EXISTS (SELECT 1 FROM metrics WHERE actual_count<>expected_count)
                     OR EXISTS (SELECT 1 FROM differences) THEN 'FAIL' ELSE 'PASS' END AS result
    UNION ALL
    SELECT seq,'SUMMARY',item,'-',CAST(expected_count AS CHAR),CAST(actual_count AS CHAR),IF(actual_count=expected_count,'PASS','FAIL')
    FROM metrics
    UNION ALL
    SELECT 100,'DETAIL',item,object_name,expected_value,actual_value,'FAIL' FROM differences
)
SELECT section,item,object_name,expected_value,actual_value,result
FROM results
ORDER BY seq,item,object_name;

-- 3. 인덱스 목록 (참고용: PK/UNIQUE/FK용 인덱스 포함)
SELECT s.TABLE_NAME AS table_name, s.INDEX_NAME AS index_name,
       s.NON_UNIQUE AS non_unique, s.SEQ_IN_INDEX AS seq_in_index,
       s.COLUMN_NAME AS column_name, s.INDEX_TYPE AS index_type
FROM information_schema.STATISTICS s
WHERE s.TABLE_SCHEMA = DATABASE()
  AND s.TABLE_NAME <> 'flyway_schema_history'
ORDER BY s.TABLE_NAME,s.INDEX_NAME,s.SEQ_IN_INDEX;
