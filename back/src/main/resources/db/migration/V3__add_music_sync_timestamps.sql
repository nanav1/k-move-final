-- J-POP ARCHIVE: 음악 데이터 갱신 시각 추가
-- 기존 데이터는 미갱신 상태(NULL)로 유지

-- 아티스트 기본 정보 및 프로필 이미지 갱신 시각
ALTER TABLE artists
    ADD COLUMN synced_at DATETIME NULL,
    ADD COLUMN image_synced_at DATETIME NULL;

-- 앨범 정보 갱신 시각
ALTER TABLE albums
    ADD COLUMN synced_at DATETIME NULL;

-- 곡 정보 갱신 시각
ALTER TABLE songs
    ADD COLUMN synced_at DATETIME NULL;

-- 발매판 및 수록곡 갱신 시각
ALTER TABLE album_releases
    ADD COLUMN synced_at DATETIME NULL;
