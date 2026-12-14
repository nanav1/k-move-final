-- J-POP ARCHIVE: 최종 테이블 생성 SQL
-- 설계 기준일: 2026-12-13 / MySQL (InnoDB, utf8mb4)
-- 26개 테이블 / 193개 컬럼 / PK 26개 / AI 16개
-- FK 37개 (CASCADE 11, SET NULL 4, RESTRICT 22)
-- UNIQUE 6개 (단일 3, 복합 3) / 명시적 DEFAULT 4개
-- CHECK 및 추가 INDEX는 보류. PK/UNIQUE/FK 기본 인덱스 활용.
-- 실행 전 대상 DB를 선택하십시오. 신규 빈 DB용이며 기존 테이블을 삭제하지 않습니다.
-- 기존 DB의 변경은 별도 마이그레이션이 필요합니다.
-- 회원/이메일 인증 Java 초기값은 기존 구현 유지.

-- ============================================================
-- 1. 테이블 생성 (모든 테이블 생성 후 FK 추가)
-- ============================================================

-- 1.1 회원
CREATE TABLE members (
                         id BIGINT NOT NULL AUTO_INCREMENT,
                         email VARCHAR(255) NOT NULL UNIQUE,
                         nickname VARCHAR(20) NOT NULL UNIQUE,
                         password_hash VARCHAR(255) NOT NULL,
                         profile_image_url VARCHAR(2048) NULL,
                         role VARCHAR(20) NOT NULL,
                         status VARCHAR(20) NOT NULL,
                         email_verified BOOLEAN NOT NULL,
                         created_at DATETIME NOT NULL,
                         PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 1.2 이메일 인증
CREATE TABLE email_verification_tokens (
                                           id BIGINT NOT NULL AUTO_INCREMENT,
                                           member_id BIGINT NOT NULL,
                                           token_hash VARCHAR(64) NOT NULL UNIQUE,
                                           expires_at DATETIME NOT NULL,
                                           used BOOLEAN NOT NULL,
                                           invalidated BOOLEAN NOT NULL,
                                           failed_attempts INT NOT NULL DEFAULT 0,
                                           created_at DATETIME NOT NULL,
                                           PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 1.3 즐겨찾기
CREATE TABLE favorites (
                           member_id BIGINT NOT NULL,
                           artist_id CHAR(36) NOT NULL,
                           notify_enabled BOOLEAN NOT NULL DEFAULT TRUE,
                           created_at DATETIME NOT NULL,
                           PRIMARY KEY (member_id, artist_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 1.4 알림
CREATE TABLE notifications (
                               notification_id INT NOT NULL AUTO_INCREMENT,
                               member_id BIGINT NOT NULL,
                               notification_type VARCHAR(30) NOT NULL,
                               content TEXT NOT NULL,
                               concert_id INT NULL,
                               ticket_sale_id INT NULL,
                               review_id INT NULL,
                               dedupe_key VARCHAR(255) NOT NULL,
                               is_read BOOLEAN NOT NULL DEFAULT FALSE,
                               created_at DATETIME NOT NULL,
                               PRIMARY KEY (notification_id),
                               CONSTRAINT uq_notifications_member_id_dedupe_key UNIQUE (member_id, dedupe_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 2.1 아티스트
CREATE TABLE artists (
                         artist_id CHAR(36) NOT NULL,
                         name VARCHAR(255) NOT NULL,
                         korean_name VARCHAR(255) NULL,
                         aliases JSON NULL,
                         country CHAR(2) NULL,
                         begin_date VARCHAR(10) NULL,
                         artist_type VARCHAR(20) NULL,
                         disambiguation VARCHAR(255) NULL,
                         image_url TEXT NULL,
                         PRIMARY KEY (artist_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 2.2 앨범
CREATE TABLE albums (
                        album_id CHAR(36) NOT NULL,
                        name VARCHAR(255) NOT NULL,
                        first_release_date VARCHAR(10) NULL,
                        album_type VARCHAR(30) NULL,
                        image_url TEXT NULL,
                        artist_credits JSON NOT NULL,
                        PRIMARY KEY (album_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 2.3 곡
CREATE TABLE songs (
                       song_id CHAR(36) NOT NULL,
                       name VARCHAR(255) NOT NULL,
                       korean_name VARCHAR(255) NULL,
                       duration_ms INT NULL,
                       first_release_date VARCHAR(10) NULL,
                       image_url TEXT NULL,
                       image_source_url TEXT NULL,
                       artist_credits JSON NOT NULL,
                       PRIMARY KEY (song_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 2.4 개별 발매판
CREATE TABLE album_releases (
                                release_id CHAR(36) NOT NULL,
                                album_id CHAR(36) NOT NULL,
                                release_date VARCHAR(10) NULL,
                                release_country CHAR(2) NULL,
                                media_info JSON NULL,
                                PRIMARY KEY (release_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 2.5 앨범 수록곡
CREATE TABLE album_tracks (
                              track_id CHAR(36) NOT NULL,
                              release_id CHAR(36) NOT NULL,
                              song_id CHAR(36) NULL,
                              title VARCHAR(255) NOT NULL,
                              disc_no INT NOT NULL,
                              track_position INT NOT NULL,
                              track_number VARCHAR(20) NOT NULL,
                              duration_ms INT NULL,
                              PRIMARY KEY (track_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 2.6 검색 보조 데이터
CREATE TABLE search_assist_names (
                                     search_id INT NOT NULL AUTO_INCREMENT,
                                     target_type VARCHAR(10) NOT NULL,
                                     original_name VARCHAR(255) NOT NULL,
                                     korean_name VARCHAR(255) NULL,
                                     search_name VARCHAR(255) NOT NULL,
                                     alias_name VARCHAR(255) NULL,
                                     related_artist_name VARCHAR(255) NULL,
                                     PRIMARY KEY (search_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 3.1 공연
CREATE TABLE concerts (
                          concert_id INT NOT NULL AUTO_INCREMENT,
                          name VARCHAR(255) NULL,
                          subtitle VARCHAR(255) NULL,
                          tour_name VARCHAR(255) NULL,
                          period_start DATE NULL,
                          period_end DATE NULL,
                          venue_name VARCHAR(255) NULL,
                          venue_address VARCHAR(500) NULL,
                          region VARCHAR(100) NULL,
                          image_url TEXT NULL,
                          organizer VARCHAR(255) NULL,
                          status VARCHAR(20) NOT NULL,
                          protected_fields JSON NOT NULL,
                          PRIMARY KEY (concert_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 3.2 공연 출연 아티스트
CREATE TABLE concert_artists (
                                 concert_artist_id INT NOT NULL AUTO_INCREMENT,
                                 concert_id INT NOT NULL,
                                 artist_id CHAR(36) NULL,
                                 artist_name VARCHAR(255) NULL,
                                 link_status VARCHAR(20) NOT NULL,
                                 PRIMARY KEY (concert_artist_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 3.3 공연 회차
CREATE TABLE concert_sessions (
                                  session_id INT NOT NULL AUTO_INCREMENT,
                                  concert_id INT NOT NULL,
                                  concert_date DATE NOT NULL,
                                  start_time TIME NULL,
                                  end_at DATETIME NULL,
                                  venue_name VARCHAR(255) NULL,
                                  region VARCHAR(100) NULL,
                                  country CHAR(2) NULL,
                                  external_venue_id VARCHAR(100) NULL,
                                  status VARCHAR(20) NOT NULL,
                                  protected_fields JSON NOT NULL,
                                  PRIMARY KEY (session_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 3.4 공연 정보 출처
CREATE TABLE concert_sources (
                                 source_id INT NOT NULL AUTO_INCREMENT,
                                 concert_id INT NOT NULL,
                                 source_name VARCHAR(50) NOT NULL,
                                 external_notice_id VARCHAR(100) NULL,
                                 external_product_id VARCHAR(100) NULL,
                                 original_url TEXT NOT NULL,
                                 first_collected_at DATETIME NOT NULL,
                                 last_collected_at DATETIME NOT NULL,
                                 PRIMARY KEY (source_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 3.5 예매
CREATE TABLE ticket_sales (
                              ticket_sale_id INT NOT NULL AUTO_INCREMENT,
                              concert_id INT NOT NULL,
                              session_id INT NULL,
                              sale_type VARCHAR(20) NULL,
                              start_at DATETIME NULL,
                              end_at DATETIME NULL,
                              vendor VARCHAR(100) NULL,
                              sale_url TEXT NULL,
                              conditions TEXT NULL,
                              status VARCHAR(20) NOT NULL,
                              prices JSON NULL,
                              protected_fields JSON NOT NULL,
                              PRIMARY KEY (ticket_sale_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 3.6 세트리스트
CREATE TABLE setlists (
                          setlist_id VARCHAR(100) NOT NULL,
                          session_id INT NOT NULL,
                          artist_id CHAR(36) NOT NULL,
                          version_id VARCHAR(100) NOT NULL,
                          last_updated_at DATETIME NULL,
                          source_url TEXT NOT NULL,
                          sections JSON NOT NULL,
                          PRIMARY KEY (setlist_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 3.7 세트리스트 연주곡
CREATE TABLE setlist_tracks (
                                setlist_track_id INT NOT NULL AUTO_INCREMENT,
                                setlist_id VARCHAR(100) NOT NULL,
                                section_order INT NOT NULL,
                                play_order INT NOT NULL,
                                original_title VARCHAR(255) NOT NULL,
                                song_id CHAR(36) NULL,
                                matching_artist_id CHAR(36) NULL,
                                original_artist VARCHAR(255) NULL,
                                collaborators JSON NULL,
                                extra_info TEXT NULL,
                                PRIMARY KEY (setlist_track_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 4.1 공연 후기 및 음악 감상
CREATE TABLE reviews (
                         review_id INT NOT NULL AUTO_INCREMENT,
                         member_id BIGINT NOT NULL,
                         review_type VARCHAR(10) NOT NULL,
                         album_id CHAR(36) NULL,
                         release_id CHAR(36) NULL,
                         song_id CHAR(36) NULL,
                         title VARCHAR(255) NOT NULL,
                         body_json JSON NOT NULL,
                         is_public BOOLEAN NOT NULL DEFAULT FALSE,
                         created_at DATETIME NOT NULL,
                         updated_at DATETIME NOT NULL,
                         PRIMARY KEY (review_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 4.2 후기별 공연 회차
CREATE TABLE review_sessions (
                                 review_id INT NOT NULL,
                                 session_id INT NOT NULL,
                                 PRIMARY KEY (review_id, session_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 4.3 곡별 감상
CREATE TABLE review_song_reviews (
                                     review_id INT NOT NULL,
                                     block_id VARCHAR(100) NOT NULL,
                                     song_id CHAR(36) NULL,
                                     setlist_track_id INT NULL,
                                     track_id CHAR(36) NULL,
                                     content TEXT NOT NULL,
                                     PRIMARY KEY (review_id, block_id),
                                     CONSTRAINT uq_review_song_reviews_review_id_setlist_track_id UNIQUE (review_id, setlist_track_id),
                                     CONSTRAINT uq_review_song_reviews_review_id_track_id UNIQUE (review_id, track_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 4.4 첨부 사진
CREATE TABLE review_photos (
                               photo_id INT NOT NULL AUTO_INCREMENT,
                               review_id INT NOT NULL,
                               object_key VARCHAR(1024) NOT NULL,
                               PRIMARY KEY (photo_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 4.5 댓글
CREATE TABLE comments (
                          comment_id INT NOT NULL AUTO_INCREMENT,
                          review_id INT NOT NULL,
                          member_id BIGINT NOT NULL,
                          content VARCHAR(500) NOT NULL,
                          created_at DATETIME NOT NULL,
                          updated_at DATETIME NOT NULL,
                          PRIMARY KEY (comment_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 4.6 좋아요
CREATE TABLE review_likes (
                              review_id INT NOT NULL,
                              member_id BIGINT NOT NULL,
                              created_at DATETIME NOT NULL,
                              PRIMARY KEY (review_id, member_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 5.1 관리자 작업 이력
CREATE TABLE admin_actions (
                               action_id INT NOT NULL AUTO_INCREMENT,
                               admin_id BIGINT NULL,
                               action_type VARCHAR(50) NOT NULL,
                               target_type VARCHAR(50) NOT NULL,
                               target_id VARCHAR(100) NOT NULL,
                               action_summary TEXT NOT NULL,
                               created_at DATETIME NOT NULL,
                               PRIMARY KEY (action_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 5.2 API 이용 이력
CREATE TABLE api_call_logs (
                               api_log_id INT NOT NULL AUTO_INCREMENT,
                               api_name VARCHAR(50) NOT NULL,
                               called_at DATETIME NOT NULL,
                               success BOOLEAN NOT NULL,
                               PRIMARY KEY (api_log_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 5.3 자동·수동 수집 이력
CREATE TABLE collection_logs (
                                 collection_id INT NOT NULL AUTO_INCREMENT,
                                 source_name VARCHAR(50) NOT NULL,
                                 collection_target VARCHAR(100) NOT NULL,
                                 run_type VARCHAR(10) NOT NULL,
                                 started_at DATETIME NOT NULL,
                                 ended_at DATETIME NULL,
                                 collected_count INT NOT NULL,
                                 inserted_count INT NOT NULL,
                                 updated_count INT NOT NULL,
                                 result VARCHAR(20) NOT NULL,
                                 error_summary TEXT NULL,
                                 PRIMARY KEY (collection_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ============================================================
-- 2. FK 참조 관계 및 ON DELETE 규칙 (01~37)
-- ============================================================

-- FK 01
ALTER TABLE email_verification_tokens
    ADD CONSTRAINT fk_email_verification_tokens_member_id
        FOREIGN KEY (member_id) REFERENCES members (id)
            ON DELETE CASCADE;

-- FK 02
ALTER TABLE favorites
    ADD CONSTRAINT fk_favorites_member_id
        FOREIGN KEY (member_id) REFERENCES members (id)
            ON DELETE CASCADE;

-- FK 03
ALTER TABLE favorites
    ADD CONSTRAINT fk_favorites_artist_id
        FOREIGN KEY (artist_id) REFERENCES artists (artist_id)
            ON DELETE RESTRICT;

-- FK 04
ALTER TABLE notifications
    ADD CONSTRAINT fk_notifications_member_id
        FOREIGN KEY (member_id) REFERENCES members (id)
            ON DELETE CASCADE;

-- FK 05
ALTER TABLE notifications
    ADD CONSTRAINT fk_notifications_concert_id
        FOREIGN KEY (concert_id) REFERENCES concerts (concert_id)
            ON DELETE SET NULL;

-- FK 06
ALTER TABLE notifications
    ADD CONSTRAINT fk_notifications_ticket_sale_id
        FOREIGN KEY (ticket_sale_id) REFERENCES ticket_sales (ticket_sale_id)
            ON DELETE SET NULL;

-- FK 07
ALTER TABLE notifications
    ADD CONSTRAINT fk_notifications_review_id
        FOREIGN KEY (review_id) REFERENCES reviews (review_id)
            ON DELETE SET NULL;

-- FK 08
ALTER TABLE album_releases
    ADD CONSTRAINT fk_album_releases_album_id
        FOREIGN KEY (album_id) REFERENCES albums (album_id)
            ON DELETE RESTRICT;

-- FK 09
ALTER TABLE album_tracks
    ADD CONSTRAINT fk_album_tracks_release_id
        FOREIGN KEY (release_id) REFERENCES album_releases (release_id)
            ON DELETE RESTRICT;

-- FK 10
ALTER TABLE album_tracks
    ADD CONSTRAINT fk_album_tracks_song_id
        FOREIGN KEY (song_id) REFERENCES songs (song_id)
            ON DELETE RESTRICT;

-- FK 11
ALTER TABLE concert_artists
    ADD CONSTRAINT fk_concert_artists_concert_id
        FOREIGN KEY (concert_id) REFERENCES concerts (concert_id)
            ON DELETE RESTRICT;

-- FK 12
ALTER TABLE concert_artists
    ADD CONSTRAINT fk_concert_artists_artist_id
        FOREIGN KEY (artist_id) REFERENCES artists (artist_id)
            ON DELETE RESTRICT;

-- FK 13
ALTER TABLE concert_sessions
    ADD CONSTRAINT fk_concert_sessions_concert_id
        FOREIGN KEY (concert_id) REFERENCES concerts (concert_id)
            ON DELETE RESTRICT;

-- FK 14
ALTER TABLE concert_sources
    ADD CONSTRAINT fk_concert_sources_concert_id
        FOREIGN KEY (concert_id) REFERENCES concerts (concert_id)
            ON DELETE RESTRICT;

-- FK 15
ALTER TABLE ticket_sales
    ADD CONSTRAINT fk_ticket_sales_concert_id
        FOREIGN KEY (concert_id) REFERENCES concerts (concert_id)
            ON DELETE RESTRICT;

-- FK 16
ALTER TABLE ticket_sales
    ADD CONSTRAINT fk_ticket_sales_session_id
        FOREIGN KEY (session_id) REFERENCES concert_sessions (session_id)
            ON DELETE RESTRICT;

-- FK 17
ALTER TABLE setlists
    ADD CONSTRAINT fk_setlists_session_id
        FOREIGN KEY (session_id) REFERENCES concert_sessions (session_id)
            ON DELETE RESTRICT;

-- FK 18
ALTER TABLE setlists
    ADD CONSTRAINT fk_setlists_artist_id
        FOREIGN KEY (artist_id) REFERENCES artists (artist_id)
            ON DELETE RESTRICT;

-- FK 19
ALTER TABLE setlist_tracks
    ADD CONSTRAINT fk_setlist_tracks_setlist_id
        FOREIGN KEY (setlist_id) REFERENCES setlists (setlist_id)
            ON DELETE RESTRICT;

-- FK 20
ALTER TABLE setlist_tracks
    ADD CONSTRAINT fk_setlist_tracks_song_id
        FOREIGN KEY (song_id) REFERENCES songs (song_id)
            ON DELETE RESTRICT;

-- FK 21
ALTER TABLE setlist_tracks
    ADD CONSTRAINT fk_setlist_tracks_matching_artist_id
        FOREIGN KEY (matching_artist_id) REFERENCES artists (artist_id)
            ON DELETE RESTRICT;

-- FK 22
ALTER TABLE reviews
    ADD CONSTRAINT fk_reviews_member_id
        FOREIGN KEY (member_id) REFERENCES members (id)
            ON DELETE CASCADE;

-- FK 23
ALTER TABLE reviews
    ADD CONSTRAINT fk_reviews_album_id
        FOREIGN KEY (album_id) REFERENCES albums (album_id)
            ON DELETE RESTRICT;

-- FK 24
ALTER TABLE reviews
    ADD CONSTRAINT fk_reviews_release_id
        FOREIGN KEY (release_id) REFERENCES album_releases (release_id)
            ON DELETE RESTRICT;

-- FK 25
ALTER TABLE reviews
    ADD CONSTRAINT fk_reviews_song_id
        FOREIGN KEY (song_id) REFERENCES songs (song_id)
            ON DELETE RESTRICT;

-- FK 26
ALTER TABLE review_sessions
    ADD CONSTRAINT fk_review_sessions_review_id
        FOREIGN KEY (review_id) REFERENCES reviews (review_id)
            ON DELETE CASCADE;

-- FK 27
ALTER TABLE review_sessions
    ADD CONSTRAINT fk_review_sessions_session_id
        FOREIGN KEY (session_id) REFERENCES concert_sessions (session_id)
            ON DELETE RESTRICT;

-- FK 28
ALTER TABLE review_song_reviews
    ADD CONSTRAINT fk_review_song_reviews_review_id
        FOREIGN KEY (review_id) REFERENCES reviews (review_id)
            ON DELETE CASCADE;

-- FK 29
ALTER TABLE review_song_reviews
    ADD CONSTRAINT fk_review_song_reviews_song_id
        FOREIGN KEY (song_id) REFERENCES songs (song_id)
            ON DELETE RESTRICT;

-- FK 30
ALTER TABLE review_song_reviews
    ADD CONSTRAINT fk_review_song_reviews_setlist_track_id
        FOREIGN KEY (setlist_track_id) REFERENCES setlist_tracks (setlist_track_id)
            ON DELETE RESTRICT;

-- FK 31
ALTER TABLE review_song_reviews
    ADD CONSTRAINT fk_review_song_reviews_track_id
        FOREIGN KEY (track_id) REFERENCES album_tracks (track_id)
            ON DELETE RESTRICT;

-- FK 32
ALTER TABLE review_photos
    ADD CONSTRAINT fk_review_photos_review_id
        FOREIGN KEY (review_id) REFERENCES reviews (review_id)
            ON DELETE CASCADE;

-- FK 33
ALTER TABLE comments
    ADD CONSTRAINT fk_comments_review_id
        FOREIGN KEY (review_id) REFERENCES reviews (review_id)
            ON DELETE CASCADE;

-- FK 34
ALTER TABLE comments
    ADD CONSTRAINT fk_comments_member_id
        FOREIGN KEY (member_id) REFERENCES members (id)
            ON DELETE CASCADE;

-- FK 35
ALTER TABLE review_likes
    ADD CONSTRAINT fk_review_likes_review_id
        FOREIGN KEY (review_id) REFERENCES reviews (review_id)
            ON DELETE CASCADE;

-- FK 36
ALTER TABLE review_likes
    ADD CONSTRAINT fk_review_likes_member_id
        FOREIGN KEY (member_id) REFERENCES members (id)
            ON DELETE CASCADE;

-- FK 37
ALTER TABLE admin_actions
    ADD CONSTRAINT fk_admin_actions_admin_id
        FOREIGN KEY (admin_id) REFERENCES members (id)
            ON DELETE SET NULL;

-- 백엔드 검증 사항: 공연-회차, 앨범-발매판, 후기-곡별 감상의 참조 일치성.
-- NULL이 포함된 복합 UNIQUE는 중복을 허용하므로 대상 연주곡/수록곡의 필수 연결을 검증한다.
-- Cloudflare R2 실제 파일 삭제는 별도 백엔드 처리.
-- 인증 링크(요건정의서)와 숫자 인증번호(담당자 명세)의 차이는 기존 구조 유지 후 문서 정합화.
