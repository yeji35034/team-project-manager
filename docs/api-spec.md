# 팀플랜 첫 버전 API 명세서

- 작성일: 2026-12-30
- 바탕 문서: [prd.md](prd.md), [features.md](features.md), [policies.md](policies.md), [ui-spec.md](ui-spec.md), [erd.md](erd.md), [architecture.md](architecture.md), `prototype/`
- F01~F20, 권한1~5, 정책1~11은 [features.md](features.md), S·P·D는 [ui-spec.md](ui-spec.md)의 번호다. **A**는 첫 사용 전 필수, **B**는 사용 시작 후 추가다. 표시가 없으면 A다.
- **(제안)** 은 아직 확정하지 않은 추천안이다. [7장](#7-미정-사항)에 모았다.
- 예시는 프로토타입의 업무를 썼다. 오늘은 2026-06-26, 로그인한 사람은 김하나(1)다. 박준서는 2, 이서연은 3, 캡스톤 3조는 1이다. 버전, 기록 번호, 등록 시각은 예로 넣은 값이다.

## 1. 공통 규칙

### 1.1 주소와 값의 형식

- 주소는 모두 `/api`로 시작한다. 요청과 응답의 본문은 JSON이다.
- 필드 이름은 API에서 `dueDate`, DB에서 `due_date`처럼 쓴다. 대응표는 [3장](#3-db-컬럼과-api-필드)에 있다.
- 응답 필드는 값이 없어도 빼지 않고 `null`로 보낸다.

| 자료형 | JSON | 예 |
|---|---|---|
| 정수 | number | `5` |
| 소수 | number | `37.5` |
| 글자 | string | `"발표 자료 만들기"` |
| 참거짓 | boolean | `true` |
| 날짜 | string | `"2026-06-24"` (한국 날짜) |
| 시각 | string | `"2026-06-22T09:44:00Z"` (UTC. 화면에서 한국 시간으로 바꿈) |

| 상태 | 화면 | | 크기 | 화면 | 점수 |
|---|---|---|---|---|---|
| `TODO` | 할 일 | | `SMALL` | 작음 | 1 |
| `REVIEW` | 검토 중 | | `MEDIUM` | 보통 | 2 |
| `DOING` | 진행 중 | | `LARGE` | 큼 | 3 |
| `PAUSED` | 중단 | | | | |
| `DONE` | 완료 | | | | |
| `DISCARDED` | 폐기 | | | | |

### 1.2 인증과 CSRF

- 로그인하면 서버가 JWT를 `HttpOnly` 쿠키로 보낸다. 이후 요청에는 브라우저가 쿠키를 자동으로 붙인다. 토큰은 응답 본문에 넣지 않는다.
- GET이 아닌 모든 요청에는 CSRF 토큰을 헤더로 보낸다. 로그인하기 전의 요청도 같다. 예시의 `XSRF-TOKEN` 쿠키와 `X-XSRF-TOKEN` 헤더는 Spring Security의 기본 이름이며, 개발할 때 확인한다.
- API마다 적은 **인증**의 뜻은 다음과 같다.

| 표시 | 뜻 | 아닐 때 |
|---|---|---|
| 불필요 | 로그인하지 않아도 된다 | |
| 로그인 | 로그인한 사람 [권한1] | 401 `UNAUTHENTICATED` |
| 팀원 | 로그인한 그 팀의 팀원 [권한1] [권한2] | 401, 또는 404 |

### 1.3 입력 조건 [정책1]

이름, 팀 이름, 제목, 설명은 **앞뒤 공백을 뺀 뒤** 글자 수를 세고 저장한다. 공백만 있으면 빈 값으로 본다.

| 필드 | 조건 |
|---|---|
| `email` | 이메일 형식, 254자까지. 앞뒤 공백을 빼고 소문자로 바꿔 저장하고 비교 |
| `password` | 8~64자. 영문, 숫자, 기호만. 공백, 한글, 이모지는 쓸 수 없음. 입력한 그대로 처리 |
| `passwordConfirm` | `password`와 같음 |
| 사용자 `name` | 1~20자 |
| 팀 `name` | 1~30자 |
| `title` | 1~100자 |
| `description` | 2,000자까지. 빈 값이면 `null`로 저장 |
| `dueDate` | 실제로 있는 날짜. 지난 날짜도 허용하고, 안내는 화면에서 함 |
| `size` | `SMALL`, `MEDIUM`, `LARGE` |
| `version` | 화면이 가진 업무의 `version`. 0 이상의 정수 |

### 1.4 업무를 바꿀 때 확인하는 순서

| 순서 | 확인 | 실패 |
|---|---|---|
| 1 | CSRF 토큰과 로그인 | 403 `CSRF_INVALID`, 401 `UNAUTHENTICATED` |
| 2 | 입력 형식 | 400 `VALIDATION_FAILED` |
| 3 | 팀원인지, 그 팀의 업무인지 | 404 `TASK_NOT_FOUND` |
| 4 | 화면의 버전이 최신인지 [정책3] | 409 `TASK_VERSION_CONFLICT` |
| 5 | 권한 [권한3] [권한4] | 403 `NOT_ASSIGNEE`, `NOT_CREATOR` |
| 6 | 상태와 필수 항목 | 400 (API마다 표시) |

- 거의 동시에 도착한 요청이 저장할 때 부딪혀도 409로 답한다.
- 보낸 값이 지금 값과 같으면 저장하지 않는다. 버전과 기록을 그대로 두고 200으로 답한다. 상태는 예외로, 지금과 같은 상태를 보내면 400이다.
- 저장에 성공하면 `version`이 1 오른다. 담당자, 마감일, 크기, 상태의 변경 기록도 함께 저장하며, 하나라도 실패하면 모두 취소한다. [F09]

### 1.5 오류 응답

| 필드 | 자료형 | 필수 | 설명 |
|---|---|---|---|
| `code` | 글자 | O | 화면이 오류를 구분하는 값 |
| `message` | 글자 | O | 설명. 화면의 최종 문구는 [ui-spec.md 8장](ui-spec.md#8-예외-화면)을 따름 |
| `fieldErrors` | 목록 | O | 입력칸별 오류. 없으면 빈 목록 |
| `fieldErrors[].field` | 글자 | O | 요청 필드의 이름 |
| `fieldErrors[].message` | 글자 | O | 입력칸 아래에 보여 줄 이유 |
| `latestTask` | [TaskDetail](#43-taskdetail) | X | `TASK_VERSION_CONFLICT`일 때만 있음. D5에 쓰는 최신 업무 |

| 상태 코드 | code | 상황 |
|---|---|---|
| 400 | `VALIDATION_FAILED` | 입력 조건에 맞지 않음 |
| 400 | `JOIN_CODE_NOT_FOUND` | 참여 코드에 맞는 팀이 없음 |
| 400 | `INVALID_ASSIGNEE` | 담당자가 그 팀의 팀원이 아니거나 탈퇴함 |
| 400 | `ASSIGNEE_REQUIRED` | 담당자가 없어 상태를 바꿀 수 없음, 필수인 담당자를 비움 |
| 400 | `DUE_DATE_REQUIRED` | 마감일 없이 진행 중으로 바꿈, 필수인 마감일을 비움 |
| 400 | `INVALID_STATUS_TRANSITION` | [PRD 7.5](prd.md#75-상태)의 표에 없는 상태 변경 |
| 400 | `TASK_NOT_EDITABLE` | 완료하거나 폐기한 업무를 수정함 |
| 400 | `TASK_NOT_DELETABLE` | '할 일'이 아니거나 담당자가 있었던 업무를 삭제함 (B) |
| 400 | `RESET_LINK_INVALID` | 만료됐거나, 이미 썼거나, 없는 재설정 링크 (B) |
| 401 | `UNAUTHENTICATED` | 로그인하지 않음, 로그인이 만료되거나 로그아웃됨 |
| 401 | `LOGIN_FAILED` | 이메일이나 비밀번호가 틀림. 어느 쪽인지 알리지 않음 |
| 403 | `CSRF_INVALID` | CSRF 토큰이 없거나 틀림 |
| 403 | `NOT_ASSIGNEE` | 담당자만 할 수 있음 [권한3] |
| 403 | `NOT_CREATOR` | 등록한 사람만 할 수 있음 [권한4] |
| 404 | `TEAM_NOT_FOUND` | 팀이 없거나 속하지 않은 팀 |
| 404 | `TASK_NOT_FOUND` | 업무가 없거나, 삭제됐거나, 다른 팀의 업무 |
| 409 | `EMAIL_ALREADY_USED` | 이미 가입한 이메일 |
| 409 | `TASK_VERSION_CONFLICT` | 다른 사람이 먼저 업무를 바꿈 [정책3] |
| 429 | `TOO_MANY_ATTEMPTS` | 연속 5번 틀려 5분 동안 제한됨 [정책11] |
| 500 | `INTERNAL_ERROR` | 서버 오류. 화면은 저장 실패로 안내 [정책5] |

**모든 API에 해당하는 실패**는 API마다 반복하지 않는다. 로그인이 필요한 API의 401 `UNAUTHENTICATED`, GET이 아닌 API의 403 `CSRF_INVALID`, 500 `INTERNAL_ERROR`가 그렇다.

```json
{
  "code": "UNAUTHENTICATED",
  "message": "로그인이 필요합니다.",
  "fieldErrors": []
}
```

- 없는 것과 볼 권한이 없는 것은 같은 404로 답한다. 있다는 사실이 드러나지 않게 하기 위해서다. 주소의 번호가 숫자가 아닐 때도 같다.

## 2. API 목록

**T**는 `/api/teams/{teamId}`, **K**는 `/api/teams/{teamId}/tasks/{taskId}`를 줄여 쓴 것이다.

| 번호 | API | 기능 | 구분 | 쓰는 화면 | 인증 |
|---|---|---|---|---|---|
| [5.1](#51-csrf-토큰-받기) | `GET /api/auth/csrf` | 공통 | A | 전체 | 불필요 |
| [5.2](#52-가입) | `POST /api/auth/signup` | F01 | A | S2 | 불필요 |
| [5.3](#53-로그인) | `POST /api/auth/login` | F02 | A | S1 | 불필요 |
| [5.4](#54-로그아웃) | `POST /api/auth/logout` | F02 | A | 내 이름 메뉴 | 불필요 |
| [5.5](#55-내-정보와-팀-목록) | `GET /api/me` | F02, F05 | A | S1, S3, 메뉴 | 로그인 |
| [5.6](#56-팀-만들기) | `POST /api/teams` | F03 | A | S3 | 로그인 |
| [5.7](#57-코드로-팀-참여) | `POST /api/teams/join` | F04 | A | S3 | 로그인 |
| [5.8](#58-팀과-팀원-보기) | `GET T` | F06, F08, F15 | A | 메뉴, S4, S5, D1, P1 | 팀원 |
| [5.9](#59-참여-코드-보기) | `GET T/join-code` | F03 | A | D2 | 팀원 |
| [5.10](#510-업무-등록) | `POST T/tasks` | F06 | A | D1 | 팀원 |
| [5.11](#511-내-업무) | `GET T/tasks/my` | F12 | A | S4 | 팀원 |
| [5.12](#512-팀-전체-업무) | `GET T/tasks` | F13~F16, F19 | A | S5 | 팀원 |
| [5.13](#513-업무-상세) | `GET K` | F07, F09 | A | P1 | 팀원 |
| [5.14](#514-제목설명-수정) | `PATCH K` | F07 | A | P1 | 팀원 |
| [5.15](#515-담당자-변경) | `PUT K/assignee` | F08 | A | P1 | 팀원 |
| [5.16](#516-마감일-변경) | `PUT K/due-date` | F08 | A | P1 | 팀원 |
| [5.17](#517-크기-변경) | `PUT K/size` | F08 | A | P1 | 팀원 |
| [5.18](#518-상태-변경) | `PUT K/status` | F10 | A | S4, P1, D3 | 팀원 + 담당자 |
| [5.19](#519-폐기) | `POST K/discard` | F11 | A | P1, D4 | 팀원 + 담당자 또는 등록한 사람 |
| [5.20](#520-업무-삭제-b) | `DELETE K` | F17 | B | P1, D7 | 팀원 + 등록한 사람 |
| [5.21](#521-비밀번호-재설정-링크-요청-b) | `POST /api/auth/password-reset` | F18 | B | S6 | 불필요 |
| [5.22](#522-재설정-링크-확인-b) | `POST /api/auth/password-reset/verify` | F18 | B | S7 | 불필요 |
| [5.23](#523-새-비밀번호-저장-b) | `POST /api/auth/password-reset/confirm` | F18 | B | S7 | 불필요 |
| [5.24](#524-이름-변경-b) | `PUT /api/me/name` | F20 | B | D8 | 로그인 |

- **Query Parameter는 업무 삭제에서만 쓴다.** 담당자 필터(F15)와 끝난 업무의 [더 보기]는 이미 받은 목록을 화면에서 거른다.
- 계정 삭제, 팀 나가기, 참여 코드 변경은 첫 버전에 화면이 없으므로 API를 만들지 않는다.

## 3. DB 컬럼과 API 필드

### 3.1 저장하는 값

| 테이블.컬럼 | 요청 필드 | 응답 필드 |
|---|---|---|
| `users.id` | | 내 정보의 `id`, User의 `id` |
| `users.email` | `email` | 내보내지 않음 |
| `users.password_hash` | `password`를 해시로 바꾼 값 | 내보내지 않음 |
| `users.name` | `name` | `name` |
| `users.created_at` | | 내보내지 않음 |
| `users.withdrawn_at` | | User의 `withdrawn` (값이 있으면 `true`) |
| `teams.id` | 주소의 `teamId` | 팀의 `id` |
| `teams.name` | `name` | 팀의 `name` |
| `teams.join_code` | `joinCode` | `joinCode` |
| `teams.leader_id` | 로그인한 사용자 | 내보내지 않음. 첫 버전에는 팀장을 구분하는 화면이 없음 |
| `teams.created_at` | | 내보내지 않음 |
| `team_members.id` | | 내보내지 않음 |
| `team_members.team_id` | 주소의 `teamId`, 또는 `joinCode`로 찾은 팀 | `teams[].id` |
| `team_members.user_id` | 로그인한 사용자 | `members[].id` |
| `team_members.joined_at` | | 내보내지 않음 |
| `tasks.id` | 주소의 `taskId` | `id` |
| `tasks.team_id` | 주소의 `teamId` | 내보내지 않음. 주소로 알 수 있음 |
| `tasks.title` | `title` | `title` |
| `tasks.description` | `description` | `description` |
| `tasks.status` | `status` | `status` |
| `tasks.assignee_id` | **`assigneeId`** | **`assignee.id`** |
| `tasks.due_date` | `dueDate` | `dueDate` |
| `tasks.size` | `size` | `size` |
| `tasks.creator_id` | 로그인한 사용자 | **`creator.id`** |
| `tasks.had_assignee` | | 내보내지 않음. `availableActions.canDelete`에 반영 |
| `tasks.created_at` | | `createdAt` |
| `tasks.version` | `version` | `version` |
| `task_histories.id` | | `histories[].id` |
| `task_histories.task_id` | 주소의 `taskId` | 내보내지 않음. 업무 안에 담김 |
| `task_histories.changed_by` | 로그인한 사용자 | **`histories[].changedBy.id`** |
| `task_histories.field` | | `histories[].field` |
| `task_histories.old_value` | | `histories[].oldValue` |
| `task_histories.new_value` | | `histories[].newValue` |
| `task_histories.old_assignee_id` | | **`histories[].oldAssignee.id`** |
| `task_histories.new_assignee_id` | | **`histories[].newAssignee.id`** |
| `task_histories.changed_at` | | `histories[].changedAt` |
| `attempt_limits.id` | | 내보내지 않음 |
| `attempt_limits.type` | API의 종류 | 내보내지 않음 |
| `attempt_limits.target` | 로그인의 `email`, 참여 코드는 로그인한 사용자 | 내보내지 않음 |
| `attempt_limits.source` | 요청을 보낸 IP | 내보내지 않음 |
| `attempt_limits.fail_count` | | 내보내지 않음 |
| `attempt_limits.locked_until` | | 내보내지 않음. 제한 중이면 429 |
| `attempt_limits.updated_at` | | 내보내지 않음 |
| `revoked_tokens.token_id` | JWT 쿠키의 토큰 번호 | 내보내지 않음 |
| `revoked_tokens.expires_at` | JWT 쿠키의 만료 시각 | 내보내지 않음 |
| `password_reset_tokens.id` | | 내보내지 않음 |
| `password_reset_tokens.user_id` | `email`로 찾은 사용자 | 내보내지 않음 |
| `password_reset_tokens.token_hash` | `token`을 해시로 바꾼 값 | 내보내지 않음 |
| `password_reset_tokens.expires_at` | | 내보내지 않음 |
| `password_reset_tokens.used_at` | | 내보내지 않음 |
| `password_reset_tokens.created_at` | | 내보내지 않음 |

로그인한 사용자의 번호는 JWT에서 얻는다. 요청 본문으로 받지 않는다.

### 3.2 DB에 없는 값

| API 필드 | 만드는 방법 |
|---|---|
| `passwordConfirm` | `password`와 비교만 하고 저장하지 않음 |
| `alreadyMember` | 참여하기 전에 이미 `team_members`에 있었는지 |
| `today` | 서버가 구한 한국 날짜 |
| `daysLeft`, `overdue`, `dueSoon` | `due_date`와 `today`를 비교 [정책2] |
| `endedAt` | 완료·폐기한 업무의 마지막 `STATUS` 기록의 `changed_at` |
| `availableActions` | 상태, 담당자, 등록한 사람, `had_assignee`와 로그인한 사람을 비교 |
| `progress`, `memberWorkloads` | `size`의 점수와 `status`로 합산 |

## 4. 공통 응답 형식

### 4.1 User

담당자, 등록한 사람, 바꾼 사람을 나타낸다. 이메일은 넣지 않는다.

| 필드 | 자료형 | null | 설명 |
|---|---|---|---|
| `id` | 정수 | X | 사용자 번호 |
| `name` | 글자 | O | 탈퇴한 사람은 `null` |
| `withdrawn` | 참거짓 | X | `true`이면 화면에 '탈퇴한 팀원'으로 표시 [정책9] |

### 4.2 TaskSummary

보드의 카드와 끝난 업무에 쓴다.

| 필드 | 자료형 | null | 설명 |
|---|---|---|---|
| `id` | 정수 | X | 업무 번호 |
| `title` | 글자 | X | 제목 |
| `status` | 글자 | X | [1.1](#11-주소와-값의-형식)의 상태 |
| `size` | 글자 | X | [1.1](#11-주소와-값의-형식)의 크기 |
| `dueDate` | 날짜 | O | `null`이면 '마감일 없음' |
| `assignee` | [User](#41-user) | O | `null`이면 '담당자 없음' |
| `daysLeft` | 정수 | O | 마감일까지 남은 날. 오늘 마감은 0, 2일 지연은 -2. 마감일이 없거나 끝난 업무는 `null` |
| `overdue` | 참거짓 | X | 지연 여부 [정책2] |
| `dueSoon` | 참거짓 | X | (B) 마감 임박 여부. `daysLeft`가 0~3일 때 `true` [F19] |
| `endedAt` | 시각 | O | 끝난 시각. 끝나지 않은 업무는 `null` |
| `createdAt` | 시각 | X | 등록한 시각 |
| `version` | 정수 | X | 업무를 바꿀 때 함께 보낼 값 |
| `availableActions` | [AvailableActions](#44-availableactions) | X | 로그인한 사람이 할 수 있는 행동 |

### 4.3 TaskDetail

TaskSummary의 모든 필드에 다음을 더한다. 업무를 등록하거나 바꾸는 API도 이 형식으로 답한다.

| 필드 | 자료형 | null | 설명 |
|---|---|---|---|
| `description` | 글자 | O | 설명 |
| `creator` | [User](#41-user) | X | 등록한 사람 |
| `histories` | 목록 | X | 변경 기록. 최신순. 없으면 빈 목록 |
| `histories[].id` | 정수 | X | 기록 번호 |
| `histories[].field` | 글자 | X | `ASSIGNEE`, `DUE_DATE`, `SIZE`, `STATUS` |
| `histories[].oldValue` | 글자 | O | 이전 상태, 크기, 마감일 |
| `histories[].newValue` | 글자 | O | 새 상태, 크기, 마감일 |
| `histories[].oldAssignee` | [User](#41-user) | O | 이전 담당자. `field`가 `ASSIGNEE`일 때만 씀 |
| `histories[].newAssignee` | [User](#41-user) | O | 새 담당자. `field`가 `ASSIGNEE`일 때만 씀 |
| `histories[].changedBy` | [User](#41-user) | X | 바꾼 사람 |
| `histories[].changedAt` | 시각 | X | 바꾼 시각 |

`field`에 맞는 칸이 `null`이면 '없음'이다.

**예시: 5번 업무 '발표 자료 만들기'를 담당자인 김하나가 볼 때**

```json
{
  "id": 5,
  "title": "발표 자료 만들기",
  "description": "10분 발표 분량으로 만든다. 설문 결과를 넣는다.",
  "status": "DOING",
  "size": "LARGE",
  "dueDate": "2026-06-26",
  "assignee": { "id": 1, "name": "김하나", "withdrawn": false },
  "creator": { "id": 2, "name": "박준서", "withdrawn": false },
  "daysLeft": 0,
  "overdue": false,
  "dueSoon": true,
  "endedAt": null,
  "createdAt": "2026-06-22T09:30:00Z",
  "version": 3,
  "availableActions": {
    "canEdit": true,
    "canClearAssignee": false,
    "canClearDueDate": false,
    "allowedStatuses": ["TODO", "REVIEW", "DONE", "PAUSED"],
    "canDiscard": true,
    "canDelete": false
  },
  "histories": [
    {
      "id": 12,
      "field": "STATUS",
      "oldValue": "TODO",
      "newValue": "DOING",
      "oldAssignee": null,
      "newAssignee": null,
      "changedBy": { "id": 1, "name": "김하나", "withdrawn": false },
      "changedAt": "2026-06-23T06:02:00Z"
    },
    {
      "id": 11,
      "field": "SIZE",
      "oldValue": "MEDIUM",
      "newValue": "LARGE",
      "oldAssignee": null,
      "newAssignee": null,
      "changedBy": { "id": 3, "name": "이서연", "withdrawn": false },
      "changedAt": "2026-06-22T09:45:00Z"
    },
    {
      "id": 10,
      "field": "ASSIGNEE",
      "oldValue": null,
      "newValue": null,
      "oldAssignee": null,
      "newAssignee": { "id": 1, "name": "김하나", "withdrawn": false },
      "changedBy": { "id": 3, "name": "이서연", "withdrawn": false },
      "changedAt": "2026-06-22T09:44:00Z"
    }
  ]
}
```

### 4.4 AvailableActions

화면이 버튼과 선택지를 정할 때 쓴다. 서버는 저장할 때 다시 확인한다.

| 필드 | 자료형 | null | `true`이거나 값이 있는 조건 |
|---|---|---|---|
| `canEdit` | 참거짓 | X | 완료·폐기한 업무가 아님. 제목, 설명, 담당자, 마감일, 크기에 적용 |
| `canClearAssignee` | 참거짓 | X | 상태가 `TODO` |
| `canClearDueDate` | 참거짓 | X | 상태가 `TODO`나 `REVIEW` |
| `allowedStatuses` | 글자 목록 | X | 내가 담당자일 때 고를 수 있는 상태. 폐기는 넣지 않음. 없으면 빈 목록 |
| `canDiscard` | 참거짓 | X | 끝나지 않은 업무의 담당자이거나, 담당자 없는 `TODO`를 등록한 사람 |
| `canDelete` | 참거짓 | X | (B) 담당자가 한 번도 없었던 `TODO`를 등록한 사람 |

| 업무 | 보는 사람 | `canEdit` | `allowedStatuses` | `canDiscard` | `canDelete` |
|---|---|---|---|---|---|
| 담당자 있는 `TODO` | 담당자 | `true` | `REVIEW`, `DOING` | `true` | `false` |
| `REVIEW` | 담당자 | `true` | `TODO`, `DOING` | `true` | `false` |
| `DOING` | 담당자 | `true` | `TODO`, `REVIEW`, `DONE`, `PAUSED` | `true` | `false` |
| `PAUSED` | 담당자 | `true` | `DOING` | `true` | `false` |
| 담당자 있는 끝나지 않은 업무 | 다른 팀원 | `true` | 없음 | `false` | `false` |
| 담당자 없는 `TODO` | 등록한 사람 | `true` | 없음 | `true` | 담당자가 한 번도 없었으면 `true` |
| 담당자 없는 `TODO` | 다른 팀원 | `true` | 없음 | `false` | `false` |
| `DONE` | 담당자 | `false` | `DOING` | `false` | `false` |
| `DONE` | 다른 팀원 | `false` | 없음 | `false` | `false` |
| `DISCARDED` | 모든 팀원 | `false` | 없음 | `false` | `false` |

`allowedStatuses`에 `DOING`이 있어도 `dueDate`가 `null`이면 화면은 D3에서 마감일을 먼저 받는다.

## 5. API 상세

### 5.1 CSRF 토큰 받기

`GET /api/auth/csrf`

- **쓰는 곳:** 모든 화면. 저장 요청을 보내기 전에 토큰이 없으면 부른다. 로그인하거나 로그아웃한 뒤에도 다시 받는다.
- **인증:** 불필요
- **요청:** 없음

**성공 204** 본문 없음. 화면이 읽을 수 있는 쿠키로 토큰을 보낸다.

```http
HTTP/1.1 204 No Content
Set-Cookie: XSRF-TOKEN=(토큰); Path=/; SameSite=Lax
```

**실패 500**

```json
{
  "code": "INTERNAL_ERROR",
  "message": "요청을 처리하지 못했습니다. 다시 시도해 주세요.",
  "fieldErrors": []
}
```

### 5.2 가입

`POST /api/auth/signup`

- **쓰는 곳:** S2의 [가입하기]. F01
- **인증:** 불필요
- **저장:** `users`에 추가

| Body | 자료형 | 필수 | 조건 |
|---|---|---|---|
| `email` | 글자 | O | 이메일 형식, 254자까지. 가입하지 않은 이메일 |
| `password` | 글자 | O | 8~64자. 영문, 숫자, 기호 |
| `passwordConfirm` | 글자 | O | `password`와 같음 |
| `name` | 글자 | O | 1~20자 |

```json
{
  "email": "hana@example.com",
  "password": "teamplan2026!",
  "passwordConfirm": "teamplan2026!",
  "name": "김하나"
}
```

**성공 201** 바로 로그인되며 JWT 쿠키를 함께 보낸다. 응답 형식은 [5.5](#55-내-정보와-팀-목록)와 같다.

```json
{
  "id": 1,
  "name": "김하나",
  "teams": []
}
```

**실패**

| 상태 코드 | code | 상황 |
|---|---|---|
| 400 | `VALIDATION_FAILED` | 빈칸, 형식이나 글자 수가 맞지 않음, 두 비밀번호가 다름 |
| 409 | `EMAIL_ALREADY_USED` | 대소문자만 다른 이메일도 같은 이메일로 봄 |

```json
{
  "code": "VALIDATION_FAILED",
  "message": "입력한 내용을 확인해 주세요.",
  "fieldErrors": [
    { "field": "passwordConfirm", "message": "비밀번호가 서로 다릅니다" }
  ]
}
```

```json
{
  "code": "EMAIL_ALREADY_USED",
  "message": "이미 가입한 이메일입니다.",
  "fieldErrors": [
    { "field": "email", "message": "이미 가입한 이메일입니다" }
  ]
}
```

### 5.3 로그인

`POST /api/auth/login`

- **쓰는 곳:** S1의 [로그인]. F02
- **인증:** 불필요
- **저장:** 틀리면 `attempt_limits`의 횟수를 올리고, 성공하면 그 행을 지움

| Body | 자료형 | 필수 | 조건 |
|---|---|---|---|
| `email` | 글자 | O | 이메일 형식 |
| `password` | 글자 | O | 빈칸만 확인. 길이가 맞지 않아도 틀린 비밀번호와 똑같이 답함 |

```json
{
  "email": "hana@example.com",
  "password": "teamplan2026!"
}
```

**성공 200** JWT 쿠키를 함께 보낸다. 만료일이 없는 쿠키라 브라우저를 닫으면 지워지고[정책7], 토큰은 12시간 뒤에 만료된다. 화면은 `teams`의 수에 따라 첫 화면을 연다. [정책6]

```http
Set-Cookie: access_token=(JWT); Path=/; HttpOnly; Secure; SameSite=Lax
```

```json
{
  "id": 1,
  "name": "김하나",
  "teams": [
    { "id": 1, "name": "캡스톤 3조" },
    { "id": 2, "name": "데이터 분석 스터디" }
  ]
}
```

쿠키 이름 `access_token`은 예시다. 로컬에서는 HTTPS를 쓰지 않으므로 `Secure`를 뺀다.

**실패**

| 상태 코드 | code | 상황 |
|---|---|---|
| 400 | `VALIDATION_FAILED` | 빈칸, 잘못된 이메일 형식. 틀린 횟수로 세지 않음 |
| 401 | `LOGIN_FAILED` | 이메일이나 비밀번호가 틀림. 1~4번째 |
| 429 | `TOO_MANY_ATTEMPTS` | 같은 IP에서 같은 이메일로 연속 5번째 틀림. 5분 동안은 맞는 비밀번호도 받지 않음 |

```json
{
  "code": "LOGIN_FAILED",
  "message": "이메일 또는 비밀번호가 맞지 않습니다.",
  "fieldErrors": []
}
```

```json
{
  "code": "TOO_MANY_ATTEMPTS",
  "message": "5번 연속 틀렸습니다. 5분 뒤에 다시 시도해 주세요.",
  "fieldErrors": []
}
```

### 5.4 로그아웃

`POST /api/auth/logout`

- **쓰는 곳:** 내 이름 메뉴의 [로그아웃]. F02
- **인증:** 불필요. 이미 만료된 상태에서도 성공으로 답한다.
- **요청:** 없음
- **저장:** `revoked_tokens`에 이 토큰의 번호와 만료 시각을 추가. 다른 기기의 로그인은 유지됨

**성공 204** 본문 없음. JWT 쿠키를 지운다.

**실패 403**

```json
{
  "code": "CSRF_INVALID",
  "message": "요청을 확인하지 못했습니다. 다시 시도해 주세요.",
  "fieldErrors": []
}
```

### 5.5 내 정보와 팀 목록

`GET /api/me`

- **쓰는 곳:** 새로고침했을 때 로그인 확인, S3의 팀 목록, 메뉴의 내 이름. F02, F05
- **인증:** 로그인
- **요청:** 없음

**성공 200**

| 필드 | 자료형 | null | 설명 |
|---|---|---|---|
| `id` | 정수 | X | 내 사용자 번호 |
| `name` | 글자 | X | 내 이름 |
| `teams` | 목록 | X | 내가 속한 팀. 먼저 참여한 순 (제안). 없으면 빈 목록 |
| `teams[].id` | 정수 | X | 팀 번호 |
| `teams[].name` | 글자 | X | 팀 이름 |

```json
{
  "id": 1,
  "name": "김하나",
  "teams": [
    { "id": 1, "name": "캡스톤 3조" },
    { "id": 2, "name": "데이터 분석 스터디" }
  ]
}
```

**실패 401** 화면은 S1을 연다.

```json
{
  "code": "UNAUTHENTICATED",
  "message": "로그인이 필요합니다.",
  "fieldErrors": []
}
```

### 5.6 팀 만들기

`POST /api/teams`

- **쓰는 곳:** S3의 [팀 만들기]. F03
- **인증:** 로그인
- **저장:** `teams`와 `team_members`에 함께 추가. 만든 사람이 팀장이자 팀원이 됨

| Body | 자료형 | 필수 | 조건 |
|---|---|---|---|
| `name` | 글자 | O | 1~30자 |

```json
{ "name": "캡스톤 3조" }
```

**성공 201**

| 필드 | 자료형 | null | 설명 |
|---|---|---|---|
| `id` | 정수 | X | 만든 팀의 번호 |
| `name` | 글자 | X | 팀 이름 |
| `joinCode` | 글자 | X | 팀원에게 알려 줄 참여 코드 8자리 |

```json
{
  "id": 1,
  "name": "캡스톤 3조",
  "joinCode": "K7M4XQ9T"
}
```

**실패 400**

```json
{
  "code": "VALIDATION_FAILED",
  "message": "입력한 내용을 확인해 주세요.",
  "fieldErrors": [
    { "field": "name", "message": "팀 이름은 30자까지 쓸 수 있습니다" }
  ]
}
```

### 5.7 코드로 팀 참여

`POST /api/teams/join`

- **쓰는 곳:** S3의 [참여하기]. F04
- **인증:** 로그인
- **저장:** `team_members`에 추가. 틀리면 `attempt_limits`의 횟수를 올리고, 맞으면 그 행을 지움

| Body | 자료형 | 필수 | 조건 |
|---|---|---|---|
| `joinCode` | 글자 | O | 빈칸이 아님. 소문자로 입력해도 받고 앞뒤 공백을 뺌 (제안) |

```json
{ "joinCode": "K7M4XQ9T" }
```

**성공 201** 새로 참여함. **성공 200** 이미 참여한 팀이라 추가하지 않음.

| 필드 | 자료형 | null | 설명 |
|---|---|---|---|
| `alreadyMember` | 참거짓 | X | `true`이면 "이미 참여한 팀입니다"와 [팀으로 가기]를 표시 |
| `team` | 객체 | X | 코드에 맞는 팀 |
| `team.id` | 정수 | X | 팀 번호 |
| `team.name` | 글자 | X | 팀 이름 |

```json
{
  "alreadyMember": false,
  "team": { "id": 1, "name": "캡스톤 3조" }
}
```

**실패**

| 상태 코드 | code | 상황 |
|---|---|---|
| 400 | `VALIDATION_FAILED` | 빈칸. 틀린 횟수로 세지 않음 |
| 400 | `JOIN_CODE_NOT_FOUND` | 맞는 팀이 없음. 8자리가 아닌 코드도 같음. 1~4번째 |
| 429 | `TOO_MANY_ATTEMPTS` | 같은 계정으로 연속 5번째 틀림. 5분 동안 맞는 코드도 받지 않음 |

```json
{
  "code": "JOIN_CODE_NOT_FOUND",
  "message": "참여 코드에 맞는 팀이 없습니다. 코드를 다시 확인해 주세요.",
  "fieldErrors": [
    { "field": "joinCode", "message": "참여 코드에 맞는 팀이 없습니다. 코드를 다시 확인해 주세요" }
  ]
}
```

### 5.8 팀과 팀원 보기

`GET /api/teams/{teamId}`

- **쓰는 곳:** 메뉴의 팀 이름, D1과 P1의 담당자 목록, S5의 담당자 필터, S4·S5·D1·P1의 같은 이름 안내. F06, F08, F15
- **인증:** 팀원

| Path | 자료형 | 필수 | 설명 |
|---|---|---|---|
| `teamId` | 정수 | O | 팀 번호 |

**성공 200**

| 필드 | 자료형 | null | 설명 |
|---|---|---|---|
| `id` | 정수 | X | 팀 번호 |
| `name` | 글자 | X | 팀 이름 |
| `members` | 목록 | X | 지금 팀원. 탈퇴한 사람은 넣지 않음. 이름순 (제안) |
| `members[].id` | 정수 | X | 사용자 번호. 담당자를 정할 때 `assigneeId`로 보냄 |
| `members[].name` | 글자 | X | 이름 |

```json
{
  "id": 1,
  "name": "캡스톤 3조",
  "members": [
    { "id": 1, "name": "김하나" },
    { "id": 2, "name": "박준서" },
    { "id": 3, "name": "이서연" }
  ]
}
```

맡은 업무가 있는 '탈퇴한 팀원'은 [5.12](#512-팀-전체-업무)의 `assignee`에서 찾아 담당자 필터에 더한다. [정책9]

**실패 404**

```json
{
  "code": "TEAM_NOT_FOUND",
  "message": "볼 수 없는 팀입니다.",
  "fieldErrors": []
}
```

### 5.9 참여 코드 보기

`GET /api/teams/{teamId}/join-code`

- **쓰는 곳:** D2. 팀장이 아니어도 볼 수 있다. F03 [권한5]
- **인증:** 팀원

| Path | 자료형 | 필수 | 설명 |
|---|---|---|---|
| `teamId` | 정수 | O | 팀 번호 |

**성공 200**

| 필드 | 자료형 | null | 설명 |
|---|---|---|---|
| `joinCode` | 글자 | X | 참여 코드 8자리 |

```json
{ "joinCode": "K7M4XQ9T" }
```

**실패 404**

```json
{
  "code": "TEAM_NOT_FOUND",
  "message": "볼 수 없는 팀입니다.",
  "fieldErrors": []
}
```

### 5.10 업무 등록

`POST /api/teams/{teamId}/tasks`

- **쓰는 곳:** D1의 [등록]. F06
- **인증:** 팀원
- **저장:** `tasks`에 `TODO`로 추가. 등록한 사람은 로그인한 사용자다. 담당자를 정했으면 `had_assignee`를 `TRUE`로 저장. 변경 기록은 남기지 않음

| Path | 자료형 | 필수 | 설명 |
|---|---|---|---|
| `teamId` | 정수 | O | 팀 번호 |

| Body | 자료형 | 필수 | 기본값 | 조건 |
|---|---|---|---|---|
| `title` | 글자 | O | | 1~100자 |
| `description` | 글자 | X | `null` | 2,000자까지 |
| `assigneeId` | 정수 | X | `null` | 탈퇴하지 않은 그 팀의 팀원 |
| `dueDate` | 날짜 | X | `null` | 지난 날짜도 허용 |
| `size` | 글자 | X | `MEDIUM` | `SMALL`, `MEDIUM`, `LARGE` |

```json
{
  "title": "참고 서비스 조사",
  "description": "비슷한 서비스 세 개를 비교한다.",
  "assigneeId": null,
  "dueDate": null,
  "size": "MEDIUM"
}
```

**성공 201** [TaskDetail](#43-taskdetail)

```json
{
  "id": 10,
  "title": "참고 서비스 조사",
  "description": "비슷한 서비스 세 개를 비교한다.",
  "status": "TODO",
  "size": "MEDIUM",
  "dueDate": null,
  "assignee": null,
  "creator": { "id": 1, "name": "김하나", "withdrawn": false },
  "daysLeft": null,
  "overdue": false,
  "dueSoon": false,
  "endedAt": null,
  "createdAt": "2026-06-24T02:00:00Z",
  "version": 0,
  "availableActions": {
    "canEdit": true,
    "canClearAssignee": true,
    "canClearDueDate": true,
    "allowedStatuses": [],
    "canDiscard": true,
    "canDelete": true
  },
  "histories": []
}
```

**실패**

| 상태 코드 | code | 상황 |
|---|---|---|
| 400 | `VALIDATION_FAILED` | 제목이 비었거나 너무 긺, 설명이 너무 긺, 없는 날짜나 크기 |
| 400 | `INVALID_ASSIGNEE` | 담당자가 그 팀의 팀원이 아니거나 탈퇴함 |
| 404 | `TEAM_NOT_FOUND` | 팀원이 아님 |

```json
{
  "code": "INVALID_ASSIGNEE",
  "message": "담당자로 정할 수 없는 사람입니다.",
  "fieldErrors": [
    { "field": "assigneeId", "message": "담당자로 정할 수 없는 사람입니다" }
  ]
}
```

### 5.11 내 업무

`GET /api/teams/{teamId}/tasks/my`

- **쓰는 곳:** S4의 보드와 끝난 업무. F12
- **인증:** 팀원

| Path | 자료형 | 필수 | 설명 |
|---|---|---|---|
| `teamId` | 정수 | O | 팀 번호 |

**성공 200**

| 필드 | 자료형 | null | 설명 |
|---|---|---|---|
| `today` | 날짜 | X | 지연을 계산한 한국 날짜 |
| `tasks` | [TaskSummary](#42-tasksummary) 목록 | X | 내가 담당한 업무. 없으면 빈 목록 |

목록의 순서는 남은 업무가 먼저, 끝난 업무가 다음이다. 화면은 이 순서를 유지하며 상태별 열로 나눈다.
- **남은 업무:** 마감일이 빠른 순, 마감일이 없으면 뒤, 같으면 먼저 등록한 순
- **끝난 업무:** 최근에 끝난 순. 모두 보내고, 처음에 5개만 보여 주는 일은 화면이 한다.

예시에는 김하나의 업무 중 두 건만 적었다.

```json
{
  "today": "2026-06-26",
  "tasks": [
    {
      "id": 3,
      "title": "설문 정리",
      "status": "DOING",
      "size": "SMALL",
      "dueDate": "2026-06-24",
      "assignee": { "id": 1, "name": "김하나", "withdrawn": false },
      "daysLeft": -2,
      "overdue": true,
      "dueSoon": false,
      "endedAt": null,
      "createdAt": "2026-06-20T01:00:00Z",
      "version": 1,
      "availableActions": {
        "canEdit": true,
        "canClearAssignee": false,
        "canClearDueDate": false,
        "allowedStatuses": ["TODO", "REVIEW", "DONE", "PAUSED"],
        "canDiscard": true,
        "canDelete": false
      }
    },
    {
      "id": 1,
      "title": "주제 정하기",
      "status": "DONE",
      "size": "MEDIUM",
      "dueDate": "2026-06-12",
      "assignee": { "id": 1, "name": "김하나", "withdrawn": false },
      "daysLeft": null,
      "overdue": false,
      "dueSoon": false,
      "endedAt": "2026-06-12T08:30:00Z",
      "createdAt": "2026-06-09T01:00:00Z",
      "version": 2,
      "availableActions": {
        "canEdit": false,
        "canClearAssignee": false,
        "canClearDueDate": false,
        "allowedStatuses": ["DOING"],
        "canDiscard": false,
        "canDelete": false
      }
    }
  ]
}
```

**실패 404**

```json
{
  "code": "TEAM_NOT_FOUND",
  "message": "볼 수 없는 팀입니다.",
  "fieldErrors": []
}
```

### 5.12 팀 전체 업무

`GET /api/teams/{teamId}/tasks`

- **쓰는 곳:** S5의 진행률, 팀원별 업무량(B), 담당자 필터, 보드. F13, F14, F15, F16, F19
- **인증:** 팀원

| Path | 자료형 | 필수 | 설명 |
|---|---|---|---|
| `teamId` | 정수 | O | 팀 번호 |

**성공 200**

| 필드 | 자료형 | null | 설명 |
|---|---|---|---|
| `today` | 날짜 | X | 지연을 계산한 한국 날짜 |
| `tasks` | [TaskSummary](#42-tasksummary) 목록 | X | 팀의 모든 업무. 순서는 [5.11](#511-내-업무)과 같음 |
| `progress` | 객체 | X | 팀 진행률. 필터와 상관없이 팀 전체 기준 |
| `progress.donePoints` | 정수 | X | 완료한 업무의 점수 |
| `progress.totalPoints` | 정수 | X | 폐기를 뺀 모든 업무의 점수 |
| `progress.percent` | 소수 | O | 소수점 한 자리까지 반올림. `totalPoints`가 0이면 `null`이고 '진행할 업무 없음'으로 표시 |
| `memberWorkloads` | 목록 | X | (B) 팀원별 업무량. 이름순. 업무가 없는 팀원도 넣고, 탈퇴한 사람은 맡은 업무가 있을 때만 넣음 |
| `memberWorkloads[].member` | [User](#41-user) | X | 팀원 |
| `memberWorkloads[].totalCount` | 정수 | X | 폐기를 뺀 업무 수 |
| `memberWorkloads[].totalPoints` | 정수 | X | 폐기를 뺀 업무 점수 |
| `memberWorkloads[].remainingCount` | 정수 | X | 그중 완료하지 않은 업무 수 |
| `memberWorkloads[].remainingPoints` | 정수 | X | 그중 완료하지 않은 업무 점수 |

예시의 진행률과 업무량은 프로토타입의 업무 14개로 계산했고, `tasks`에는 한 건만 적었다.

```json
{
  "today": "2026-06-26",
  "progress": {
    "donePoints": 6,
    "totalPoints": 20,
    "percent": 30.0
  },
  "memberWorkloads": [
    {
      "member": { "id": 1, "name": "김하나", "withdrawn": false },
      "totalCount": 4,
      "totalPoints": 7,
      "remainingCount": 3,
      "remainingPoints": 5
    },
    {
      "member": { "id": 2, "name": "박준서", "withdrawn": false },
      "totalCount": 2,
      "totalPoints": 5,
      "remainingCount": 1,
      "remainingPoints": 2
    },
    {
      "member": { "id": 3, "name": "이서연", "withdrawn": false },
      "totalCount": 3,
      "totalPoints": 5,
      "remainingCount": 2,
      "remainingPoints": 4
    }
  ],
  "tasks": [
    {
      "id": 4,
      "title": "인터뷰 질문 작성",
      "status": "PAUSED",
      "size": "MEDIUM",
      "dueDate": "2026-06-25",
      "assignee": { "id": 2, "name": "박준서", "withdrawn": false },
      "daysLeft": -1,
      "overdue": true,
      "dueSoon": false,
      "endedAt": null,
      "createdAt": "2026-06-20T06:00:00Z",
      "version": 2,
      "availableActions": {
        "canEdit": true,
        "canClearAssignee": false,
        "canClearDueDate": false,
        "allowedStatuses": [],
        "canDiscard": false,
        "canDelete": false
      }
    }
  ]
}
```

**실패 404**

```json
{
  "code": "TEAM_NOT_FOUND",
  "message": "볼 수 없는 팀입니다.",
  "fieldErrors": []
}
```

### 5.13 업무 상세

`GET /api/teams/{teamId}/tasks/{taskId}`

- **쓰는 곳:** P1을 열 때, 업무 주소로 바로 들어왔을 때. F07, F09
- **인증:** 팀원

| Path | 자료형 | 필수 | 설명 |
|---|---|---|---|
| `teamId` | 정수 | O | 팀 번호 |
| `taskId` | 정수 | O | 업무 번호 |

**성공 200** [TaskDetail](#43-taskdetail). 5번 업무의 전체 예시는 4.3에 있다.

**실패 404** 다른 팀의 업무, 없는 업무, 삭제된 업무에 똑같이 답한다.

```json
{
  "code": "TASK_NOT_FOUND",
  "message": "볼 수 없는 업무입니다.",
  "fieldErrors": []
}
```

### 5.14 제목·설명 수정

`PATCH /api/teams/{teamId}/tasks/{taskId}`

- **쓰는 곳:** P1의 [수정] → [저장]. F07
- **인증:** 팀원 누구나
- **저장:** `tasks.title`, `tasks.description`. 변경 기록은 남기지 않음

Path는 [5.13](#513-업무-상세)과 같다.

| Body | 자료형 | 필수 | 조건 |
|---|---|---|---|
| `version` | 정수 | O | 수정을 시작할 때의 버전 |
| `title` | 글자 | X | 1~100자. 보내지 않거나 `null`이면 바꾸지 않음 |
| `description` | 글자 | X | 2,000자까지. 보내지 않거나 `null`이면 바꾸지 않음. 비우려면 `""` |

`title`과 `description` 중 하나는 있어야 한다. 다른 팀원이 바꾼 항목을 덮어쓰지 않도록 **바꾼 항목만** 보낸다. [정책3]

```json
{
  "version": 3,
  "title": "발표 자료 완성하기"
}
```

**성공 200** [TaskDetail](#43-taskdetail) 전체를 보낸다. 예시에는 바뀐 필드만 적었다.

```json
{
  "id": 5,
  "title": "발표 자료 완성하기",
  "version": 4
}
```

**실패**

| 상태 코드 | code | 상황 |
|---|---|---|
| 400 | `VALIDATION_FAILED` | 제목이 비었거나 너무 긺, 설명이 너무 긺, 바꿀 항목이 없음 |
| 400 | `TASK_NOT_EDITABLE` | 완료하거나 폐기한 업무 |
| 404 | `TASK_NOT_FOUND` | 볼 수 없는 업무 |
| 409 | `TASK_VERSION_CONFLICT` | 다른 사람이 먼저 바꿈 |

버전이 다르면 최신 업무를 `latestTask`에 담는다. 화면은 D5를 열고, 다시 저장할 때 `latestTask.version`을 보낸다. `latestTask`에는 TaskDetail 전체를 담지만 예시에는 일부만 적었다.

```json
{
  "code": "TASK_VERSION_CONFLICT",
  "message": "다른 팀원이 먼저 이 업무를 바꿨습니다.",
  "fieldErrors": [],
  "latestTask": {
    "id": 5,
    "title": "발표 자료 만들기",
    "dueDate": "2026-06-27",
    "version": 4
  }
}
```

### 5.15 담당자 변경

`PUT /api/teams/{teamId}/tasks/{taskId}/assignee`

- **쓰는 곳:** P1의 담당자. 고르면 바로 저장. F08
- **인증:** 팀원 누구나
- **저장:** `tasks.assignee_id`와 `ASSIGNEE` 기록 1건. 담당자를 정하면 `had_assignee`를 `TRUE`로 바꾸고, 비워도 되돌리지 않음

Path는 [5.13](#513-업무-상세)과 같다.

| Body | 자료형 | 필수 | 조건 |
|---|---|---|---|
| `version` | 정수 | O | 화면이 가진 버전 |
| `assigneeId` | 정수 또는 `null` | O | 탈퇴하지 않은 그 팀의 팀원. `null`이면 비움. `TODO`에서만 비울 수 있음 |

`assigneeId`를 빠뜨리면 비우는 것으로 보지 않고 400으로 답한다.

```json
{
  "version": 3,
  "assigneeId": 2
}
```

**성공 200** [TaskDetail](#43-taskdetail) 전체를 보낸다. 예시에는 바뀐 필드만 적었다. 기록도 새로 생긴 한 건만 적었다. 이제 김하나는 담당자가 아니므로 상태를 바꿀 수 없다.

```json
{
  "id": 5,
  "assignee": { "id": 2, "name": "박준서", "withdrawn": false },
  "version": 4,
  "availableActions": {
    "canEdit": true,
    "canClearAssignee": false,
    "canClearDueDate": false,
    "allowedStatuses": [],
    "canDiscard": false,
    "canDelete": false
  },
  "histories": [
    {
      "id": 20,
      "field": "ASSIGNEE",
      "oldValue": null,
      "newValue": null,
      "oldAssignee": { "id": 1, "name": "김하나", "withdrawn": false },
      "newAssignee": { "id": 2, "name": "박준서", "withdrawn": false },
      "changedBy": { "id": 1, "name": "김하나", "withdrawn": false },
      "changedAt": "2026-06-26T01:00:00Z"
    }
  ]
}
```

**실패**

| 상태 코드 | code | 상황 |
|---|---|---|
| 400 | `VALIDATION_FAILED` | 필드가 빠졌거나 자료형이 다름 |
| 400 | `INVALID_ASSIGNEE` | 그 팀의 팀원이 아니거나 탈퇴함 |
| 400 | `ASSIGNEE_REQUIRED` | 검토 중, 진행 중, 중단인 업무의 담당자를 비움 |
| 400 | `TASK_NOT_EDITABLE` | 완료하거나 폐기한 업무 |
| 404 | `TASK_NOT_FOUND` | 볼 수 없는 업무 |
| 409 | `TASK_VERSION_CONFLICT` | 다른 사람이 먼저 바꿈. 형식은 [5.14](#514-제목설명-수정)와 같음 |

```json
{
  "code": "ASSIGNEE_REQUIRED",
  "message": "이 상태에서는 담당자가 필요합니다. 비우려면 담당자가 먼저 '할 일'로 되돌려야 합니다.",
  "fieldErrors": []
}
```

### 5.16 마감일 변경

`PUT /api/teams/{teamId}/tasks/{taskId}/due-date`

- **쓰는 곳:** P1의 마감일과 [비우기]. F08
- **인증:** 팀원 누구나
- **저장:** `tasks.due_date`와 `DUE_DATE` 기록 1건

Path는 [5.13](#513-업무-상세)과 같다.

| Body | 자료형 | 필수 | 조건 |
|---|---|---|---|
| `version` | 정수 | O | 화면이 가진 버전 |
| `dueDate` | 날짜 또는 `null` | O | 지난 날짜도 허용. `null`이면 비움. `TODO`와 `REVIEW`에서만 비울 수 있음 |

`dueDate`를 빠뜨리면 비우는 것으로 보지 않고 400으로 답한다.

```json
{
  "version": 3,
  "dueDate": "2026-06-28"
}
```

**성공 200** [TaskDetail](#43-taskdetail) 전체를 보낸다. 예시에는 바뀐 필드와 새 기록만 적었다.

```json
{
  "id": 5,
  "dueDate": "2026-06-28",
  "daysLeft": 2,
  "overdue": false,
  "dueSoon": true,
  "version": 4,
  "histories": [
    {
      "id": 20,
      "field": "DUE_DATE",
      "oldValue": "2026-06-26",
      "newValue": "2026-06-28",
      "oldAssignee": null,
      "newAssignee": null,
      "changedBy": { "id": 1, "name": "김하나", "withdrawn": false },
      "changedAt": "2026-06-26T01:00:00Z"
    }
  ]
}
```

**실패**

| 상태 코드 | code | 상황 |
|---|---|---|
| 400 | `VALIDATION_FAILED` | 필드가 빠졌거나 없는 날짜 |
| 400 | `DUE_DATE_REQUIRED` | 진행 중이나 중단인 업무의 마감일을 비움 |
| 400 | `TASK_NOT_EDITABLE` | 완료하거나 폐기한 업무 |
| 404 | `TASK_NOT_FOUND` | 볼 수 없는 업무 |
| 409 | `TASK_VERSION_CONFLICT` | 다른 사람이 먼저 바꿈. 형식은 [5.14](#514-제목설명-수정)와 같음 |

```json
{
  "code": "DUE_DATE_REQUIRED",
  "message": "이 상태에서는 마감일이 필요합니다. 다른 날짜로 바꿀 수 있습니다.",
  "fieldErrors": []
}
```

### 5.17 크기 변경

`PUT /api/teams/{teamId}/tasks/{taskId}/size`

- **쓰는 곳:** P1의 크기. 고르면 바로 저장. F08
- **인증:** 팀원 누구나
- **저장:** `tasks.size`와 `SIZE` 기록 1건

Path는 [5.13](#513-업무-상세)과 같다.

| Body | 자료형 | 필수 | 조건 |
|---|---|---|---|
| `version` | 정수 | O | 화면이 가진 버전 |
| `size` | 글자 | O | `SMALL`, `MEDIUM`, `LARGE` |

```json
{
  "version": 3,
  "size": "MEDIUM"
}
```

**성공 200** [TaskDetail](#43-taskdetail) 전체를 보낸다. 예시에는 바뀐 필드와 새 기록만 적었다.

```json
{
  "id": 5,
  "size": "MEDIUM",
  "version": 4,
  "histories": [
    {
      "id": 20,
      "field": "SIZE",
      "oldValue": "LARGE",
      "newValue": "MEDIUM",
      "oldAssignee": null,
      "newAssignee": null,
      "changedBy": { "id": 1, "name": "김하나", "withdrawn": false },
      "changedAt": "2026-06-26T01:00:00Z"
    }
  ]
}
```

**실패**

| 상태 코드 | code | 상황 |
|---|---|---|
| 400 | `VALIDATION_FAILED` | 없는 크기 |
| 400 | `TASK_NOT_EDITABLE` | 완료하거나 폐기한 업무 |
| 404 | `TASK_NOT_FOUND` | 볼 수 없는 업무 |
| 409 | `TASK_VERSION_CONFLICT` | 다른 사람이 먼저 바꿈. 형식은 [5.14](#514-제목설명-수정)와 같음 |

```json
{
  "code": "TASK_NOT_EDITABLE",
  "message": "완료하거나 폐기한 업무는 수정할 수 없습니다.",
  "fieldErrors": []
}
```

### 5.18 상태 변경

`PUT /api/teams/{teamId}/tasks/{taskId}/status`

- **쓰는 곳:** S4와 P1의 상태 메뉴, D3의 [저장하고 진행 중으로]. F10
- **인증:** 팀원이면서 담당자. 팀장이라도 담당자가 아니면 바꿀 수 없음 [권한3]
- **저장:** `tasks.status`와 `STATUS` 기록 1건. 마감일도 바뀌면 `tasks.due_date`와 `DUE_DATE` 기록 1건을 함께 저장

Path는 [5.13](#513-업무-상세)과 같다.

| Body | 자료형 | 필수 | 조건 |
|---|---|---|---|
| `version` | 정수 | O | 화면이 가진 버전 |
| `status` | 글자 | O | 아래 표에서 허용하는 상태. `DISCARDED`는 [5.19](#519-폐기)로만 바꿈 |
| `dueDate` | 날짜 | X | D3에서 입력한 마감일. `TODO`나 `REVIEW`를 `DOING`으로 바꿀 때만 보냄. 지난 날짜도 허용 |

| 현재 상태 | 바꿀 수 있는 상태 |
|---|---|
| `TODO` | `REVIEW`, `DOING` |
| `REVIEW` | `TODO`, `DOING` |
| `DOING` | `TODO`, `REVIEW`, `DONE`, `PAUSED` |
| `PAUSED` | `DOING` |
| `DONE` | `DOING` |
| `DISCARDED` | 없음 |

마감일이 없는 9번 업무를 진행 중으로 바꾸는 예다.

```json
{
  "version": 0,
  "status": "DOING",
  "dueDate": "2026-06-30"
}
```

**성공 200** [TaskDetail](#43-taskdetail) 전체를 보낸다. 예시에는 바뀐 필드와 새 기록만 적었다. 한 번에 저장하므로 버전은 1만 오른다.

```json
{
  "id": 9,
  "status": "DOING",
  "dueDate": "2026-06-30",
  "daysLeft": 4,
  "overdue": false,
  "dueSoon": false,
  "version": 1,
  "availableActions": {
    "canEdit": true,
    "canClearAssignee": false,
    "canClearDueDate": false,
    "allowedStatuses": ["TODO", "REVIEW", "DONE", "PAUSED"],
    "canDiscard": true,
    "canDelete": false
  },
  "histories": [
    {
      "id": 21,
      "field": "STATUS",
      "oldValue": "TODO",
      "newValue": "DOING",
      "oldAssignee": null,
      "newAssignee": null,
      "changedBy": { "id": 1, "name": "김하나", "withdrawn": false },
      "changedAt": "2026-06-26T01:00:00Z"
    },
    {
      "id": 20,
      "field": "DUE_DATE",
      "oldValue": null,
      "newValue": "2026-06-30",
      "oldAssignee": null,
      "newAssignee": null,
      "changedBy": { "id": 1, "name": "김하나", "withdrawn": false },
      "changedAt": "2026-06-26T01:00:00Z"
    }
  ]
}
```

**실패**

| 상태 코드 | code | 상황 |
|---|---|---|
| 400 | `VALIDATION_FAILED` | 없는 상태나 날짜, 보낼 수 없는 때에 `dueDate`를 보냄 |
| 400 | `ASSIGNEE_REQUIRED` | 담당자 없는 할 일. 담당자가 없으므로 403 대신 이 이유를 알림 |
| 400 | `INVALID_STATUS_TRANSITION` | 표에 없는 변경, 지금과 같은 상태, `DISCARDED`를 보냄 |
| 400 | `DUE_DATE_REQUIRED` | 마감일 없이 `DOING`으로 바꿈 |
| 403 | `NOT_ASSIGNEE` | 담당자가 아님 |
| 404 | `TASK_NOT_FOUND` | 볼 수 없는 업무 |
| 409 | `TASK_VERSION_CONFLICT` | 다른 사람이 먼저 바꿈. 형식은 [5.14](#514-제목설명-수정)와 같음 |

```json
{
  "code": "NOT_ASSIGNEE",
  "message": "상태 변경과 폐기는 담당자만 할 수 있습니다.",
  "fieldErrors": []
}
```

```json
{
  "code": "DUE_DATE_REQUIRED",
  "message": "진행 중으로 바꾸려면 마감일이 필요합니다.",
  "fieldErrors": [
    { "field": "dueDate", "message": "마감일을 입력해 주세요" }
  ]
}
```

### 5.19 폐기

`POST /api/teams/{teamId}/tasks/{taskId}/discard`

- **쓰는 곳:** P1의 [폐기] → D4의 [폐기]. 확인은 화면이 받는다. F11 [정책4]
- **인증:** 팀원이면서 담당자 [권한3]. 담당자 없는 할 일은 등록한 사람 [권한4]
- **저장:** `tasks.status`를 `DISCARDED`로 바꾸고 `STATUS` 기록 1건을 추가. 되돌릴 수 없음

Path는 [5.13](#513-업무-상세)과 같다.

| Body | 자료형 | 필수 | 조건 |
|---|---|---|---|
| `version` | 정수 | O | 화면이 가진 버전 |

```json
{ "version": 0 }
```

**성공 200** [TaskDetail](#43-taskdetail) 전체를 보낸다. 예시에는 김하나가 등록한 10번 업무에서 바뀐 필드만 적었다.

```json
{
  "id": 10,
  "status": "DISCARDED",
  "endedAt": "2026-06-26T01:00:00Z",
  "version": 1,
  "availableActions": {
    "canEdit": false,
    "canClearAssignee": false,
    "canClearDueDate": false,
    "allowedStatuses": [],
    "canDiscard": false,
    "canDelete": false
  },
  "histories": [
    {
      "id": 20,
      "field": "STATUS",
      "oldValue": "TODO",
      "newValue": "DISCARDED",
      "oldAssignee": null,
      "newAssignee": null,
      "changedBy": { "id": 1, "name": "김하나", "withdrawn": false },
      "changedAt": "2026-06-26T01:00:00Z"
    }
  ]
}
```

**실패**

| 상태 코드 | code | 상황 |
|---|---|---|
| 400 | `VALIDATION_FAILED` | `version`이 없음 |
| 400 | `INVALID_STATUS_TRANSITION` | 이미 완료하거나 폐기한 업무 |
| 403 | `NOT_ASSIGNEE` | 담당자가 있는데 담당자가 아님. 등록한 사람도 같음 |
| 403 | `NOT_CREATOR` | 담당자가 없는데 등록한 사람이 아님 |
| 404 | `TASK_NOT_FOUND` | 볼 수 없는 업무 |
| 409 | `TASK_VERSION_CONFLICT` | 확인하는 사이 다른 사람이 바꿈. 형식은 [5.14](#514-제목설명-수정)와 같음 |

```json
{
  "code": "NOT_CREATOR",
  "message": "담당자가 없는 업무는 등록한 사람만 폐기할 수 있습니다.",
  "fieldErrors": []
}
```

### 5.20 업무 삭제 (B)

`DELETE /api/teams/{teamId}/tasks/{taskId}?version={version}`

- **쓰는 곳:** P1의 [삭제] → D7의 [삭제]. F17 [정책4]
- **인증:** 팀원이면서 등록한 사람 [권한4]
- **저장:** `task_histories`의 기록을 먼저, `tasks`의 업무를 다음에 지우고 함께 확정

Path는 [5.13](#513-업무-상세)과 같다.

| Query | 자료형 | 필수 | 조건 |
|---|---|---|---|
| `version` | 정수 | O | 화면이 가진 버전. DELETE 요청에는 본문을 쓰지 않으므로 주소로 보냄 |

**성공 204** 본문 없음.

**실패**

| 상태 코드 | code | 상황 |
|---|---|---|
| 400 | `VALIDATION_FAILED` | `version`이 없음 |
| 400 | `TASK_NOT_DELETABLE` | '할 일'이 아니거나 담당자가 한 번이라도 있었음 |
| 403 | `NOT_CREATOR` | 등록한 사람이 아님 |
| 404 | `TASK_NOT_FOUND` | 볼 수 없는 업무 |
| 409 | `TASK_VERSION_CONFLICT` | 확인하는 사이 다른 사람이 바꿈. 형식은 [5.14](#514-제목설명-수정)와 같음 |

```json
{
  "code": "TASK_NOT_DELETABLE",
  "message": "담당자가 있었던 업무는 삭제할 수 없습니다. 대신 폐기해 주세요.",
  "fieldErrors": []
}
```

### 5.21 비밀번호 재설정 링크 요청 (B)

`POST /api/auth/password-reset`

- **쓰는 곳:** S6의 [재설정 링크 받기]. F18
- **인증:** 불필요
- **저장:** 가입한 이메일이면 `password_reset_tokens`에 추가하고 링크를 메일로 보냄

| Body | 자료형 | 필수 | 조건 |
|---|---|---|---|
| `email` | 글자 | O | 이메일 형식 |

```json
{ "email": "hana@example.com" }
```

**성공 204** 본문 없음. **가입하지 않은 이메일에도 똑같이 답한다.** 화면은 "가입한 이메일이라면 재설정 링크를 보냈습니다"로 안내한다.

**실패 400**

```json
{
  "code": "VALIDATION_FAILED",
  "message": "입력한 내용을 확인해 주세요.",
  "fieldErrors": [
    { "field": "email", "message": "이메일 형식을 확인해 주세요" }
  ]
}
```

### 5.22 재설정 링크 확인 (B)

`POST /api/auth/password-reset/verify`

- **쓰는 곳:** S7을 열 때. 쓸 수 없는 링크이면 입력칸 대신 안내를 보여 준다. F18
- **인증:** 불필요
- **저장:** 없음. 확인해도 링크를 쓴 것으로 처리하지 않음

| Body | 자료형 | 필수 | 조건 |
|---|---|---|---|
| `token` | 글자 | O | 메일로 받은 링크에 담긴 값. 서버 주소 기록에 남지 않도록 본문으로 보냄 |

```json
{ "token": "링크에 담긴 값" }
```

**성공 204** 본문 없음.

**실패**

| 상태 코드 | code | 상황 |
|---|---|---|
| 400 | `VALIDATION_FAILED` | `token`이 없음 |
| 400 | `RESET_LINK_INVALID` | 24시간이 지났거나, 이미 썼거나, 없는 링크. 구분하지 않음 |

```json
{
  "code": "RESET_LINK_INVALID",
  "message": "더 이상 쓸 수 없는 링크입니다.",
  "fieldErrors": []
}
```

### 5.23 새 비밀번호 저장 (B)

`POST /api/auth/password-reset/confirm`

- **쓰는 곳:** S7의 [비밀번호 변경]. F18
- **인증:** 불필요
- **저장:** `users.password_hash`와 `password_reset_tokens.used_at`을 함께 저장

| Body | 자료형 | 필수 | 조건 |
|---|---|---|---|
| `token` | 글자 | O | 메일로 받은 링크에 담긴 값 |
| `password` | 글자 | O | 8~64자. 영문, 숫자, 기호 |
| `passwordConfirm` | 글자 | O | `password`와 같음 |

```json
{
  "token": "링크에 담긴 값",
  "password": "newplan2026!",
  "passwordConfirm": "newplan2026!"
}
```

**성공 204** 본문 없음. 로그인하지 않으며, 화면은 S1로 이동한다.

**실패**

| 상태 코드 | code | 상황 |
|---|---|---|
| 400 | `VALIDATION_FAILED` | 비밀번호 조건 미달, 두 비밀번호가 다름. 링크는 계속 쓸 수 있음 |
| 400 | `RESET_LINK_INVALID` | 입력하는 사이 만료됐거나 이미 쓴 링크 |

```json
{
  "code": "VALIDATION_FAILED",
  "message": "입력한 내용을 확인해 주세요.",
  "fieldErrors": [
    { "field": "password", "message": "비밀번호는 영문, 숫자, 기호로 8~64자여야 합니다" }
  ]
}
```

### 5.24 이름 변경 (B)

`PUT /api/me/name`

- **쓰는 곳:** D8의 [저장]. F20
- **인증:** 로그인. 본인의 이름만 바꾼다. [정책8]
- **저장:** `users.name`. 모든 팀과 지난 기록에 새 이름이 보임

| Body | 자료형 | 필수 | 조건 |
|---|---|---|---|
| `name` | 글자 | O | 1~20자. 같은 이름도 허용 |

```json
{ "name": "김하나B" }
```

**성공 200** 응답 형식은 [5.5](#55-내-정보와-팀-목록)와 같다.

```json
{
  "id": 1,
  "name": "김하나B",
  "teams": [
    { "id": 1, "name": "캡스톤 3조" }
  ]
}
```

**실패 400**

```json
{
  "code": "VALIDATION_FAILED",
  "message": "입력한 내용을 확인해 주세요.",
  "fieldErrors": [
    { "field": "name", "message": "이름을 입력해 주세요" }
  ]
}
```

## 6. 화면별로 부르는 API

| 화면 | 열 때 | 행동할 때 |
|---|---|---|
| S1 로그인 | 5.5 (이미 로그인했는지 확인) | 5.3 |
| S2 가입 | | 5.2 |
| S3 내 팀 | 5.5 | 5.6, 5.7 |
| S4 내 업무 | 5.5, 5.8, 5.11 | 5.18 |
| S5 팀 전체 업무 | 5.5, 5.8, 5.12 | 필터와 [더 보기]는 API를 부르지 않음 |
| S6 재설정 요청 (B) | | 5.21 |
| S7 새 비밀번호 (B) | 5.22 | 5.23 |
| P1 업무 상세 | 5.13 | 5.14~5.18 |
| D1 업무 등록 | | 5.10 |
| D2 참여 코드 | 5.9 | |
| D3 마감일 입력 | | 5.18 |
| D4 폐기 확인 | | 5.19 |
| D5 먼저 바뀐 내용 확인 | 409 응답의 `latestTask` | 원래 부른 API를 새 버전으로 다시 부름 |
| D6 작성 중인 내용 확인 | | |
| D7 삭제 확인 (B) | | 5.20 |
| D8 이름 변경 (B) | | 5.24 |
| 내 이름 메뉴 | | 5.4 |

- 저장 요청을 보내기 전에 CSRF 토큰이 없으면 모든 화면에서 5.1을 먼저 부른다.
- 업무를 등록하거나 바꾼 뒤에는 보고 있는 보드(5.11이나 5.12)를 다시 불러온다. 다른 탭에서 돌아왔을 때도 같다.
- 업무 주소로 들어왔는데 팀원이 아니면 5.12는 `TEAM_NOT_FOUND`, 5.13은 `TASK_NOT_FOUND`로 답한다. 화면은 업무 주소였으므로 "볼 수 없는 업무입니다"를 표시한다.

## 7. 미정 사항

| 정할 시점 | 항목 | 추천안이나 정할 내용 |
|---|---|---|
| F04 개발 전 | (제안) 참여 코드의 입력 | 소문자로 입력해도 받고 앞뒤 공백을 뺀다 |
| F02 개발 전 | (제안) 5분 제한이 끝난 뒤의 횟수 | 1부터 다시 센다 |
| F05 개발 전 | (제안) 내 팀 목록의 순서 | 먼저 참여한 순 |
| F06 개발 전 | (제안) 담당자를 고르는 팀원 목록의 순서 | 이름순 |
| F18 개발 전 | 재설정 메일 | 보내는 방법, 짧은 시간에 여러 번 요청하는 것을 제한할지 |
| F18 개발 전 | 새 링크를 받았을 때 | 이전에 받은 링크를 막을지 |
| F18 개발 전 | 비밀번호를 바꾼 뒤 | 다른 기기의 로그인을 바로 끊을지 |

위 항목을 어떻게 정해도 주소와 필드는 바뀌지 않는다. 단, 메일 요청을 제한하면 5.21에 429 응답을 더한다.
