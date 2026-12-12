# J-POP ARCHIVE — DB 초기 환경 설정 및 실행 방법

## 1. 실행 환경

- DBMS: MySQL (로컬 테스트 환경)
- DB 관리 도구: MySQL Workbench
- 문자 인코딩: utf8mb4
- 스토리지 엔진: InnoDB
- AWS RDS 접속 정보는 추후 공유

## 2. 데이터베이스 생성 및 선택

MySQL Workbench에서 Local MySQL에 접속한 후 SQL 탭에서 실행한다.

```sql
CREATE DATABASE IF NOT EXISTS jpop_archive_test
DEFAULT CHARACTER SET utf8mb4;

USE jpop_archive_test;

SELECT DATABASE();
SHOW TABLES;
```

현재 데이터베이스가 `jpop_archive_test`인지 확인한다.
신규 테스트 DB 또는 테이블이 없는 테스트 DB에서 진행한다.
기존 테이블이나 필요한 데이터가 있으면 임의로 삭제하지 않는다.

## 3. 테이블 생성

1. MySQL Workbench에서 `schema.sql`을 연다.
2. 같은 연결에서 대상 DB를 선택하고 `SELECT DATABASE();`로 확인한다.
3. `schema.sql` 전체를 선택하고 번개 버튼으로 실행한다.
4. Action Output에서 오류가 없는지 확인한다.

`schema.sql`은 특정 데이터베이스 이름을 지정하지 않는다.
이미 생성된 테이블에 다시 실행하면 중복 생성 오류가 발생할 수 있다.

## 4. 테이블 생성 결과 검수

1. `verify.sql`을 연다.
2. 대상 데이터베이스가 선택되어 있는지 확인한다.
3. 전체 쿼리를 실행하고 다음 결과를 확인한다.

| 영역 | 테이블 | 컬럼 |
|---|---:|---:|
| 회원 | 4 | 31 |
| 음악 | 6 | 43 |
| 공연 및 예매 | 7 | 66 |
| 사용자 기록 | 6 | 31 |
| 관리자 및 운영 | 3 | 22 |
| 합계 | 26 | 193 |

검수 결과의 컬럼명, 데이터 타입, PK 및 복합 PK, UNIQUE, NULL 허용 여부,
AUTO_INCREMENT, DEFAULT를 `DB_설계.webp` 및 `schema.sql`과 비교한다.
`verify.sql`은 조회 전용이며 테이블을 생성하거나 수정하지 않는다.

## 5. AWS RDS 적용

RDS 접속 정보가 준비되면 승인된 계정으로 접속하고 대상 데이터베이스를 선택한 뒤,
`schema.sql`과 `verify.sql`을 순서대로 실행한다.
공용 RDS에 실행하기 전 기존 테이블 및 팀원 작업 여부를 확인한다.
접속 비밀번호 등 인증 정보는 저장소에 올리지 않는다.

## 6. 현재 진행 상태

- 26개 테이블 및 193개 컬럼 정의, PK 및 복합 PK 정의
- 로컬 MySQL에서 26개 테이블 생성 확인 (작업자 확인)
- 첨부 SQL 기준 컬럼 수 확인 완료
- FK 제약조건 및 개별 삭제 규칙 미적용
- FK 및 삭제 규칙 확정 후 ALTER TABLE로 추가 예정
- 추가 INT PK의 AUTO_INCREMENT 및 기타 제약조건은 회의에서 확정
- 분리된 SQL 파일 재실행 및 RDS 적용은 아직 미검증

세부 삭제 정책은 `FK_삭제_정책.md`를 참조한다.
