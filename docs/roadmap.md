# Medicall 개발 로드맵

이 문서는 작업 순서와 완료 기준을 관리한다. 설계 결정과 근거는 [아키텍처 설계 결정 기록](ARCHITECTURE.md)에서, 상세 설계와 API 명세는 Obsidian의 Medicall 지식 베이스에서 확인한다. 접근 방법과 작업 재개 절차는 [개발 지침](../AGENTS.md)에 있다.

## 현재 프로젝트

## 확정된 요구사항과 설계 경계

## Milestone 범위 및 완료 기준

### M1. AI 개발 기반 구축

- [GitHub 마일스톤](https://github.com/jution113/medicall-server/milestone/1)
- [Medicall Development 보드](https://github.com/users/jution113/projects/7)
- [구현 및 검증 이슈 #7](https://github.com/jution113/medicall-server/issues/7)

| 순서 | 작업 | 상태 | 완료 기준 |
| --- | --- | --- | --- |
| 1 | AI 작업 지침과 문서 구조 | main 반영 | 개발 지침에서 작업 재개 절차, 로드맵, 설계 결정, 명세 위치를 확인할 수 있다. Codex와 Claude Code가 같은 개발 지침을 읽는다. |
| 2 | 이슈·PR 템플릿과 검증 가이드 | main 반영 | 이슈의 인수 기준마다 PR에서 실행 결과 또는 미검증 사유를 확인할 수 있다. Java 17과 Gradle 기준으로 기존 회귀 테스트 실행 방법을 확인할 수 있다. |
| 3 | GitHub Projects·마일스톤·CI | main 반영 | Medicall 저장소의 이슈를 마일스톤과 보드에서 추적하고, PR에서 Gradle 빌드와 테스트 코드 컴파일 결과를 확인할 수 있다. |

M1은 세 작업을 반영하고, 이슈에서 PR의 검증 결과까지 연결되는 흐름을 확인하면 완료한다. 관련 이슈와 PR은 아래에 기록한다.

### 기존 Issue 배정

- [Issue #7](https://github.com/jution113/medicall-server/issues/7) 및 [PR #8](https://github.com/jution113/medicall-server/pull/8)

### M1 CI 도입 결과

Java 17 Gradle 빌드와 테스트 코드 컴파일을 확인했다. [PR #8](https://github.com/jution113/medicall-server/pull/8)

### M1 통합 검증 및 릴리스

- 릴리스 PR #9를 `main`에 병합했고 병합 후 Gradle CI가 통과했다. [릴리스 PR](https://github.com/jution113/medicall-server/pull/9) · [CI 결과](https://github.com/jution113/medicall-server/actions/runs/47996574680)
- 병원 순위 등의 N+1 개선은 이미 병합됐다. [PR #6](https://github.com/jution113/medicall-server/pull/6)

### M2. 서버 안정화

[M2 마일스톤](https://github.com/jution113/medicall-server/milestone/2)의 서버 코드 작업은 OAuth 제거 검토, 더티 체킹 수정 순으로 진행한다.

| 순서 | 작업 | 상태 및 의존성 | 완료 기준 |
| --- | --- | --- | --- |
| 준비 | 로컬 작업 메모 정리 및 M2 계획 갱신 | 문서 검토 대기. [이슈 #14](https://github.com/jution113/medicall-server/issues/14) | 공개 로드맵에서 진행 순서와 완료 기준을 찾고, 비공개 참조는 Obsidian에서 확인할 수 있다. |
| 1 | Google OAuth 제거 | 완료. [이슈 #16](https://github.com/jution113/medicall-server/issues/16) · [ADR-0001](adr/0001-google-oauth2-removal-admin-issued-login.md) | 승인한 인증 방식(관리자 발급 이메일·비밀번호 로그인)으로 보호 API를 검증할 수 있고, Google OAuth 설정 없이 서버가 기동한다. |
| 2 | 순위와 활력징후의 더티 체킹 수정 | OAuth 작업 이후 착수. [이슈 #13](https://github.com/jution113/medicall-server/issues/13) | 값을 바꾸지 않으면 flush 후 UPDATE가 발생하지 않고, 실제 변경은 저장된다. |
| 3 | 통합 회귀 검증 | 위 서버 변경의 구현 및 개별 검증 이후 | 서버 기동, 보호 API, 순위 조회 및 변경값 저장을 재검증하고 결과를 릴리스 기록에 남긴다. |

## 단계별 구현 및 완료 기준

### 초기 환경 확인 결과

## 주요 기술적 의사결정과 검토 시점

- OAuth 제거 시 검증용 로컬 JWT만 유지할지, 실제 사용자용 대체 로그인을 함께 도입할지 결정 필요 → 둘 다 유지하기로 결정(로컬 테스트 JWT 유지 + 관리자 발급 이메일·비밀번호 로그인 도입). [ADR-0001](adr/0001-google-oauth2-removal-admin-issued-login.md)

## 후속 작업

- 문의 처리 시 DB 롤백과 외부 전화 호출 사이의 정합성을 검토한다.
- 로컬 개발용 Compose 구성, Actuator와 구조화 로깅, 병원 API의 테스트 픽스처 분리를 각각 후속 후보로 둔다. 착수 전에 우선순위와 검증 범위를 이슈에서 정한다.
