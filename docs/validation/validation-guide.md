# 개발 검증 가이드

## 구현 전

[기능 이슈 템플릿](../../.github/ISSUE_TEMPLATE/feature.md) 또는 [수정 및 유지보수 이슈 템플릿](../../.github/ISSUE_TEMPLATE/implementation.md)에 기대 동작을 인수 기준으로 적는다. 기준마다 필요한 정상, 오류, 경계 또는 회귀 시나리오를 선택하고 검증 방법을 기록한다.

| 인수 기준 | 검증 ID | 예시 |
| --- | --- | --- |
| AC-01 | TC-01 | 병원 랭킹 목록을 조회할 때 후보 수가 늘어도 기존 쿼리 수 회귀 테스트가 보장하는 동작을 유지한다. |

## 실행

JDK 17과 저장소의 Gradle Wrapper를 사용한다. 전체 테스트는 Gradle이 지정하는 `local` 프로필을 사용한다. 로컬에서 실행할 때도 테스트 전용 데이터베이스와 설정을 사용한다.

```sh
./gradlew test
./gradlew test --tests '*HospitalRankingServiceFindRankingsQueryCountTest'
```

변경 경로와 인접 동작부터 검증한다. 외부 서비스 실패나 경계 조건은 관련 테스트에서 모의 응답으로 재현하고, 실제 연동 확인이 필요한 경우 실행 절차와 기대 결과를 적는다. 공개 이슈와 PR에는 실환자 정보, 병원 통화 내용, 인증 정보가 포함되지 않도록 한다.

## PR 기록

[PR 템플릿](../../.github/pull_request_template.md)에 이슈의 기준과 검증 ID를 재사용한다. 실행한 명령, 실제 결과, 미실행 사유를 기록한다. 수동 검증이 필요한 경우 절차와 기대 결과를 남기고 검증이 끝나면 실제 결과를 추가한다.
