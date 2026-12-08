# ADR-0001: Google OAuth2 제거 및 관리자 발급 계정 로그인 도입

- **상태:** 수락됨(Accepted)
- **영역:** Backend
- **작성일:** 2026-12-08
- **작성자 / 참여자:** jution113, Claude

## 1. 배경 및 맥락 (Context)

[Issue #16](https://github.com/jution113/medicall-server/issues/16)에 따라, 현재 유일한 최초 JWT 발급 경로인 Google OAuth2 로그인을 제거하고 관리자가 발급한 이메일·비밀번호 계정으로 로그인하는 방식으로 전환한다. 서버는 현재 미운영 상태이며 기존 Google 사용자를 새 로그인으로 이관할 필요는 없다. 로컬 테스트 JWT 발급(`/api/v1/auth/local/login`)과 기존 토큰 재발급·로그아웃·역할별 접근 제어는 그대로 유지해야 한다.

## 2. 결정 (Decision)

- Google OAuth2 관련 의존성(`spring-boot-starter-oauth2-client`), 설정(`spring.security.oauth2.client.registration.google.*`), 코드(`global/auth/oauth/*`, `GET /api/v1/auth/login`)를 전부 제거한다.
- `Member`에 `passwordHash` 필드를 추가하고 Spring Security `BCryptPasswordEncoder`로 해시한다. 별도 마이그레이션 도구(Flyway/Liquibase)는 도입하지 않고 기존처럼 `ddl-auto`(local: update, 운영: none)에 맡기며, 운영 반영은 수동 `ALTER TABLE`로 문서화한다.
- 첫 관리자 계정은 `ADMIN_BOOTSTRAP_EMAIL`/`ADMIN_BOOTSTRAP_PASSWORD` 환경변수 기반의 `CommandLineRunner`(`AdminBootstrapInitializer`, 모든 프로필에서 동작)로 등록한다. ADMIN 역할이 하나도 없을 때만 1회성으로 생성한다.
- 이후 사용자 계정은 인증된 관리자만 `POST /api/v1/auth/accounts`로 발급할 수 있다. 요청에 role을 포함해 지정할 수 있고 생략하면 BASIC이 기본값이다. 중복 이메일은 409로 거절한다.
- 이메일·비밀번호 로그인은 `POST /api/v1/auth/login`(기존 `GET` 경로를 대체)으로 제공한다. 웹 클라이언트(기존 `CustomOauth2SuccessHandler`의 User-Agent 판별 로직 재사용)는 액세스 토큰을 바디로, 리프레시 토큰을 `HttpOnly` 쿠키(`rtk`, `Path=/api/v1/auth`)로 받는다. 앱 클라이언트는 두 토큰을 모두 바디로 받는다.
- `POST /api/v1/auth/access-token`, `POST /api/v1/auth/refresh-token`은 기존 `Authorization` 헤더 계약을 그대로 유지하면서, 헤더가 없을 때만 `rtk` 쿠키를 대체 소스로 추가 지원한다(앱 클라이언트의 기존 동작은 변경 없음).
- 쿠키 기반 인증을 쓰기 위해 CORS `allowCredentials`를 `true`로 바꾼다. 쿠키 속성(`Secure`/`SameSite`)은 로컬(HTTP, 포트만 다른 동일 사이트)은 `Secure=false`/`SameSite=Lax`, 운영(HTTPS, 서로 다른 도메인 가능성)은 `Secure=true`/`SameSite=None`으로 프로필별로 분리한다(`RefreshCookieProperties`).
- 로컬 테스트 JWT 발급(`LocalAuthController`/`LocalTestMember*`)과 `TokenService`, `JwtAuthenticationFilter`, `CustomUserDetailService`, `RedisService`의 블랙리스트·재발급 로직, 역할별 `@PreAuthorize` 정책은 변경하지 않는다.
- 구현 중 `JwtAuthenticationFilter`가 던지는 `AuthenticationException`이 `addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)` 등록 순서 때문에 `ExceptionTranslationFilter`를 거치지 못하고 호출자까지 그대로 전파되는 기존 버그를 발견했다(OAuth 제거와는 무관하지만 AC-04/TC-06 검증을 위해 함께 수정). `addFilterAfter(jwtAuthenticationFilter, ExceptionTranslationFilter.class)`로 등록 순서를 바꾸고, `local` 프로필 체인에도 `exceptionHandling(...)`을 동일하게 적용해 두 프로필에서 모두 401/403이 정상적으로 응답되도록 고쳤다.

## 3. 결과 및 영향 (Consequences)

### 긍정적 영향
- Google OAuth2 클라이언트 설정과 관련 코드를 전부 제거해 공격 표면을 줄인다.
- 관리자가 계정 발급을 직접 통제할 수 있어 서버 운영 이전 단계에 적합하다.
- 웹 클라이언트의 리프레시 토큰을 HttpOnly 쿠키로 저장해 XSS를 통한 토큰 탈취 위험을 낮춘다.
- 기존 로컬 테스트 JWT, 재발급, 로그아웃/블랙리스트, 역할별 접근 제어 계약은 그대로 유지된다.

### 부정적 영향 및 트레이드오프
- 운영 DB의 `passwordHash` 컬럼 반영은 Flyway/Liquibase 없이 수동 `ALTER TABLE`로 처리해야 한다(기존 `ddl-auto: none` 운영 방침과 일관되지만 자동화되어 있지 않다).
- `ADMIN_BOOTSTRAP_PASSWORD`가 평문으로 프로세스 환경변수에 잠시 노출된다. 최초 부트스트랩 이후 해당 환경변수를 제거/로테이션하는 운영 절차가 필요하다.
- 웹/앱 클라이언트 판별이 여전히 User-Agent 문자열(`wv` 포함 여부) 기반의 휴리스틱이라 완벽하지 않다(기존 코드의 알려진 한계를 그대로 승계).
### 후속 조치
- `ADMIN_BOOTSTRAP_PASSWORD` 운영 반영 및 로테이션 절차를 배포 문서에 추가한다.

### 검증 결과
- `./gradlew test` 전체 통과(AuthControllerTest, AuthIntegrationTest(TC-06), AdminBootstrapInitializerTest, MemberControllerTest, LocalAuthControllerTest 포함).
- `./gradlew bootRun --args='--spring.profiles.active=local --server.address=127.0.0.1'`로 Google 설정 없이 서버가 기동됨을 확인(AC-01).
- 수동 검증: 기존 시딩된 `local-test-admin` 계정으로 로그인 → `POST /accounts`로 신규 사용자 발급(중복 이메일 409, 비관리자 403 확인) → 발급 계정으로 로그인(앱: 바디 토큰 2개, 웹: `Set-Cookie`의 HttpOnly `rtk` + 바디 ATK) → 쿠키만으로 `/access-token` 재발급 성공 → 보호 API 호출 성공 → 로그아웃 → 로그아웃한 ATK 재사용 401, 폐기된 RTK 재발급 401 확인(AC-02~AC-04).

## 4. 검토한 대안 (Alternatives Considered)

| 대안 | 장점 | 단점 | 채택 여부 및 판단 근거 |
|---|---|---|---|
| 웹 클라이언트도 RTK를 응답 바디로만 반환 | 쿠키/CORS 설정이 필요 없어 구현이 단순하다 | 웹에서 RTK를 JS가 접근 가능한 곳(localStorage 등)에 저장하게 되어 XSS 노출 위험이 커진다 | 미채택. 웹 클라이언트의 RTK 탈취 위험을 낮추기 위해 HttpOnly 쿠키를 선택함 |
| 첫 관리자 등록을 수동 SQL INSERT 문서화만으로 처리 | 서버 코드에 부트스트랩 로직을 추가하지 않아도 된다 | 운영자가 BCrypt 해시를 별도로 생성해야 하고, 재현 절차가 더 번거롭다 | 미채택. 환경변수 기반 자동 등록이 더 간단하고 재현 가능하다고 판단함 |
| 관리자 발급 계정의 role을 항상 BASIC으로 고정 | 권한 상승 경로가 하나 줄어 더 단순하다 | 추가 관리자 계정을 발급하려면 발급 후 별도로 `PATCH /role`을 호출해야 한다 | 미채택. role을 요청에 포함해 지정 가능하게 하고 생략 시 BASIC을 기본값으로 함 |

## 5. 참고 자료 (References)
- [Issue #16](https://github.com/jution113/medicall-server/issues/16)
- [Spring Security 비밀번호 저장](https://docs.spring.io/spring-security/reference/features/authentication/password-storage.html)
- `docs/roadmap.md` M2 "Google OAuth 제거" 항목
