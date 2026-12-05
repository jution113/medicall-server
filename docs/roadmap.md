# Medicall 개발 로드맵

이 문서는 작업 순서와 완료 기준을 관리한다. 설계 결정과 근거는 [아키텍처 설계 결정 기록](ARCHITECTURE.md)에서, 상세 설계와 API 명세는 노션 마스터 문서에서 확인한다. 노션 링크 위치와 작업 재개 절차는 [개발 지침](../AGENTS.md)에 있다.

## 현재 프로젝트

## 확정된 요구사항과 설계 경계

## Milestone 범위 및 완료 기준

### M1. AI 개발 기반 구축

- [GitHub 마일스톤](https://github.com/jution113/medicall-server/milestone/1)
- [Medicall Development 보드](https://github.com/users/jution113/projects/7)
- [구현 및 검증 이슈 #7](https://github.com/jution113/medicall-server/issues/7)

| 순서 | 작업 | 상태 | 완료 기준 |
| --- | --- | --- | --- |
| 1 | AI 작업 지침과 문서 구조 | 로컬 반영 | 개발 지침에서 작업 재개 절차, 로드맵, 설계 결정, 명세 위치를 확인할 수 있다. Codex와 Claude Code가 같은 개발 지침을 읽는다. |
| 2 | 이슈·PR 템플릿과 검증 가이드 | 로컬 반영 | 이슈의 인수 기준마다 PR에서 실행 결과 또는 미검증 사유를 확인할 수 있다. Java 17과 Gradle 기준으로 기존 회귀 테스트 실행 방법을 확인할 수 있다. |
| 3 | GitHub Projects·마일스톤·CI | PR 검증 대기 | Medicall 저장소의 이슈를 마일스톤과 보드에서 추적하고, PR에서 Gradle 빌드와 테스트 코드 컴파일 결과를 확인할 수 있다. |

M1은 세 작업을 반영하고, 이슈에서 PR의 검증 결과까지 연결되는 흐름을 확인하면 완료한다. 관련 이슈와 PR은 아래에 기록한다.

### 기존 Issue 배정

- [Issue #7](https://github.com/jution113/medicall-server/issues/7) 및 [PR #8](https://github.com/jution113/medicall-server/pull/8)

### M1 CI 도입 결과

### M1 통합 검증 및 릴리스

## 단계별 구현 및 완료 기준

### 초기 환경 확인 결과

## 주요 기술적 의사결정과 검토 시점

## 후속 작업

- `score_details`의 활력징후 관련 dirty checking 수정은 보류 중이다. M1 이후 별도 버그 이슈에서 재현 조건과 기대 저장 결과를 정의한다.
