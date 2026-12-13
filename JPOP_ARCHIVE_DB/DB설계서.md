# J-POP ARCHIVE — 최종 DB 설계서 (최종 설계본)

작성 기준일: 2026-12-13 | WBS 1.3.1 데이터베이스 설계 | 대상: MySQL / InnoDB / utf8mb4

> 본 문서는 현재까지 결정한 설계 기준의 정리본이다. 관리자 작업 이력을 포함하여 FK 37개를 설계 기준으로 확정하며, CHECK 및 추가 INDEX는 보류한다. 실제 SQL 적용 및 DB 실행 검증은 다음 단계에서 진행한다.

## 1. 설계 개요

회원, 음악, 공연 및 예매, 사용자 기록, 관리자 및 운영의 5개 영역을 분리한다. MusicBrainz 식별자는 기존 CHAR(36) PK를 유지하며, setlist.fm 식별자는 기존 VARCHAR(100) PK를 유지한다. 내부 정수형 단일 PK 16개에는 AUTO_INCREMENT를 적용한다.

| 항목 | 개수 |
|---|---:|
| 테이블 | 26 |
| 컬럼 | 193 |
| 단일 PK / 복합 PK | 22 / 4 |
| AUTO_INCREMENT | 16 |
| FK | 37 |
| CASCADE / SET NULL / RESTRICT | 11 / 4 / 22 |
| 단일 UNIQUE / 복합 UNIQUE | 3 / 3 |
| DEFAULT | 4 |
| CHECK / 추가 INDEX | 보류 |

## 2. 테이블 목록

| 영역 | 테이블 | 컬럼 | PK | FK | AI |
|---|---:|---:|---:|---:|---:|
| 회원 | 4 | 31 | 4 | 7 | 3 |
| 음악 | 6 | 43 | 6 | 3 | 1 |
| 공연 및 예매 | 7 | 66 | 7 | 11 | 6 |
| 사용자 기록 | 6 | 31 | 6 | 15 | 3 |
| 관리자 및 운영 | 3 | 22 | 3 | 1 | 3 |
| 합계 | 26 | 193 | 26 | 37 | 16 |

## 3. ERD

![전체 ERD](JPOP_ARCHIVE_ERD.svg)

- 화살표: 자식 FK → 부모 PK. 실선은 NOT NULL, 점선은 NULL 허용.
- 관계는 부모 1 : 자식 0..N이며, NULL 허용 FK는 자식에서 부모 0..1이다.
- 상세 Mermaid 원본: `JPOP_ARCHIVE_ERD.mmd` (전체 컬럼 포함). Mermaid에서 실선(`--`)은 식별 관계(FK가 자식 PK의 일부), 점선(`..`)은 비식별 관계이며, 부모 필수 여부는 `||`(1) 또는 `o|`(0..1) 기호로 표시한다.
- 복합 UNIQUE는 아래 5절에서 별도로 정의한다.

## 4. 물리 테이블 명세

표기: PK = 기본키, FK = 외래키, UK = 단일 UNIQUE, AI = AUTO_INCREMENT. 복합 PK는 명시된 컬럼 조합 전체가 기본키이다. `—`는 별도 설정 없음.

### 4.1 회원

#### members (회원)

| 컬럼 | 데이터 타입 | NULL 여부 | 키 / AI | DEFAULT | 참조 대상 | ON DELETE |
|---|---|---|---|---|---|---|
| `id` | BIGINT | NOT NULL | PK, AI | — | — | — |
| `email` | VARCHAR(255) | NOT NULL | UK | — | — | — |
| `nickname` | VARCHAR(20) | NOT NULL | UK | — | — | — |
| `password_hash` | VARCHAR(255) | NOT NULL | — | — | — | — |
| `profile_image_url` | VARCHAR(2048) | NULL | — | — | — | — |
| `role` | VARCHAR(20) | NOT NULL | — | — | — | — |
| `status` | VARCHAR(20) | NOT NULL | — | — | — | — |
| `email_verified` | BOOLEAN | NOT NULL | — | — | — | — |
| `created_at` | DATETIME | NOT NULL | — | — | — | — |

#### email_verification_tokens (이메일 인증)

| 컬럼 | 데이터 타입 | NULL 여부 | 키 / AI | DEFAULT | 참조 대상 | ON DELETE |
|---|---|---|---|---|---|---|
| `id` | BIGINT | NOT NULL | PK, AI | — | — | — |
| `member_id` | BIGINT | NOT NULL | FK | — | `members.id` | CASCADE |
| `token_hash` | VARCHAR(64) | NOT NULL | UK | — | — | — |
| `expires_at` | DATETIME | NOT NULL | — | — | — | — |
| `used` | BOOLEAN | NOT NULL | — | — | — | — |
| `invalidated` | BOOLEAN | NOT NULL | — | — | — | — |
| `failed_attempts` | INT | NOT NULL | — | 0 | — | — |
| `created_at` | DATETIME | NOT NULL | — | — | — | — |

#### favorites (즐겨찾기)

| 컬럼 | 데이터 타입 | NULL 여부 | 키 / AI | DEFAULT | 참조 대상 | ON DELETE |
|---|---|---|---|---|---|---|
| `member_id` | BIGINT | NOT NULL | 복합 PK, FK | — | `members.id` | CASCADE |
| `artist_id` | CHAR(36) | NOT NULL | 복합 PK, FK | — | `artists.artist_id` | RESTRICT |
| `notify_enabled` | BOOLEAN | NOT NULL | — | TRUE | — | — |
| `created_at` | DATETIME | NOT NULL | — | — | — | — |

복합 PK: `(member_id, artist_id)`

#### notifications (알림)

| 컬럼 | 데이터 타입 | NULL 여부 | 키 / AI | DEFAULT | 참조 대상 | ON DELETE |
|---|---|---|---|---|---|---|
| `notification_id` | INT | NOT NULL | PK, AI | — | — | — |
| `member_id` | BIGINT | NOT NULL | FK | — | `members.id` | CASCADE |
| `notification_type` | VARCHAR(30) | NOT NULL | — | — | — | — |
| `content` | TEXT | NOT NULL | — | — | — | — |
| `concert_id` | INT | NULL | FK | — | `concerts.concert_id` | SET NULL |
| `ticket_sale_id` | INT | NULL | FK | — | `ticket_sales.ticket_sale_id` | SET NULL |
| `review_id` | INT | NULL | FK | — | `reviews.review_id` | SET NULL |
| `dedupe_key` | VARCHAR(255) | NOT NULL | — | — | — | — |
| `is_read` | BOOLEAN | NOT NULL | — | FALSE | — | — |
| `created_at` | DATETIME | NOT NULL | — | — | — | — |

복합 UNIQUE: `(member_id, dedupe_key)`

### 4.2 음악

#### artists (아티스트)

| 컬럼 | 데이터 타입 | NULL 여부 | 키 / AI | DEFAULT | 참조 대상 | ON DELETE |
|---|---|---|---|---|---|---|
| `artist_id` | CHAR(36) | NOT NULL | PK | — | — | — |
| `name` | VARCHAR(255) | NOT NULL | — | — | — | — |
| `korean_name` | VARCHAR(255) | NULL | — | — | — | — |
| `aliases` | JSON | NULL | — | — | — | — |
| `country` | CHAR(2) | NULL | — | — | — | — |
| `begin_date` | VARCHAR(10) | NULL | — | — | — | — |
| `artist_type` | VARCHAR(20) | NULL | — | — | — | — |
| `disambiguation` | VARCHAR(255) | NULL | — | — | — | — |
| `image_url` | TEXT | NULL | — | — | — | — |

#### albums (앨범)

| 컬럼 | 데이터 타입 | NULL 여부 | 키 / AI | DEFAULT | 참조 대상 | ON DELETE |
|---|---|---|---|---|---|---|
| `album_id` | CHAR(36) | NOT NULL | PK | — | — | — |
| `name` | VARCHAR(255) | NOT NULL | — | — | — | — |
| `first_release_date` | VARCHAR(10) | NULL | — | — | — | — |
| `album_type` | VARCHAR(30) | NULL | — | — | — | — |
| `image_url` | TEXT | NULL | — | — | — | — |
| `artist_credits` | JSON | NOT NULL | — | — | — | — |

#### songs (곡)

| 컬럼 | 데이터 타입 | NULL 여부 | 키 / AI | DEFAULT | 참조 대상 | ON DELETE |
|---|---|---|---|---|---|---|
| `song_id` | CHAR(36) | NOT NULL | PK | — | — | — |
| `name` | VARCHAR(255) | NOT NULL | — | — | — | — |
| `korean_name` | VARCHAR(255) | NULL | — | — | — | — |
| `duration_ms` | INT | NULL | — | — | — | — |
| `first_release_date` | VARCHAR(10) | NULL | — | — | — | — |
| `image_url` | TEXT | NULL | — | — | — | — |
| `image_source_url` | TEXT | NULL | — | — | — | — |
| `artist_credits` | JSON | NOT NULL | — | — | — | — |

#### album_releases (개별 발매판)

| 컬럼 | 데이터 타입 | NULL 여부 | 키 / AI | DEFAULT | 참조 대상 | ON DELETE |
|---|---|---|---|---|---|---|
| `release_id` | CHAR(36) | NOT NULL | PK | — | — | — |
| `album_id` | CHAR(36) | NOT NULL | FK | — | `albums.album_id` | RESTRICT |
| `release_date` | VARCHAR(10) | NULL | — | — | — | — |
| `release_country` | CHAR(2) | NULL | — | — | — | — |
| `media_info` | JSON | NULL | — | — | — | — |

#### album_tracks (앨범 수록곡)

| 컬럼 | 데이터 타입 | NULL 여부 | 키 / AI | DEFAULT | 참조 대상 | ON DELETE |
|---|---|---|---|---|---|---|
| `track_id` | CHAR(36) | NOT NULL | PK | — | — | — |
| `release_id` | CHAR(36) | NOT NULL | FK | — | `album_releases.release_id` | RESTRICT |
| `song_id` | CHAR(36) | NULL | FK | — | `songs.song_id` | RESTRICT |
| `title` | VARCHAR(255) | NOT NULL | — | — | — | — |
| `disc_no` | INT | NOT NULL | — | — | — | — |
| `track_position` | INT | NOT NULL | — | — | — | — |
| `track_number` | VARCHAR(20) | NOT NULL | — | — | — | — |
| `duration_ms` | INT | NULL | — | — | — | — |

#### search_assist_names (검색 보조 데이터)

| 컬럼 | 데이터 타입 | NULL 여부 | 키 / AI | DEFAULT | 참조 대상 | ON DELETE |
|---|---|---|---|---|---|---|
| `search_id` | INT | NOT NULL | PK, AI | — | — | — |
| `target_type` | VARCHAR(10) | NOT NULL | — | — | — | — |
| `original_name` | VARCHAR(255) | NOT NULL | — | — | — | — |
| `korean_name` | VARCHAR(255) | NULL | — | — | — | — |
| `search_name` | VARCHAR(255) | NOT NULL | — | — | — | — |
| `alias_name` | VARCHAR(255) | NULL | — | — | — | — |
| `related_artist_name` | VARCHAR(255) | NULL | — | — | — | — |

### 4.3 공연 및 예매

#### concerts (공연)

| 컬럼 | 데이터 타입 | NULL 여부 | 키 / AI | DEFAULT | 참조 대상 | ON DELETE |
|---|---|---|---|---|---|---|
| `concert_id` | INT | NOT NULL | PK, AI | — | — | — |
| `name` | VARCHAR(255) | NULL | — | — | — | — |
| `subtitle` | VARCHAR(255) | NULL | — | — | — | — |
| `tour_name` | VARCHAR(255) | NULL | — | — | — | — |
| `period_start` | DATE | NULL | — | — | — | — |
| `period_end` | DATE | NULL | — | — | — | — |
| `venue_name` | VARCHAR(255) | NULL | — | — | — | — |
| `venue_address` | VARCHAR(500) | NULL | — | — | — | — |
| `region` | VARCHAR(100) | NULL | — | — | — | — |
| `image_url` | TEXT | NULL | — | — | — | — |
| `organizer` | VARCHAR(255) | NULL | — | — | — | — |
| `status` | VARCHAR(20) | NOT NULL | — | — | — | — |
| `protected_fields` | JSON | NOT NULL | — | — | — | — |

#### concert_artists (공연 출연 아티스트)

| 컬럼 | 데이터 타입 | NULL 여부 | 키 / AI | DEFAULT | 참조 대상 | ON DELETE |
|---|---|---|---|---|---|---|
| `concert_artist_id` | INT | NOT NULL | PK, AI | — | — | — |
| `concert_id` | INT | NOT NULL | FK | — | `concerts.concert_id` | RESTRICT |
| `artist_id` | CHAR(36) | NULL | FK | — | `artists.artist_id` | RESTRICT |
| `artist_name` | VARCHAR(255) | NULL | — | — | — | — |
| `link_status` | VARCHAR(20) | NOT NULL | — | — | — | — |

#### concert_sessions (공연 회차)

| 컬럼 | 데이터 타입 | NULL 여부 | 키 / AI | DEFAULT | 참조 대상 | ON DELETE |
|---|---|---|---|---|---|---|
| `session_id` | INT | NOT NULL | PK, AI | — | — | — |
| `concert_id` | INT | NOT NULL | FK | — | `concerts.concert_id` | RESTRICT |
| `concert_date` | DATE | NOT NULL | — | — | — | — |
| `start_time` | TIME | NULL | — | — | — | — |
| `end_at` | DATETIME | NULL | — | — | — | — |
| `venue_name` | VARCHAR(255) | NULL | — | — | — | — |
| `region` | VARCHAR(100) | NULL | — | — | — | — |
| `country` | CHAR(2) | NULL | — | — | — | — |
| `external_venue_id` | VARCHAR(100) | NULL | — | — | — | — |
| `status` | VARCHAR(20) | NOT NULL | — | — | — | — |
| `protected_fields` | JSON | NOT NULL | — | — | — | — |

#### concert_sources (공연 정보 출처)

| 컬럼 | 데이터 타입 | NULL 여부 | 키 / AI | DEFAULT | 참조 대상 | ON DELETE |
|---|---|---|---|---|---|---|
| `source_id` | INT | NOT NULL | PK, AI | — | — | — |
| `concert_id` | INT | NOT NULL | FK | — | `concerts.concert_id` | RESTRICT |
| `source_name` | VARCHAR(50) | NOT NULL | — | — | — | — |
| `external_notice_id` | VARCHAR(100) | NULL | — | — | — | — |
| `external_product_id` | VARCHAR(100) | NULL | — | — | — | — |
| `original_url` | TEXT | NOT NULL | — | — | — | — |
| `first_collected_at` | DATETIME | NOT NULL | — | — | — | — |
| `last_collected_at` | DATETIME | NOT NULL | — | — | — | — |

#### ticket_sales (예매)

| 컬럼 | 데이터 타입 | NULL 여부 | 키 / AI | DEFAULT | 참조 대상 | ON DELETE |
|---|---|---|---|---|---|---|
| `ticket_sale_id` | INT | NOT NULL | PK, AI | — | — | — |
| `concert_id` | INT | NOT NULL | FK | — | `concerts.concert_id` | RESTRICT |
| `session_id` | INT | NULL | FK | — | `concert_sessions.session_id` | RESTRICT |
| `sale_type` | VARCHAR(20) | NULL | — | — | — | — |
| `start_at` | DATETIME | NULL | — | — | — | — |
| `end_at` | DATETIME | NULL | — | — | — | — |
| `vendor` | VARCHAR(100) | NULL | — | — | — | — |
| `sale_url` | TEXT | NULL | — | — | — | — |
| `conditions` | TEXT | NULL | — | — | — | — |
| `status` | VARCHAR(20) | NOT NULL | — | — | — | — |
| `prices` | JSON | NULL | — | — | — | — |
| `protected_fields` | JSON | NOT NULL | — | — | — | — |

#### setlists (세트리스트)

| 컬럼 | 데이터 타입 | NULL 여부 | 키 / AI | DEFAULT | 참조 대상 | ON DELETE |
|---|---|---|---|---|---|---|
| `setlist_id` | VARCHAR(100) | NOT NULL | PK | — | — | — |
| `session_id` | INT | NOT NULL | FK | — | `concert_sessions.session_id` | RESTRICT |
| `artist_id` | CHAR(36) | NOT NULL | FK | — | `artists.artist_id` | RESTRICT |
| `version_id` | VARCHAR(100) | NOT NULL | — | — | — | — |
| `last_updated_at` | DATETIME | NULL | — | — | — | — |
| `source_url` | TEXT | NOT NULL | — | — | — | — |
| `sections` | JSON | NOT NULL | — | — | — | — |

#### setlist_tracks (세트리스트 연주곡)

| 컬럼 | 데이터 타입 | NULL 여부 | 키 / AI | DEFAULT | 참조 대상 | ON DELETE |
|---|---|---|---|---|---|---|
| `setlist_track_id` | INT | NOT NULL | PK, AI | — | — | — |
| `setlist_id` | VARCHAR(100) | NOT NULL | FK | — | `setlists.setlist_id` | RESTRICT |
| `section_order` | INT | NOT NULL | — | — | — | — |
| `play_order` | INT | NOT NULL | — | — | — | — |
| `original_title` | VARCHAR(255) | NOT NULL | — | — | — | — |
| `song_id` | CHAR(36) | NULL | FK | — | `songs.song_id` | RESTRICT |
| `matching_artist_id` | CHAR(36) | NULL | FK | — | `artists.artist_id` | RESTRICT |
| `original_artist` | VARCHAR(255) | NULL | — | — | — | — |
| `collaborators` | JSON | NULL | — | — | — | — |
| `extra_info` | TEXT | NULL | — | — | — | — |

### 4.4 사용자 기록

#### reviews (공연 후기 및 음악 감상)

| 컬럼 | 데이터 타입 | NULL 여부 | 키 / AI | DEFAULT | 참조 대상 | ON DELETE |
|---|---|---|---|---|---|---|
| `review_id` | INT | NOT NULL | PK, AI | — | — | — |
| `member_id` | BIGINT | NOT NULL | FK | — | `members.id` | CASCADE |
| `review_type` | VARCHAR(10) | NOT NULL | — | — | — | — |
| `album_id` | CHAR(36) | NULL | FK | — | `albums.album_id` | RESTRICT |
| `release_id` | CHAR(36) | NULL | FK | — | `album_releases.release_id` | RESTRICT |
| `song_id` | CHAR(36) | NULL | FK | — | `songs.song_id` | RESTRICT |
| `title` | VARCHAR(255) | NOT NULL | — | — | — | — |
| `body_json` | JSON | NOT NULL | — | — | — | — |
| `is_public` | BOOLEAN | NOT NULL | — | FALSE | — | — |
| `created_at` | DATETIME | NOT NULL | — | — | — | — |
| `updated_at` | DATETIME | NOT NULL | — | — | — | — |

#### review_sessions (후기별 공연 회차)

| 컬럼 | 데이터 타입 | NULL 여부 | 키 / AI | DEFAULT | 참조 대상 | ON DELETE |
|---|---|---|---|---|---|---|
| `review_id` | INT | NOT NULL | 복합 PK, FK | — | `reviews.review_id` | CASCADE |
| `session_id` | INT | NOT NULL | 복합 PK, FK | — | `concert_sessions.session_id` | RESTRICT |

복합 PK: `(review_id, session_id)`

#### review_song_reviews (곡별 감상)

| 컬럼 | 데이터 타입 | NULL 여부 | 키 / AI | DEFAULT | 참조 대상 | ON DELETE |
|---|---|---|---|---|---|---|
| `review_id` | INT | NOT NULL | 복합 PK, FK | — | `reviews.review_id` | CASCADE |
| `block_id` | VARCHAR(100) | NOT NULL | 복합 PK | — | — | — |
| `song_id` | CHAR(36) | NULL | FK | — | `songs.song_id` | RESTRICT |
| `setlist_track_id` | INT | NULL | FK | — | `setlist_tracks.setlist_track_id` | RESTRICT |
| `track_id` | CHAR(36) | NULL | FK | — | `album_tracks.track_id` | RESTRICT |
| `content` | TEXT | NOT NULL | — | — | — | — |

복합 PK: `(review_id, block_id)`

복합 UNIQUE: `(review_id, setlist_track_id)`
복합 UNIQUE: `(review_id, track_id)`

#### review_photos (첨부 사진)

| 컬럼 | 데이터 타입 | NULL 여부 | 키 / AI | DEFAULT | 참조 대상 | ON DELETE |
|---|---|---|---|---|---|---|
| `photo_id` | INT | NOT NULL | PK, AI | — | — | — |
| `review_id` | INT | NOT NULL | FK | — | `reviews.review_id` | CASCADE |
| `object_key` | VARCHAR(1024) | NOT NULL | — | — | — | — |

#### comments (댓글)

| 컬럼 | 데이터 타입 | NULL 여부 | 키 / AI | DEFAULT | 참조 대상 | ON DELETE |
|---|---|---|---|---|---|---|
| `comment_id` | INT | NOT NULL | PK, AI | — | — | — |
| `review_id` | INT | NOT NULL | FK | — | `reviews.review_id` | CASCADE |
| `member_id` | BIGINT | NOT NULL | FK | — | `members.id` | CASCADE |
| `content` | VARCHAR(500) | NOT NULL | — | — | — | — |
| `created_at` | DATETIME | NOT NULL | — | — | — | — |
| `updated_at` | DATETIME | NOT NULL | — | — | — | — |

#### review_likes (좋아요)

| 컬럼 | 데이터 타입 | NULL 여부 | 키 / AI | DEFAULT | 참조 대상 | ON DELETE |
|---|---|---|---|---|---|---|
| `review_id` | INT | NOT NULL | 복합 PK, FK | — | `reviews.review_id` | CASCADE |
| `member_id` | BIGINT | NOT NULL | 복합 PK, FK | — | `members.id` | CASCADE |
| `created_at` | DATETIME | NOT NULL | — | — | — | — |

복합 PK: `(review_id, member_id)`

### 4.5 관리자 및 운영

#### admin_actions (관리자 작업 이력)

| 컬럼 | 데이터 타입 | NULL 여부 | 키 / AI | DEFAULT | 참조 대상 | ON DELETE |
|---|---|---|---|---|---|---|
| `action_id` | INT | NOT NULL | PK, AI | — | — | — |
| `admin_id` | BIGINT | NULL | FK | — | `members.id` | SET NULL |
| `action_type` | VARCHAR(50) | NOT NULL | — | — | — | — |
| `target_type` | VARCHAR(50) | NOT NULL | — | — | — | — |
| `target_id` | VARCHAR(100) | NOT NULL | — | — | — | — |
| `action_summary` | TEXT | NOT NULL | — | — | — | — |
| `created_at` | DATETIME | NOT NULL | — | — | — | — |

- 관리자 계정 삭제 시 작업 이력은 유지하며 `admin_id`만 NULL로 변경한다. 이 경우 기존 작업 수행자의 회원 ID는 보존되지 않는다.

#### api_call_logs (API 이용 이력)

| 컬럼 | 데이터 타입 | NULL 여부 | 키 / AI | DEFAULT | 참조 대상 | ON DELETE |
|---|---|---|---|---|---|---|
| `api_log_id` | INT | NOT NULL | PK, AI | — | — | — |
| `api_name` | VARCHAR(50) | NOT NULL | — | — | — | — |
| `called_at` | DATETIME | NOT NULL | — | — | — | — |
| `success` | BOOLEAN | NOT NULL | — | — | — | — |

#### collection_logs (자동·수동 수집 이력)

| 컬럼 | 데이터 타입 | NULL 여부 | 키 / AI | DEFAULT | 참조 대상 | ON DELETE |
|---|---|---|---|---|---|---|
| `collection_id` | INT | NOT NULL | PK, AI | — | — | — |
| `source_name` | VARCHAR(50) | NOT NULL | — | — | — | — |
| `collection_target` | VARCHAR(100) | NOT NULL | — | — | — | — |
| `run_type` | VARCHAR(10) | NOT NULL | — | — | — | — |
| `started_at` | DATETIME | NOT NULL | — | — | — | — |
| `ended_at` | DATETIME | NULL | — | — | — | — |
| `collected_count` | INT | NOT NULL | — | — | — | — |
| `inserted_count` | INT | NOT NULL | — | — | — | — |
| `updated_count` | INT | NOT NULL | — | — | — | — |
| `result` | VARCHAR(20) | NOT NULL | — | — | — | — |
| `error_summary` | TEXT | NULL | — | — | — | — |

## 5. UNIQUE 및 DEFAULT 설정

### 5.1 UNIQUE (6개)

| 번호 | 테이블 | 컬럼/조합 | 설정 이유 |
|---|---|---|---|
| 01 | members | email | 이메일 중복 가입 방지 |
| 02 | members | nickname | 닉네임 중복 방지 |
| 03 | email_verification_tokens | token_hash | 인증 토큰 중복 방지 |
| 04 | notifications | (member_id, dedupe_key) | 동일 회원 중복 알림 방지 |
| 05 | review_song_reviews | (review_id, setlist_track_id) | 동일 후기 내 연주 항목 중복 방지 |
| 06 | review_song_reviews | (review_id, track_id) | 동일 앨범 감상 내 수록곡 중복 방지 |

MySQL 복합 UNIQUE는 NULL이 포함된 조합의 중복을 허용하므로, 곡별 감상에는 기록 유형에 적합한 연주 항목 또는 수록곡 참조값을 백엔드에서 반드시 지정한다.

### 5.2 DEFAULT (4개)

| 번호 | 테이블 | 컬럼 | DEFAULT | 설정 이유 |
|---|---|---|---|---|
| 01 | email_verification_tokens | failed_attempts | 0 | 최초 인증 실패 횟수 0회 |
| 02 | favorites | notify_enabled | TRUE | 알림 기본 활성화 |
| 03 | notifications | is_read | FALSE | 최초 읽지 않은 상태 |
| 04 | reviews | is_public | FALSE | 기본 비공개 |

회원 및 이메일 인증의 나머지 초기값은 기존 Java 구현을 유지한다. 회원 role=USER, status=ACTIVE, email_verified=false; 인증 used=false, invalidated=false, failed_attempts=0.

## 6. FK 참조 관계 및 삭제 규칙

| FK | 자식 테이블.컬럼 | 부모 테이블.컬럼 | 삭제 규칙 |
|---|---|---|---|
| 01 | `email_verification_tokens.member_id` | `members.id` | CASCADE |
| 02 | `favorites.member_id` | `members.id` | CASCADE |
| 03 | `favorites.artist_id` | `artists.artist_id` | RESTRICT |
| 04 | `notifications.member_id` | `members.id` | CASCADE |
| 05 | `notifications.concert_id` | `concerts.concert_id` | SET NULL |
| 06 | `notifications.ticket_sale_id` | `ticket_sales.ticket_sale_id` | SET NULL |
| 07 | `notifications.review_id` | `reviews.review_id` | SET NULL |
| 08 | `album_releases.album_id` | `albums.album_id` | RESTRICT |
| 09 | `album_tracks.release_id` | `album_releases.release_id` | RESTRICT |
| 10 | `album_tracks.song_id` | `songs.song_id` | RESTRICT |
| 11 | `concert_artists.concert_id` | `concerts.concert_id` | RESTRICT |
| 12 | `concert_artists.artist_id` | `artists.artist_id` | RESTRICT |
| 13 | `concert_sessions.concert_id` | `concerts.concert_id` | RESTRICT |
| 14 | `concert_sources.concert_id` | `concerts.concert_id` | RESTRICT |
| 15 | `ticket_sales.concert_id` | `concerts.concert_id` | RESTRICT |
| 16 | `ticket_sales.session_id` | `concert_sessions.session_id` | RESTRICT |
| 17 | `setlists.session_id` | `concert_sessions.session_id` | RESTRICT |
| 18 | `setlists.artist_id` | `artists.artist_id` | RESTRICT |
| 19 | `setlist_tracks.setlist_id` | `setlists.setlist_id` | RESTRICT |
| 20 | `setlist_tracks.song_id` | `songs.song_id` | RESTRICT |
| 21 | `setlist_tracks.matching_artist_id` | `artists.artist_id` | RESTRICT |
| 22 | `reviews.member_id` | `members.id` | CASCADE |
| 23 | `reviews.album_id` | `albums.album_id` | RESTRICT |
| 24 | `reviews.release_id` | `album_releases.release_id` | RESTRICT |
| 25 | `reviews.song_id` | `songs.song_id` | RESTRICT |
| 26 | `review_sessions.review_id` | `reviews.review_id` | CASCADE |
| 27 | `review_sessions.session_id` | `concert_sessions.session_id` | RESTRICT |
| 28 | `review_song_reviews.review_id` | `reviews.review_id` | CASCADE |
| 29 | `review_song_reviews.song_id` | `songs.song_id` | RESTRICT |
| 30 | `review_song_reviews.setlist_track_id` | `setlist_tracks.setlist_track_id` | RESTRICT |
| 31 | `review_song_reviews.track_id` | `album_tracks.track_id` | RESTRICT |
| 32 | `review_photos.review_id` | `reviews.review_id` | CASCADE |
| 33 | `comments.review_id` | `reviews.review_id` | CASCADE |
| 34 | `comments.member_id` | `members.id` | CASCADE |
| 35 | `review_likes.review_id` | `reviews.review_id` | CASCADE |
| 36 | `review_likes.member_id` | `members.id` | CASCADE |
| 37 | `admin_actions.admin_id` | `members.id` | SET NULL |

- CASCADE: 회원 탈퇴 시 개인 데이터, 후기 삭제 시 하위 데이터 삭제.
- SET NULL: 알림 대상 삭제 시 알림 유지. 관리자 계정 삭제 시 작업 이력 유지(수행자 ID 상실).
- RESTRICT: 참조 중인 공통 음악·공연 원본 및 관련 사용자 기록 보호.
- 이용 정지는 회원 삭제가 아니며 기존 공개 기록을 유지한다.
- 프로필 및 첨부 사진의 실제 R2 파일 삭제는 백엔드에서 별도 처리한다.

## 7. CHECK 및 INDEX

- CHECK: 현재 미적용. 백엔드 유효성 검증을 수행하고 구현·테스트 후 필요한 조건 추가.
- INDEX: PK/UNIQUE 및 InnoDB FK에 필요한 기본 인덱스를 활용. 추가 인덱스는 성능 테스트 후 검토.

## 8. 저장 및 검증 정책

- 단순 검색·조회 결과는 캐시로 관리하고 영구 저장하지 않는다. 즐겨찾기/사용자 기록과 연계되는 음악 정보 및 수집 공연 정보는 요건정의서의 저장 기준에 따라 저장한다.
- 공연 후기 저장 시 선택 회차의 전체 세트리스트와 관련 음악 정보를 저장하며 기존 저장 세트리스트는 자동 덮어쓰지 않는다. 앨범 감상 저장 시 관련 앨범·발매판·확보한 수록곡을 저장한다.
- 곡 매칭 실패 시 곡 식별자 NULL 허용, 연주 항목/수록곡과 감상 연결 유지.
- 한 후기의 여러 회차는 동일 공연에 속해야 하며, 예매의 session_id와 concert_id, 후기의 release_id와 album_id, 곡별 감상과 상위 후기 대상의 일치 여부는 백엔드에서 검증한다.
- 알림 삭제 대상 안내, 공개 여부/권한, 관리자 권한, 사진 최대 10장/장당 5MB, Tiptap 본문과 곡별 감상 동기화는 백엔드에서 처리한다.
- 공연 중복 수집 방지는 출처·상품·공지 ID 및 공연/회차 비교를 통해 처리하며, 실제 출처 구조 확인 후 DB UNIQUE 추가 여부를 검토한다.

## 9. 미확정 사항 및 구현 차이

| 항목 | 내용 |
|---|---|
| 이메일 인증 | 요건정의서는 일회용 인증 링크, 담당자 공유 구현 명세는 숫자 6자리 인증번호. 기존 테이블 및 Java 초기값 유지; 요건 문서 정합화 필요 |
| 기존 schema.sql | AI 2개 및 단일 UNIQUE 3개, DEFAULT 1개만 적용; FK/ON DELETE 미적용. 본 설계서는 AI 16개, FK 37개, UNIQUE 6개, DEFAULT 4개 기준 |
| 테스트 | MySQL 실행 및 FK/삭제/중복/기본값/회원 인증 통합 테스트 미실시 |

## 10. 참조 자료

- [J-POP ARCHIVE 요건정의서 공유용](https://docs.google.com/document/d/10hnFQN6JCPXIqfQuFN8zH5jp7c34upDdSKkTk_t7NKQ/edit) (최근 수정 2026-12-10 UTC)

- [2조 WBS](https://docs.google.com/spreadsheets/d/13hAkeJ5vcMq9MR9VLslVTtDud2oEcH9OZxP3-nLDZsc/edit) — 1.3.1 및 1.4.3 진행 중

- [schema.sql](https://github.com/nanav1/k-move-final/blob/feature/1.3.1-db-design/JPOP_ARCHIVE_DB/schema.sql) (blob SHA `a06ac422413619ceffbea4d41e2fa7f10bc67992`)

- [FK_삭제_정책.md](https://github.com/nanav1/k-move-final/tree/feature/1.3.1-db-design/JPOP_ARCHIVE_DB) 및 대화에서 확정한 설계 변경 사항

- 최종 DB 설계 이미지 (`DB설계.png`)

본 문서는 설계 기준의 최종 정리본이며, 저장소 반영 및 실제 DB 실행 검증은 아직 수행하지 않았다.
