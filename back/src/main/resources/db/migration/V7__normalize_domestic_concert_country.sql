-- 국내 예매처에서 수집한 기존 공연 국가 코드 보정

UPDATE concert_sessions cs
SET cs.country = 'KR'

WHERE cs.country IS NULL

  AND EXISTS (
    SELECT 1
    FROM concert_sources src

    WHERE src.concert_id = cs.concert_id

      AND src.source_name IN (
                              'MELON',
                              'TICKETLINK',
                              'NOL'
        )
);