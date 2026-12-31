# 팀플랜 첫 버전 테이블 설계서

- 작성일: 2026-12-30
- 바탕 문서: [prd.md](prd.md), [features.md](features.md), [ui-spec.md](ui-spec.md), [architecture.md](architecture.md), `prototype/`
- F01~F20, 권한1~5, 정책1~11은 [features.md](features.md), D3은 [ui-spec.md](ui-spec.md)의 번호다. **A**는 첫 사용 전 필수, **B**는 사용 시작 후 추가다.
- **(제안)** 은 아직 확정하지 않은 추천안이다.
- MySQL 8.4 LTS를 기준으로 한다. 아직 DB를 만들지 않았으므로 실제 생성 결과는 개발할 때 확인한다.
- 권한과 운영 정책은 [policies.md](policies.md)를 따른다.

## 1. 테이블과 관계

| 테이블 | 저장할 목적 | 구분 |
|---|---|---|
| `users` | 계정과 이름. 탈퇴한 사람의 행도 남긴다 | A |
| `teams` | 팀 이름, 참여 코드, 팀장 | A |
| `team_members` | 누가 어느 팀에 속하는지 | A |
| `tasks` | 업무의 현재 값 | A |
| `task_histories` | 담당자·마감일·크기·상태를 누가, 언제, 어떻게 바꿨는지 | A |
| `attempt_limits` | 로그인과 참여 코드를 연속으로 틀린 횟수 [정책11] | A |
| `revoked_tokens` | 로그아웃한 JWT를 만료 전까지 차단 | A |
| `password_reset_tokens` | 비밀번호 재설정 링크 (F18) | B. F18을 만들 때 추가 |

```mermaid
erDiagram
    users ||--o{ team_members : "소속 (user_id)"
    teams ||--|{ team_members : "팀원 (team_id)"
    users ||--o{ teams : "팀장 (leader_id)"
    teams ||--o{ tasks : "업무 (team_id)"
    users ||--o{ tasks : "등록한 사람 (creator_id)"
    users |o--o{ tasks : "담당자 (assignee_id)"
    tasks ||--o{ task_histories : "변경 기록 (task_id)"
    users ||--o{ task_histories : "바꾼 사람 (changed_by)"
    users |o--o{ task_histories : "이전 담당자 (old_assignee_id)"
    users |o--o{ task_histories : "새 담당자 (new_assignee_id)"
    users ||--o{ password_reset_tokens : "재설정 링크 B (user_id)"

    users {
        BIGINT id PK
        VARCHAR email UK
        VARCHAR password_hash
        VARCHAR name
        DATETIME created_at
        DATETIME withdrawn_at "값이 있으면 탈퇴"
    }
    teams {
        BIGINT id PK
        VARCHAR name
        VARCHAR join_code UK
        BIGINT leader_id FK
        DATETIME created_at
    }
    team_members {
        BIGINT id PK
        BIGINT team_id FK "둘을 묶어 UNIQUE"
        BIGINT user_id FK "둘을 묶어 UNIQUE"
        DATETIME joined_at
    }
    tasks {
        BIGINT id PK
        BIGINT team_id FK
        VARCHAR title
        VARCHAR description
        VARCHAR status "기본값 TODO"
        BIGINT assignee_id FK "NULL 가능"
        DATE due_date "NULL 가능"
        VARCHAR size "기본값 MEDIUM"
        BIGINT creator_id FK
        BOOLEAN had_assignee
        DATETIME created_at
        BIGINT version
    }
    task_histories {
        BIGINT id PK
        BIGINT task_id FK
        BIGINT changed_by FK
        VARCHAR field
        VARCHAR old_value
        VARCHAR new_value
        BIGINT old_assignee_id FK "NULL 가능"
        BIGINT new_assignee_id FK "NULL 가능"
        DATETIME changed_at
    }
    attempt_limits {
        BIGINT id PK
        VARCHAR type "셋을 묶어 UNIQUE"
        VARCHAR target "셋을 묶어 UNIQUE"
        VARCHAR source "셋을 묶어 UNIQUE"
        INT fail_count
        DATETIME locked_until
        DATETIME updated_at
    }
    revoked_tokens {
        VARCHAR token_id PK
        DATETIME expires_at
    }
    password_reset_tokens {
        BIGINT id PK
        BIGINT user_id FK
        VARCHAR token_hash UK
        DATETIME expires_at
        DATETIME used_at
        DATETIME created_at
    }
```

**읽는 법**
- PK는 행을 구분하는 값, FK는 다른 테이블의 행을 가리키는 값, UK는 중복할 수 없는 값(UNIQUE)이다.
- 선 끝의 기호는 개수를 뜻한다. `||`는 정확히 1개, `|o`는 0개나 1개, `o{`는 0개 이상, `|{`는 1개 이상이다.
- 선에 적은 괄호 안의 이름은 두 테이블을 잇는 FK 컬럼이다.
- 자료형의 길이, 필수 여부, CHECK는 [2장](#2-테이블-상세)에 있다.

### 1.1 관계의 종류

| 관계 | 종류 | 뜻 |
|---|---|---|
| `users` ↔ `teams` (소속) | **다대다** | 한 사람이 여러 팀에, 한 팀에 여러 사람이 속한다. `team_members`로 연결한다 |
| `users` → `team_members` | 일대다 | 한 사람의 소속이 여러 개이거나 없을 수 있다 |
| `teams` → `team_members` | 일대다 | 한 팀에 팀원이 1명 이상이다 |
| `users` → `teams` (팀장) | 일대다 | 팀장은 팀마다 1명이고, 한 사람이 여러 팀의 팀장일 수 있다 |
| `teams` → `tasks` | 일대다 | 업무는 팀 하나에만 속한다 |
| `users` → `tasks` (등록한 사람) | 일대다 | 등록한 사람은 업무마다 꼭 1명이다 |
| `users` → `tasks` (담당자) | 일대다 | 담당자는 업무마다 1명이거나 없다 |
| `tasks` → `task_histories` | 일대다 | 업무 하나에 기록이 여러 건이거나 없을 수 있다 |
| `users` → `task_histories` (바꾼 사람) | 일대다 | 바꾼 사람은 기록마다 꼭 1명이다 |
| `users` → `task_histories` (이전 담당자, 새 담당자) | 일대다 2개 | 담당자를 바꾼 기록에서만 쓴다. '없음'이면 비어 있다 |
| `users` → `password_reset_tokens` (B) | 일대다 | 한 사람이 링크를 여러 번 요청할 수 있다 |

- **일대일 관계는 없다.** 팀장은 팀마다 1명이지만, 한 사람이 여러 팀을 만들 수 있으므로 일대다다.
- `attempt_limits`와 `revoked_tokens`는 FK가 없어 관계선이 없다.

### 1.2 중간 테이블이 필요한 이유

사용자와 팀은 다대다 관계다. 두 테이블만으로는 양쪽의 여러 개를 저장할 수 없어 `team_members`를 둔다.

- `users`에 `team_id`를 두면 한 사람이 팀 하나에만, `teams`에 `user_id`를 두면 한 팀에 한 사람만 속할 수 있다.
- 한 칸에 `1,2,3`처럼 여러 번호를 적으면 없는 사용자인지 FK로 확인할 수 없고, 찾거나 고치기도 어렵다.
- 소속마다 한 행을 두면 양쪽의 여러 개를 모두 저장할 수 있다. 같은 팀에 두 번 참여하는 것도 UNIQUE로 막고, 참여 시각도 함께 저장한다.

예를 들어 김하나(1)가 캡스톤 3조(1)와 데이터 분석 스터디(2)에 속하고, 박준서(2)와 이서연(3)이 캡스톤 3조에 속하면 이렇게 저장한다.

| id | team_id | user_id | 뜻 |
|---|---|---|---|
| 1 | 1 | 1 | 캡스톤 3조의 김하나 |
| 2 | 1 | 2 | 캡스톤 3조의 박준서 |
| 3 | 1 | 3 | 캡스톤 3조의 이서연 |
| 4 | 2 | 1 | 데이터 분석 스터디의 김하나 |

담당자는 업무마다 1명이므로 중간 테이블이 필요 없다. `tasks.assignee_id` 하나로 충분하다.

## 2. 테이블 상세

**공통 규칙**
- PK인 `id`는 `BIGINT AUTO_INCREMENT`다. `revoked_tokens`만 토큰 번호를 PK로 쓴다.
- 시각은 UTC `DATETIME(6)`으로 저장하고 서버가 값을 넣는다. 마감일만 한국 날짜인 `DATE`다. [정책2]
- 글자는 `utf8mb4`로 저장한다.
- FK는 모두 `ON DELETE RESTRICT`다. 연결된 데이터가 있으면 지울 수 없다.
- 기본값의 '없음'은 저장할 때 값을 꼭 넣어야 한다는 뜻이다.
- FK에 필요한 인덱스는 MySQL이 만든다. 아래에는 추가로 필요한 인덱스만 적는다.

### 2.1 users

| 컬럼 | 자료형 | 필수 | 기본값 | 제약과 설명 |
|---|---|---|---|---|
| `id` | BIGINT | O | 자동 증가 | PK |
| `email` | VARCHAR(254) | 탈퇴 전 필수 | NULL | UNIQUE. 앞뒤 공백을 빼고 소문자로 저장 |
| `password_hash` | VARCHAR(100) | 탈퇴 전 필수 | NULL | 비밀번호 원문은 저장하지 않음 |
| `name` | VARCHAR(20) | 탈퇴 전 필수 | NULL | 같은 이름 허용 [정책8] |
| `created_at` | DATETIME(6) | O | 없음 | 가입 시각 |
| `withdrawn_at` | DATETIME(6) | X | NULL | 값이 있으면 '탈퇴한 팀원'으로 표시 [정책9] |

- CHECK: `withdrawn_at IS NOT NULL OR (email IS NOT NULL AND password_hash IS NOT NULL AND name IS NOT NULL)`
- UNIQUE여도 NULL은 여러 개 저장할 수 있으므로, 탈퇴한 사람이 여러 명이어도 이메일을 비울 수 있다.

### 2.2 teams

| 컬럼 | 자료형 | 필수 | 기본값 | 제약과 설명 |
|---|---|---|---|---|
| `id` | BIGINT | O | 자동 증가 | PK |
| `name` | VARCHAR(30) | O | 없음 | 같은 팀 이름 허용 |
| `join_code` | VARCHAR(8) | O | 없음 | UNIQUE. 헷갈리는 글자를 뺀 8자리 [정책1]. 대문자와 숫자로 저장 (제안) |
| `leader_id` | BIGINT | O | 없음 | FK → `users.id`. 팀을 만든 사람 |
| `created_at` | DATETIME(6) | O | 없음 | 만든 시각 |

### 2.3 team_members

| 컬럼 | 자료형 | 필수 | 기본값 | 제약과 설명 |
|---|---|---|---|---|
| `id` | BIGINT | O | 자동 증가 | PK |
| `team_id` | BIGINT | O | 없음 | FK → `teams.id` |
| `user_id` | BIGINT | O | 없음 | FK → `users.id` |
| `joined_at` | DATETIME(6) | O | 없음 | 참여 시각 |

- UNIQUE(`team_id`, `user_id`): 같은 팀에 두 번 참여할 수 없다. [F04]

### 2.4 tasks

| 컬럼 | 자료형 | 필수 | 기본값 | 제약과 설명 |
|---|---|---|---|---|
| `id` | BIGINT | O | 자동 증가 | PK |
| `team_id` | BIGINT | O | 없음 | FK → `teams.id` |
| `title` | VARCHAR(100) | O | 없음 | 제목 |
| `description` | VARCHAR(2000) | X | NULL | 설명 |
| `status` | VARCHAR(20) | O | `'TODO'` | 아래 저장 값 참고 |
| `assignee_id` | BIGINT | 상태에 따라 | NULL | FK → `users.id`. NULL이면 '담당자 없음' |
| `due_date` | DATE | 상태에 따라 | NULL | NULL이면 '마감일 없음'. 지난 날짜도 허용 |
| `size` | VARCHAR(10) | O | `'MEDIUM'` | 점수는 저장하지 않음 |
| `creator_id` | BIGINT | O | 없음 | FK → `users.id`. 등록한 사람 |
| `had_assignee` | BOOLEAN | O | FALSE | 담당자가 한 번이라도 있었는지. 삭제(F17) 조건 |
| `created_at` | DATETIME(6) | O | 없음 | 마감일이 같을 때 먼저 등록한 순으로 놓는 기준 |
| `version` | BIGINT | O | 0 | 동시 수정을 확인하는 번호 [정책3] |

| 화면의 상태 | 저장 값 | 담당자 | 마감일 | | 화면의 크기 | 저장 값 | 점수 |
|---|---|---|---|---|---|---|---|
| 할 일 | `TODO` | 선택 | 선택 | | 작음 | `SMALL` | 1 |
| 검토 중 | `REVIEW` | 필수 | 선택 | | 보통 | `MEDIUM` | 2 |
| 진행 중 | `DOING` | 필수 | 필수 | | 큼 | `LARGE` | 3 |
| 중단 | `PAUSED` | 필수 | 필수 | | | | |
| 완료 | `DONE` | 필수 | 필수 | | | | |
| 폐기 | `DISCARDED` | 선택 | 선택 | | | | |

- CHECK: `status NOT IN ('REVIEW', 'DOING', 'PAUSED', 'DONE') OR assignee_id IS NOT NULL`
- CHECK: `status NOT IN ('DOING', 'PAUSED', 'DONE') OR due_date IS NOT NULL`
- CHECK: `assignee_id IS NULL OR had_assignee = TRUE`
- 인덱스(`team_id`, `assignee_id`): '팀 전체 업무'와 '내 업무'를 조회할 때 쓴다.

### 2.5 task_histories

| 컬럼 | 자료형 | 필수 | 기본값 | 제약과 설명 |
|---|---|---|---|---|
| `id` | BIGINT | O | 자동 증가 | PK. 시각이 같은 기록의 순서를 정함 |
| `task_id` | BIGINT | O | 없음 | FK → `tasks.id` |
| `changed_by` | BIGINT | O | 없음 | FK → `users.id`. 바꾼 사람 |
| `field` | VARCHAR(20) | O | 없음 | `ASSIGNEE`, `DUE_DATE`, `SIZE`, `STATUS` |
| `old_value` | VARCHAR(20) | X | NULL | 이전 상태·크기·마감일 |
| `new_value` | VARCHAR(20) | X | NULL | 새 상태·크기·마감일 |
| `old_assignee_id` | BIGINT | X | NULL | FK → `users.id`. 이전 담당자 |
| `new_assignee_id` | BIGINT | X | NULL | FK → `users.id`. 새 담당자 |
| `changed_at` | DATETIME(6) | O | 없음 | 바꾼 시각 |

- `field`가 `ASSIGNEE`이면 담당자 칸만, 나머지는 `old_value`와 `new_value`만 쓴다.
- 상태와 크기는 `DOING`, `LARGE` 같은 저장 값으로, 마감일은 `2026-06-24` 형식으로 적는다.
- 쓰는 칸이 NULL이면 '없음'이다. 예: 담당자 없음 → 김하나
- 이름을 복사하지 않고 사용자 번호를 저장하므로, 이름을 바꾸거나 탈퇴하면 지난 기록에도 적용된다. [정책8] [정책9]

### 2.6 attempt_limits

| 컬럼 | 자료형 | 필수 | 기본값 | 제약과 설명 |
|---|---|---|---|---|
| `id` | BIGINT | O | 자동 증가 | PK |
| `type` | VARCHAR(20) | O | 없음 | `LOGIN`, `JOIN_CODE` |
| `target` | VARCHAR(254) | O | 없음 | 로그인은 입력한 이메일(`users.email`과 같은 형식), 참여 코드는 사용자 번호 |
| `source` | VARCHAR(45) | O | `''` | 로그인은 IP 주소, 참여 코드는 빈 글자 |
| `fail_count` | INT | O | 0 | 연속으로 틀린 횟수 |
| `locked_until` | DATETIME(6) | X | NULL | 제한이 끝나는 시각 |
| `updated_at` | DATETIME(6) | O | 없음 | 마지막으로 틀린 시각 |

- UNIQUE(`type`, `target`, `source`): 같은 곳에서 같은 이메일로 틀린 횟수를 한 행에서 센다.
- 가입하지 않은 이메일로 틀린 횟수도 세므로 `users`와 FK로 연결하지 않는다.
- `source`를 NULL로 두면 UNIQUE가 중복을 막지 못하므로 빈 글자를 쓴다.

### 2.7 revoked_tokens

| 컬럼 | 자료형 | 필수 | 기본값 | 제약과 설명 |
|---|---|---|---|---|
| `token_id` | VARCHAR(36) | O | 없음 | PK. JWT에 넣은 토큰 번호(UUID) |
| `expires_at` | DATETIME(6) | O | 없음 | JWT의 만료 시각. 지나면 행을 지움 |

- 인덱스(`expires_at`): 만료된 행을 지울 때 쓴다.

### 2.8 password_reset_tokens (B)

| 컬럼 | 자료형 | 필수 | 기본값 | 제약과 설명 |
|---|---|---|---|---|
| `id` | BIGINT | O | 자동 증가 | PK |
| `user_id` | BIGINT | O | 없음 | FK → `users.id` |
| `token_hash` | VARCHAR(64) | O | 없음 | UNIQUE. 링크에 담은 값의 SHA-256 해시. 원본은 저장하지 않음 |
| `expires_at` | DATETIME(6) | O | 없음 | 만든 때부터 24시간 뒤 |
| `used_at` | DATETIME(6) | X | NULL | 값이 있으면 다시 쓸 수 없음 |
| `created_at` | DATETIME(6) | O | 없음 | 링크를 만든 시각 |

## 3. 등록·수정·삭제 규칙

### 3.1 계정과 팀

| 작업 | 지킬 규칙 |
|---|---|
| 가입 (F01) | 이메일이 겹치면 저장하지 않고 "이미 가입한 이메일입니다"로 알린다 |
| 이름 변경 (F20, B) | 본인의 `users.name`만 바꾼다. 다른 테이블은 고칠 필요가 없다 |
| 비밀번호 재설정 (F18, B) | 만료되지 않고 쓰지 않은 링크만 받는다. 비밀번호 변경과 `used_at` 저장을 함께 처리한다 |
| 계정 삭제 [정책9] | `users` 행은 남기고 이메일, 비밀번호 해시, 이름을 비운 뒤 `withdrawn_at`을 넣는다. 그 이메일의 `attempt_limits`와 재설정 링크는 지운다. 팀 소속, 팀장, 맡은 업무, 기록은 그대로 둔다 |
| 팀 만들기 (F03) | `teams`와 팀장의 `team_members`를 함께 저장한다. 참여 코드가 겹치면 새로 만들어 다시 저장한다 |
| 팀 참여 (F04) | 코드에 맞는 팀에 바로 추가한다. 이미 팀원이면 추가하지 않고 그 팀으로 안내한다 |
| 팀 나가기·삭제, 코드 변경 | 보류 기능이므로 필요한 컬럼을 미리 만들지 않는다 |

### 3.2 업무와 변경 기록

| 작업 | 지킬 규칙 |
|---|---|
| 업무 등록 (F06) | `TODO`로 저장한다. 담당자는 탈퇴하지 않은 그 팀의 팀원만 가능하고, 지정했으면 `had_assignee`를 TRUE로 한다. 등록은 변경 기록에 남기지 않는다 |
| 제목·설명 수정 (F07) | 팀원 누구나 한다. 변경 기록은 남기지 않는다 |
| 담당자·마감일·크기 변경 (F08) | 팀원 누구나 한다. 새 담당자의 조건은 등록할 때와 같다. 담당자를 비워도 `had_assignee`는 TRUE로 둔다 |
| 상태 변경 (F10) | 담당자만 [PRD 7.5](prd.md#75-상태)의 표대로 바꾼다. D3에서는 마감일과 상태를 함께 저장하고 기록을 2건 남긴다 |
| 폐기 (F11) | `DISCARDED`로 바꾸고 행은 남긴다. 담당자가 있으면 담당자만, 담당자 없는 할 일은 등록한 사람만 한다 |
| 완료·폐기한 업무 | 수정을 막는다. 담당자가 `DONE`을 `DOING`으로 되돌리는 것만 허용한다 |
| 업무 삭제 (F17, B) | 등록한 사람이 `TODO`이고 `had_assignee`가 FALSE인 업무만 지운다. 변경 기록을 먼저, 업무를 다음에 지우고 함께 확정한다 |

**모든 업무 변경에 적용**
- 화면이 보낸 버전이 DB의 버전과 다르면 저장하지 않는다. 저장하면 제목과 설명만 바꿔도 버전을 1 올린다. [정책3]
- 담당자, 마감일, 크기, 상태가 바뀌면 항목마다 기록을 1건씩 남긴다. 값이 그대로면 업무와 기록을 저장하지 않는다. [F09]
- 업무와 기록은 한 트랜잭션으로 저장한다. 하나라도 실패하면 모두 취소한다.
- 변경 기록은 추가만 한다. 업무를 삭제할 때만 함께 지운다.

### 3.3 시도 제한과 정리

| 작업 | 지킬 규칙 |
|---|---|
| 로그인이나 코드를 틀림 | 횟수를 1 올리고, 5번째에 `locked_until`을 5분 뒤로 정한다. 요청이 실패로 끝나도 횟수는 저장한다 |
| 성공 | 해당 행을 지워 연속 횟수를 없앤다 |
| 제한이 끝난 뒤 다시 틀림 | 1부터 다시 센다 (제안) |
| 로그아웃 | 토큰 번호를 `revoked_tokens`에 넣는다. 이미 있으면 그대로 성공으로 처리한다 |
| 정기 정리 | 만료된 `revoked_tokens`를 지운다. 30일 동안 바뀌지 않은 `attempt_limits`도 지운다 (제안) |

### 3.4 DB와 서버가 확인하는 것

| 확인하는 곳 | 내용 |
|---|---|
| DB와 서버 | 이메일·참여 코드·팀 참여의 중복, 없는 사용자나 팀, 글자 수, 상태별 필수 항목 |
| 서버만 | 로그인한 사람의 권한, 담당자의 팀 소속과 탈퇴 여부, 팀을 만들 때 팀장을 팀원으로도 저장하는 것, 허용된 상태와 크기 값, 상태를 바꾸는 순서, 버전 비교 |

DB만으로는 로그인한 사람이나 바꾸기 전의 상태를 알 수 없으므로 서버의 확인이 꼭 필요하다. DB의 제약은 서버 코드의 실수나 DB를 직접 고칠 때의 실수를 막는다.

### 3.5 저장하지 않고 계산하는 값

팀 진행률, 점수, 지연, 마감 임박(B), 팀원별 업무 수·점수(B)는 저장하지 않는다. 끝난 업무의 순서는 마지막 상태 기록의 `changed_at`으로 정한다. 계산 방법은 [architecture.md 4.4](architecture.md#44-저장하지-않고-계산하는-값)를 따른다.

## 4. 설계 선택과 이유

| 항목 | 선택 | 다른 방법과 장단점 | 선택한 이유 |
|---|---|---|---|
| 변경 기록의 값 | 담당자만 FK 칸으로 분리 | 글자 칸으로 통일: 단순하지만 담당자 번호를 DB가 확인하지 못함 / 항목마다 분리: 자료형이 정확하지만 빈칸이 많음 | 담당자의 연결을 지키면서 칸을 적게 유지한다 (2026-12-30 확정) |
| 상태별 필수 항목 | 서버 확인 + CHECK | 서버만 확인: 규칙이 바뀌어도 DB를 고치지 않지만, 직접 고칠 때의 실수를 막지 못함 | 첫 버전에는 개발자가 DB를 직접 고치는 일이 있다. 규칙을 바꿀 때는 CHECK도 함께 고친다 |
| 담당자의 팀 소속 | 서버 확인 | (`team_id`, `assignee_id`) 복합 FK: DB가 보장하지만 JPA 연결이 복잡함 | 첫 버전에는 팀에서 빠지는 기능이 없어 확인한 뒤 소속이 바뀌지 않는다 |
| 팀장 | `teams.leader_id` | `team_members.role`: 역할을 늘리기 쉽지만 팀장이 2명이 될 수 있음 | 팀장은 1명이라는 규칙을 구조로 지킨다 |
| 상태·크기의 자료형 | VARCHAR | MySQL ENUM: 잘못된 값을 막지만 값을 늘릴 때 컬럼을 고쳐야 함 / 코드 테이블: 값을 관리하기 쉽지만 조회가 복잡함 | 값이 적고 Java 코드에서 관리한다 |
| 담당자가 있었는지 | `had_assignee` 저장 | 변경 기록에서 찾기: 컬럼은 줄지만 등록할 때 정한 담당자를 알 수 없음 | 삭제 조건을 정확히 판단한다 |
| 끝난 시각 | 기록에서 계산 | `tasks.ended_at`: 조회는 쉽지만 되돌릴 때 함께 고쳐야 함 | 같은 사실을 두 곳에 저장하지 않는다 |
| 업무 삭제 | 행을 지움 | `deleted_at`으로 숨김: 복구할 수 있지만 모든 조회에 조건이 필요함 | F17은 기록까지 지우는 기능이고, 남길 업무는 폐기한다 |
| 팀 소속의 PK | `id` + UNIQUE | (`team_id`, `user_id`) 복합 PK: 컬럼이 하나 적지만 JPA 코드가 늘어남 | 다루기 쉽고 중복도 똑같이 막는다 |

## 5. 예시 데이터

프로토타입의 업무를 옮긴 예다. 사용자 번호는 김하나 1, 박준서 2, 이서연 3으로 정했다. `id`는 프로토타입의 업무 번호다.

**tasks**

| id | title | status | assignee_id | due_date | size | creator_id | had_assignee |
|---|---|---|---|---|---|---|---|
| 5 | 발표 자료 만들기 | DOING | 1 | 2026-06-26 | LARGE | 2 | TRUE |
| 6 | 홍보 문구 정하기 | REVIEW | 3 | 2026-06-30 | SMALL | 3 | TRUE |
| 10 | 참고 서비스 조사 | TODO | NULL | NULL | MEDIUM | 1 | FALSE |
| 13 | 외부 인터뷰 섭외 | DISCARDED | 2 | NULL | MEDIUM | 2 | TRUE |

10번은 담당자가 한 번도 없었으므로 등록한 김하나가 삭제할 수 있다(B). 13번은 '할 일'에서 바로 폐기해 마감일이 없다.

**task_histories (5번 업무)**

| task_id | changed_by | field | old_value | new_value | old_assignee_id | new_assignee_id | changed_at (UTC) |
|---|---|---|---|---|---|---|---|
| 5 | 3 | ASSIGNEE | NULL | NULL | NULL | 1 | 2026-06-22 09:44 |
| 5 | 3 | SIZE | MEDIUM | LARGE | NULL | NULL | 2026-06-22 09:45 |
| 5 | 1 | STATUS | TODO | DOING | NULL | NULL | 2026-06-23 06:02 |

화면에는 한국 시간으로 바꿔 "6월 22일 18:44 · 이서연 · 담당자: 없음 → 김하나"처럼 표시한다.

## 6. JPA로 테이블을 만들 때 주의할 점

테이블은 [architecture.md 9.2](architecture.md#92-개발-환경-확정)에서 정한 대로 JPA 자동 방식(`ddl-auto=update`)으로 만든다.

- 컬럼 기본값, CHECK, UNIQUE, 인덱스는 Entity에 적어야 만들어진다. Java 필드의 초깃값은 DB의 기본값이 되지 않는다.
- Enum을 이름으로 저장해도 Hibernate가 MySQL ENUM 컬럼을 만들 수 있다. VARCHAR로 만들도록 Entity에 명시한다.
- `update`는 이미 있는 컬럼과 제약을 설계에 맞게 고쳐 주지 않을 수 있다. 처음 만든 뒤 `SHOW CREATE TABLE`로 이 문서와 비교하고, 이후 제약을 바꿀 때는 백업한 뒤 SQL로 처리한다.

## 7. 개발 전에 정할 것

| 항목 | 내용 | 정할 시점 |
|---|---|---|
| (제안)으로 남은 규칙 | 참여 코드를 대문자로 저장, 제한이 끝난 뒤 1부터 다시 세기, 30일 지난 시도 기록 지우기 | F02~F04 개발 전 |
