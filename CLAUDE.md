# 팀플랜

대학생과 부트캠프 수강생이 팀 프로젝트의 업무를 나누고 진행 상황을 확인하는 웹 서비스다. 개발자 한 명이 AI와 함께 만들고, 첫 버전은 본인의 팀이 먼저 사용한다.

**현재 단계:** 기획, 화면 설계, 디자인 가이드, 프로토타입, 기술 설계, 개발 계획까지 작성했다. 서비스 코드는 아직 없다. 개발에 쓸 기술은 아래 '개발 업무 규칙'의 기술 스택에 있고, 개발 일정은 미정이다.

## 현재 작업 범위

- 업무 등록과 목록 조회만 구현한다. 자세한 범위는 `docs/development-plan.md`의 '현재 단계'를 따른다.
- **AI:** 프로젝트 구성, DTO, Controller, 데이터 모델, 임시 Repository, 목록 조회 기능, 프론트엔드
- **사용자:** 업무 등록 Service의 핵심 메서드. AI는 이 메서드를 완성하거나 수정하지 않는다.
- `@Repository` 일반 클래스와 `ArrayList`로 로컬 개발만 한다. MySQL·JPA 연결과 인증은 다음 단계에서 한다.

## 기준 문서

| 파일 | 기준이 되는 내용 |
|---|---|
| `docs/idea.md` | 처음 아이디어 |
| `docs/sevice-proposal.md` | 서비스의 목적과 방향 (파일 이름의 철자가 `sevice`다) |
| `docs/prd.md` | MVP와 개발 범위, 완료 기준(8장), 개발 순서(9장) |
| `docs/features.md` | 기능별 요구사항(F01~F20), 권한과 공통 정책(4장) |
| `docs/policies.md` | 권한과 운영 정책을 한곳에 모은 문서 |
| `docs/ui-spec.md` | 화면 구성, 사용자 흐름, 안내 문구, 예외 화면(8장) |
| `docs/design-guide.md` | 색, 글꼴, 간격, 컴포넌트의 모양 |
| `docs/architecture.md` | 기술 구조, 폴더 구성, 인증 방식, 기술 결정(9장) |
| `docs/erd.md` | 데이터베이스 설계 |
| `docs/api-spec.md` | 요청과 응답, API 동작 |
| `docs/development-plan.md` | 작업(W01~W24)의 범위, 순서, 확인 방법, 개발 전에 결정할 내용(Q) |
| `prototype/index.html`, `prototype/styles.css` | 주요 A 화면의 시안. 예시 데이터로 움직이며 서버와 저장 기능은 없다 |

- 예외 상황은 `ui-spec.md` 8장을 따른다.
- 서비스 기획서나 `policies.md`가 PRD와 다르면 PRD를 따른다.
- **(제안)** 과 **(가정)** 표시가 있는 내용은 확정된 것으로 다루지 않는다. 단, 화면 관련 (제안)은 `ui-spec.md`에서 확정했다.

## 공통 규칙

- 작업을 시작하기 전에 관련 문서를 읽고, 작업 유형에 맞는 아래 규칙을 적용한다.
- 기획과 디자인의 중요한 결정은 사용자가 한다. 중요한 질문은 한 번에 하나씩 하고, 선택지와 추천 이유를 함께 알려 준다. 개발 중에 질문하는 기준은 '작업 범위와 의사결정'을 따른다.
- 위 기준으로 풀리지 않는 문서 간 충돌은 임의로 정하지 말고 질문한다.
- 확정된 기능과 정책을 임의로 바꾸거나 추가하지 않는다.
- 확정된 변경은 관련 문서에도 일관되게 반영한다. 사용자가 수정할 파일을 제한했으면 그 파일만 고치고, 함께 맞춰야 할 파일을 알려 준다.

## 기획 작업

- 기능 범위는 A(첫 사용 전 필수)와 B(사용 시작 후 바로 추가)의 구분을 유지한다.
- 기능(F), 권한, 정책, 화면(S·P·D) 번호를 유지하고, 다른 문서에서도 같은 번호로 가리킨다.

## 디자인 작업

- 기획 문서와 정책의 범위 안에서 디자인한다. 보류한 기능은 '준비 중' 버튼으로도 넣지 않는다.
- 배치와 동작은 `ui-spec.md`, 모양은 `design-guide.md`에서 정한다. `ui-spec.md`에는 색상 코드나 글자 크기를 적지 않고, CSS의 색은 가이드에 정한 변수로 쓴다.
- 새 화면은 `design-guide.md` 6장의 공통 요소로 만들고 8장의 점검표로 확인한다.
- 디자인을 바꾸면 해당 문서와 프로토타입을 함께 맞추고, PC와 모바일 너비에서 확인한다.
- 프로토타입은 설치나 외부 라이브러리 없이 파일을 바로 열어 볼 수 있게 유지한다.
- `design-captures/`의 이미지는 참고만 하고, 다른 서비스의 로고, 아이콘, 이미지를 가져오지 않는다.

## 시스템 설계와 개발

- 기술 구조는 `docs/architecture.md`, 데이터베이스 설계는 `docs/erd.md`, 요청·응답과 API 동작은 `docs/api-spec.md`를 기준으로 한다.
- 구현할 기능과 권한은 기획 문서와 서비스 정책을 따른다.
- 구현은 사용자가 `docs/development-plan.md`에서 선택한 작업의 범위만 진행한다.
- 문서가 서로 다르거나 설계를 바꿔야 한다면 구현하기 전에 사용자에게 확인한다.
- 작업 순서와 확인 방법은 `docs/development-plan.md`, 완료 여부는 PRD 8장과 `features.md`의 구현 완료 기준을 따른다.
- 권한은 화면에서 버튼을 숨기는 것으로 끝내지 않고 저장할 때도 확인한다.
- 프로토타입은 화면의 참고 자료이며, 서비스 코드의 구조나 기술을 정한 것이 아니다.

## 개발 업무 규칙

'시스템 설계와 개발'의 기준 문서와 범위 안에서, 코드를 쓸 때 다음을 따른다.

### 기술 스택

- **백엔드:** Java 21, Spring Boot 4.1.x의 안정 버전, Gradle Groovy, Lombok
- **프론트엔드:** Next.js App Router, React, JavaScript, CSS, npm
- **DB를 연동하는 단계:** MySQL 8, Spring Data JPA
- 위 기술이 `docs/architecture.md`와 충돌하면 적용하기 전에 사용자에게 알린다.
- 현재 작업에 필요한 기술만 쓰고, 미래 기능을 미리 구현하지 않는다.

### 패키지와 클래스 구조

- `controller`, `service`, `repository`, `dto`, `entity` 패키지로 구분한다.
- **Controller**
  - `@RestController`와 `@GetMapping`, `@PostMapping`, `@PutMapping`, `@PatchMapping`, `@DeleteMapping` 중 필요한 것을 쓴다.
  - `@PathVariable`, `@RequestParam`, `@RequestBody`로 요청을 받고, `ResponseEntity`와 `HttpStatus`로 명세에 맞는 응답을 반환한다.
- **Service**
  - `@Service`를 붙인 일반 클래스로 만들고, 비즈니스 로직은 여기에서 처리한다. Service 인터페이스와 Impl 클래스는 만들지 않는다.
- **의존성 주입:** Controller와 Service에 `@RequiredArgsConstructor`를 붙이고 의존 객체를 `private final` 필드로 선언한다. 생성자를 중복 작성하거나 `@Autowired` 필드 주입을 쓰지 않는다.
- **DTO**
  - 일반 class와 `private` 필드로 만든다.
  - 요청 DTO에는 `@Getter`, `@NoArgsConstructor`와 필요한 `@Setter`, 응답 DTO에는 `@Getter`, `@AllArgsConstructor`를 쓴다.
  - getter, setter, 생성자를 Lombok과 중복 작성하지 않는다.
- **데이터 모델:** 필드와 자료형은 ERD와 API 명세를 확인해 정한다. 수정이 필요한 필드는 의미가 분명한 수정 메서드로 바꾼다.
- **변환:** Service에서 getter와 `new` 생성자로 DTO와 데이터 모델을 직접 변환한다. 별도 Mapper 클래스나 매핑 프레임워크는 기본적으로 쓰지 않는다.

### Java 문법과 명명 규칙

- if/else, for, 향상된 for, 일반 메서드, 생성자, getter를 우선 쓴다.
- `List`와 `ArrayList`를 기본으로 쓰고, 필요하면 `HashMap`과 `HashSet`을 쓴다.
- 정해진 상태값은 필요할 때 enum으로 표현한다.
- 람다식과 Stream은 코드가 단순해질 때만 쓴다. 복잡한 체이닝이나 중첩된 람다 대신 조건문과 반복문을 우선한다.
- 불필요한 추상 클래스, 인터페이스, 제네릭 공통 클래스, record, Builder는 만들지 않는다.
- Lombok은 `@Getter`, `@Setter`, `@NoArgsConstructor`, `@AllArgsConstructor`, `@RequiredArgsConstructor`를 용도에 맞게 쓴다.
- 클래스명은 PascalCase, 변수와 메서드명은 camelCase, 패키지명은 소문자, 상수명은 UPPER_SNAKE_CASE로 쓰고, 기능을 설명하는 이름을 붙인다.

### Repository와 데이터 저장

**DB 연동 전**
- `@Repository` 일반 클래스에 `ArrayList`를 두고 `add`와 반복문으로 저장과 조회를 구현한다.
- 테스트 데이터는 서버에만 두고 같은 저장소를 공유한다.

**JPA 연동 단계**
- **Entity**
  - `@Entity`, `@Id`, `@Getter`, `@NoArgsConstructor`를 쓴다. 자동 증가 PK로 설계한 경우 `@GeneratedValue(strategy = GenerationType.IDENTITY)`를 쓴다.
  - 필요한 매개변수 생성자나 수정 메서드는 필드와 ID 생성 방식에 맞춰 작성한다. 엔티티 전체에 `@Setter`나 `@Data`를 일괄 적용하지 않는다.
- **Repository**
  - `JpaRepository<Entity, ID 타입>`을 상속하는 인터페이스로 만든다. ID 타입은 ERD에 맞추고, BIGINT 식별자이면 `Long`을 쓴다.
  - `save`, `findAll`, `findById`, `deleteById`와 필요한 `findBy...` 쿼리 메서드를 우선 쓴다.
- **수정:** 필요한 경우 Service 메서드에 `@Transactional`을 붙이고, 엔티티를 조회한 뒤 수정 메서드를 호출해 변경 감지를 이용한다. `jakarta.transaction.Transactional`을 import한다.
- DB 관계의 자바 매핑 방식은 ERD와 정책에 맞춰 연동 단계에서 정한다.
- 실제 데이터가 있는 DB의 테이블이나 데이터를 임의로 삭제하거나 초기화하지 않는다.

### 검증과 예외 처리

- 요청 필드의 필수 여부, 길이, 숫자 범위는 명세에 맞게 `@Valid`, `@NotBlank`, `@NotNull`, `@Size`, `@Min`, `@Max` 등을 필요한 경우에만 쓴다.
- 권한, 팀 소속, 자료의 존재 여부, 비즈니스 규칙은 Service에서 검사한다. 검증이 끝나기 전에 데이터를 저장하거나 수정하지 않는다.
- 조회 실패를 성공 응답의 `null`로 처리하지 않는다.
- 실패한 요청은 명세에 정한 상태 코드와 오류 응답을 반환한다.
- 간단한 비즈니스 오류는 `org.springframework.web.server.ResponseStatusException`과 `HttpStatus`로 전달한다.
- 공통 오류 JSON 형식이 명세에 있을 때만 하나의 `@RestControllerAdvice`와 필요한 `@ExceptionHandler`를 쓴다.

### 프론트엔드

- 프로토타입의 HTML과 CSS 디자인을 유지하면서 React 컴포넌트로 구현한다.
- `useState`, `useEffect`, 이벤트 처리, `fetch`를 우선 쓴다.
- 실제 API 응답을 표시하고, 실패한 응답을 성공한 것처럼 처리하지 않는다.
- 추가 UI 라이브러리, 전역 상태 관리 라이브러리, 별도 HTTP 요청 라이브러리를 임의로 도입하지 않는다.

### 작업 범위와 의사결정

- 관련 기획·디자인·설계 문서를 읽고 선택된 기능만 구현한다.
- 변수명, 파일명, 기존 기술 안에서의 구현 방법은 질문하지 않고 위 규칙에 따라 정한다.
- 기능, 정책, API, DB 구조, 기술 스택을 바꿔야 하거나 필수 정보가 부족할 때만 질문한다. 문서 간 충돌과 개발 계획의 결정(Q)도 여기에 해당할 때 질문한다. 이유와 영향 범위를 설명하고, 중요한 질문을 한 번에 하나씩 한다.
- Redis, Kafka, MapStruct, ModelMapper, QueryDSL, 복잡한 설계 패턴은 현재 요구사항에 필요하지 않으면 쓰지 않고, 도입할지 묻지도 않는다.
- 새로운 기술이 꼭 필요하면 기존 방식으로 해결할 수 없는 이유를 설명하고 승인받는다.
- 사용자가 직접 구현한다고 지정한 메서드는 완성하거나 수정하지 않는다.
- 작업이 끝나면 변경한 파일, 실제 검증 결과, 검증하지 못한 사항을 알려 준다.
