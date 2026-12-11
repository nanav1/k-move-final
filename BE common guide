# J-POP ARCHIVE — 백엔드 공통 코드 사용 가이드

> WBS 2.1.0 공통 기반 기준. 기능별 API는 프론트엔드 담당자와 협의 후 확정

## 1. 공통 클래스 (`com.jpoparchive.back.common`)

| 파일 | 역할 |
|---|---|
| `response/ApiResponse.java` | 공통 응답 객체 |
| `exception/ErrorCode.java` | HTTP 상태 코드 및 오류 메시지 |
| `exception/BusinessException.java` | 서비스 예외 발생 |
| `exception/GlobalExceptionHandler.java` | 예외를 HTTP 응답으로 변환 및 로그 기록 |
| `config/SecurityConfig.java` | API 접근 권한 설정 |
| `controller/HealthController.java` | 서버 상태 확인 |

## 2. 정상 응답 — ApiResponse

Controller의 일반 JSON 응답은 `ApiResponse.success(data)`를 사용

```java
import com.jpoparchive.back.common.response.ApiResponse;

// Controller 내부 예시
@GetMapping("/{artistId}")
public ApiResponse<ArtistResponse> getArtist(@PathVariable String artistId) {
    return ApiResponse.success(artistService.getArtist(artistId));
}
```

```json
{
    "success": true,
    "message": "요청 성공",
    "data": { "name": "YOASOBI" }
}
```

- 문자열, DTO, 리스트 등 다양한 자료형을 `ApiResponse<T>`로 반환함
- 검색 결과가 없으면 `ApiResponse.success(Collections.emptyList())`로 정상 응답
- 삭제 등 반환할 데이터가 없는 경우 `ApiResponse.success(null)`을 사용

## 3. 서비스 예외 — BusinessException / ErrorCode

프로그램에서 예상 가능한 오류는 `BusinessException`을 발생시킴 ex)검색 결과가 없음

```java
import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;

// 조회 대상 없음
throw new BusinessException(ErrorCode.NOT_FOUND);
```

```java
// 중복 이메일 확인 예시 (Repository 메서드는 구현에 맞게 사용)
if (memberRepository.existsByEmail(email)) {
    throw new BusinessException(ErrorCode.CONFLICT);
}
```

| ErrorCode | HTTP | 사용 기준 |
|---|---:|---|
| `BAD_REQUEST` | 400 | 잘못된 요청 |
| `UNAUTHORIZED` | 401 | 인증 필요 |
| `FORBIDDEN` | 403 | 접근 권한 없음 |
| `NOT_FOUND` | 404 | 상세 조회 대상 없음 |
| `CONFLICT` | 409 | 중복 데이터 등 충돌 |
| `INTERNAL_SERVER_ERROR` | 500 | 내부 서버 오류 |
| `SERVICE_UNAVAILABLE` | 503 | 외부 서비스 등 일시적 이용 불가 |

## 4. 공통 예외 처리 — GlobalExceptionHandler

`BusinessException` 발생 시 `GlobalExceptionHandler`가 HTTP 상태와 공통 오류 응답을 반환

예: `ErrorCode.NOT_FOUND` → HTTP 404

```json
{
    "success": false,
    "message": "요청한 정보를 찾을 수 없습니다.",
    "data": null
}
```

- Controller마다 동일한 `try-catch` 및 오류 응답을 작성
- 예상하지 못한 일반 예외는 현재 Handler에서 로그 기록 후 HTTP 500으로 반환
- 필요한 오류 코드 추가 및 공통 처리 변경은 담당자 간 공유
- 입력값 검증 등 Spring MVC 예외의 상태 코드 처리와 Security 필터의 401/403 응답은 추가 구현이 필요함

## 5. API 및 패키지 구성

- REST API 경로는 `/api`로 시작
- 기능별 패키지를 유지하고 내부 Controller, Service, Repository, Entity, DTO는 필요한만큼 만들어서 쓰기
- 기존 프론트 API 함수의 경로는 `front/src/api/memberApi.js`, `musicApi.js` 참조. 지금 있는건 제가 임의로 정해뒀습니다. 나머지는 협의해서 정하기
- 곡은 `song`, 앨범 수록 항목은 `track`으로 구분

## 6. 초기 설정 및 검증

- `SecurityConfig`: 2.1.0 기준 `/api/health`만 공개. 회원 인증, 공개 API, CSRF 및 권한 처리는 인증 담당자가 추가 설정
- `application.properties`: 설치해둔 의존성 때문에 DB 연결이 없으면 오류가 떠서 DB연결을 막아둠

```properties
spring.autoconfigure.exclude=org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration
```

- API 키는 git에 올리면 안됨

```bash
./gradlew bootRun
./gradlew build
```

서버 연결 확인: `GET http://localhost:8080/api/health`
