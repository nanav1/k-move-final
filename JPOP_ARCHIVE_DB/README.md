# J-POP ARCHIVE — DB 설계 및 검증

- 작업: WBS 1.3.1 데이터베이스 설계
- 로컬 검증일: 2026-12-13
- DBMS: **MySQL 9.5.0**
- 실행 도구: MySQL Workbench
- 스토리지 엔진: InnoDB / 문자 인코딩: utf8mb4

## 1. 파일 구성

| 파일 | 역할 |
|---|---|
| [DB설계.png](DB설계.png) | 물리 DB 설계 이미지 |
| [ERD.png](ERD.png) | 테이블 관계도 |
| [DB설계서.md](DB설계서.md) | 컬럼, 키 및 제약조건 명세 |
| [schema.sql](schema.sql) | 테이블 생성 및 FK 설정 |
| [verify.sql](verify.sql) | DB 구조 검증 |
| [select_queries.sql](select_queries.sql) | 화면별 조회 SQL Q01~Q52 (SELECT 70개) |
| `query_test_seed.sql` | 로컬 조회 검증용 가데이터 삽입 |
| `query_test_run.sql` | 가데이터 기반 자동 조회 검증 95개 |
| `query_test_details.sql` | 상세 조회 결과 확인 |

테스트 파일 3개는 함께 보관하면 검증을 재현할 수 있다.

## 2. DB 구조 생성 및 검증

MySQL Workbench에서 **로컬 MySQL**에 접속하고 새 테스트 DB를 생성한다. 이미 존재하는 DB에는 생성 SQL을 다시 실행하지 않는다.

```sql
SELECT VERSION();
CREATE DATABASE jpop_archive_final_test DEFAULT CHARACTER SET utf8mb4;
USE jpop_archive_final_test;
SELECT DATABASE();
SHOW TABLES;
```

1. 빈 테스트 DB에서 `schema.sql` 전체 실행 (CREATE TABLE → ALTER TABLE).
2. 같은 DB에서 `verify.sql` 전체 실행.
3. SUMMARY의 TOTAL이 PASS이고 개수·세부 구조 불일치가 모두 0인지 확인.

## 3. 가데이터 삽입 및 조회 검증

별도의 빈 로컬 DB를 생성한다.

```sql
CREATE DATABASE jpop_archive_query_test DEFAULT CHARACTER SET utf8mb4;
USE jpop_archive_query_test;
```

1. `schema.sql` 전체 실행.
2. `query_test_seed.sql` 전체를 한 번 실행. 26개 테이블에 가데이터가 삽입되며 회원 5명, 공연 8개, 개인 기록 8개가 조회되는지 확인한다.
3. 오류가 없는 경우 같은 연결에서 `COMMIT;` 실행. 오류가 있으면 COMMIT하지 말고 `ROLLBACK;` 후 원인을 확인한다.
4. `query_test_run.sql` 전체 실행. 95개 PASS, 미실행 0개, 실패 0개를 확인한다.
5. `select_queries.sql` 또는 `query_test_details.sql`의 SET문과 SELECT문을 함께 선택하여 화면별 반환값과 정렬을 확인한다. Workbench 결과 탭 제한을 고려하여 10개 이하씩 실행한다.

가데이터와 조회 테스트 파일은 `jpop_archive_query_test` 전용이다. 상대 날짜 조건이 있으므로 삽입 당일 검증을 권장한다. 가상 이메일, 비밀번호, 음악 ID, 이미지 URL은 실제 서비스용이 아니다. 운영 DB 및 RDS에는 삽입하지 않는다.

### 시나리오 검증 범위

| 구분 | 확인할 내용 |
|---|---|
| 메인·마이페이지 | 즐겨찾기 우선, 예정 일정, 취소 공연 제외 |
| 음악 탐색 | 아티스트·앨범·곡 검색 및 상세, 수록곡 |
| 공연 | 공연 및 예매 일정, 종료 회차, 세트리스트 |
| 후기·감상 | 본인/타인, 공개/비공개 기록, 곡별 감상, 첨부 사진 |
| 개인 기록·소통 | 활동 통계, 댓글, 좋아요, 즐겨찾기 |
| 알림 | 읽음/안 읽음 및 관련 정보 조회 |
| 관리자 | 회원·공개 기록·공연, 미연계 공연, API·수집·작업 이력 |

## 4. 로컬 검증 결과

| 검증 항목 | 결과 |
|---|---|
| 테이블 / 컬럼 | 26 / 193, PASS |
| 단일 / 복합 PK | 22 / 4, PASS |
| AUTO_INCREMENT | 16, PASS |
| FK | 37, PASS |
| CASCADE / SET NULL / RESTRICT | 11 / 4 / 22, PASS |
| 단일 / 복합 UNIQUE | 3 / 3, PASS |
| 명시적 DEFAULT | 4, PASS |
| CHECK | 0, PASS |
| 구조 불일치 | 개수 0건, 세부 0건 |
| 데이터 삽입 | 성공 (회원 5명, 공연 8개, 기록 8개 확인) |
| 대표 제약조건 동작 | AUTO_INCREMENT, 이메일 중복·즐겨찾기 중복 차단(1062), RESTRICT(1451), CASCADE, 관리자 이력 SET NULL, FK 삽입 제한(1452) 확인 |
| 조회 자동 검증 | Q01~Q52 기본 조회 70개 + 추가 조건 25개: **95/95 PASS** |

자동 조회 검증은 행 수와 주요 반환값을 비교한다. 모든 컬럼·정렬의 상세 검수와 실제 웹페이지/FE·BE 연동 검증은 완료 확인되지 않았다. 모든 FK, UNIQUE, DEFAULT의 개별 동작을 테스트한 것은 아니다. 검증 SQL의 BINARY 비교에서 지원 중단 예정 경고(1287)가 발생했으나 자동 조회 테스트는 모두 통과했다.

## 5. 테스트 DB 정리

시나리오 검증이 끝난 뒤 **로컬 연결 및 DB 이름을 확인**하고 테스트 DB에 보존할 데이터가 없을 때만 아래 명령을 실행한다. 두 DB의 테이블과 데이터가 모두 삭제되므로 운영 DB나 공용 RDS에서는 실행하지 않는다.

```sql
SELECT @@hostname, @@port, DATABASE();
SHOW DATABASES;
-- 로컬 테스트 DB임을 직접 확인한 후 아래 두 줄을 실행한다.
DROP DATABASE IF EXISTS jpop_archive_query_test;
DROP DATABASE IF EXISTS jpop_archive_final_test;
```

테스트 SQL 파일은 재현을 위해 보관한다. 실제 DB 삭제 여부는 작업자가 확인한다.

## 6. 구현 및 연동 시 참고 사항

- Q36 관람일 기준 필터·정렬은 SQL 또는 백엔드 처리 방식 확인이 필요하다.
- 이메일 인증: 요건정의서의 일회용 링크와 공유 구현 명세의 6자리 인증번호 방식 간 차이가 있다.
- CHECK 및 추가 INDEX는 보류한다. 백엔드 유효성 검증 및 성능 검토 후 결정한다.
- Flyway, Spring Boot 연동, RDS 검증은 WBS 1.4.3에서 별도로 수행한다.
- 접속 정보와 실제 비밀번호는 저장소에 업로드하지 않는다.

## 7. 참조 자료

- [J-POP ARCHIVE 요건정의서 공유용](https://docs.google.com/document/d/10hnFQN6JCPXIqfQuFN8zH5jp7c34upDdSKkTk_t7NKQ/edit)
- [2조 WBS](https://docs.google.com/spreadsheets/d/13hAkeJ5vcMq9MR9VLslVTtDud2oEcH9OZxP3-nLDZsc/edit)
- [화면별 조회 쿼리 설명서](https://docs.google.com/document/d/1qPh31w-R2jVxGEWlemxq4QVoc5WMS2HZOsLdY-6qVa8/edit)
- [SQL 복사본 (Q01~Q52)](https://docs.google.com/document/d/1KEjLrIBT6gnc2V2z48s5ZaT98QXMnaTdm8N9ZIwAzWI/edit)
