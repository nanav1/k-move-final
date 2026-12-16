-- 앨범 대표 발매판 MBID 저장
ALTER TABLE albums
    ADD COLUMN representative_release_id CHAR(36) NULL;
