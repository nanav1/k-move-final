-- 기존 공연의 빈 JSON 객체를 배열로 변환
UPDATE concerts
SET protected_fields = JSON_ARRAY()
WHERE JSON_TYPE(protected_fields) = 'OBJECT'
  AND JSON_LENGTH(protected_fields) = 0;


-- 기존 공연 회차의 빈 JSON 객체를 배열로 변환
UPDATE concert_sessions
SET protected_fields = JSON_ARRAY()
WHERE JSON_TYPE(protected_fields) = 'OBJECT'
  AND JSON_LENGTH(protected_fields) = 0;