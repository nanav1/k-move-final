-- J-POP ARCHIVE: DB 구조 검수 SQL
-- 실행 전 대상 데이터베이스를 선택하세요.

-- 1. 현재 데이터베이스 확인
SELECT DATABASE();

-- 2. 전체 테이블 확인
SHOW TABLES;

-- 3. 전체 테이블 및 컬럼 수 확인 (예상: 26개 / 193개)
SELECT COUNT(DISTINCT TABLE_NAME) AS table_count,
       COUNT(*) AS column_count
FROM information_schema.columns
WHERE table_schema = DATABASE();

-- 4. 테이블별 컬럼 수 확인
SELECT TABLE_NAME, COUNT(*) AS column_count
FROM information_schema.columns
WHERE table_schema = DATABASE()
GROUP BY TABLE_NAME;

-- 5. 컬럼 및 제약조건 확인
SELECT TABLE_NAME,
       COLUMN_NAME,
       COLUMN_TYPE,
       IS_NULLABLE,
       COLUMN_KEY,
       COLUMN_DEFAULT,
       EXTRA
FROM information_schema.columns
WHERE table_schema = DATABASE()
ORDER BY TABLE_NAME, ORDINAL_POSITION;
