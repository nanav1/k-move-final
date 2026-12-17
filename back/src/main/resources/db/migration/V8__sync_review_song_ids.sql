-- 세트리스트 곡의 Recording MBID를
-- 기존 곡별 감상 데이터에 동기화

UPDATE review_song_reviews rsr

    JOIN setlist_tracks st
ON rsr.setlist_track_id = st.setlist_track_id

    SET rsr.song_id = st.song_id

WHERE rsr.song_id IS NULL

  AND st.song_id IS NOT NULL;