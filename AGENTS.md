# AGENTS.md

Retail-POS 점포 서버에서 일하는 코딩 에이전트(Codex 등)의 규칙. 사람 · Claude도 같은 규칙을 쓴다.

- 레포 개요 · 명령어 · DB · 아키텍처 · API · 오류 처리 규칙은 [CLAUDE.md](CLAUDE.md)를 따른다.
- 설계는 `docs/`(P01 ~ P07), 단계별 구현 명세는 `docs/impl/`에 있다. 명세 범위 밖은 바꾸지 않는다.
- 문서 · 주석 · 커밋 메시지는 한국어.

## 커밋 · 브랜치 · PR 정책

PAYMENT-SIMULATOR의 커밋 이력(2026-09 ~ 12, 커밋 약 400개 · PR 68개)에서 잘 지켜진 방식을 규칙으로 정했다. Retail-POS · PAYMENT-SIMULATOR가 같은 규칙을 쓴다. 사람 · Claude · Codex 모두 따른다.

### 커밋 메시지

```text
type(scope): 한국어 요약

- 왜 바꿨는지 (필요할 때만)
- 설계 근거: 10 2.1, ADR-0051

Co-Authored-By: Claude <모델 이름> <noreply@anthropic.com>
```

- **제목:** `type(scope): 요약`. 콜론 앞에 공백 없음(`fix(eot) :` ✕), 끝에 마침표 없음, 50자 안팎
- **요약:** 한국어 명사형. "무엇을 했다"가 아니라 "무엇" (예: `VAN 취소 원장과 기본 취소 처리 구현`, `승인 처리 트랜잭션 분리`)
- **type**

| type | 쓰는 때 |
|---|---|
| `feat` | 기능 추가 · 동작 변경 |
| `fix` | 버그 수정 |
| `refactor` | 동작이 같은 구조 변경 |
| `test` | 테스트만 추가 · 수정 |
| `docs` | 문서 · 주석만 |
| `chore` | 설정 · 의존성 · 스크립트 · 실행 설정 |
| `build` | Gradle 빌드 구성 |
| `ci` | GitHub Actions |
| `revert` | `git revert` (기본 메시지 `Revert "..."` 그대로 써도 됨) |

- **scope:** 기능 영역. 생략 가능. 예: `approve` · `cancel` · `reversal` · `inquiry` · `recovery` · `recon` · `outbox` · `card` · `db` · `sale` · `payment` · `master` · `closing`. 단계 번호(PA1 · PO1)는 scope에 쓰지 않고 브랜치와 PR 제목에 쓴다
- **본문:** 필요할 때만, 빈 줄 뒤 `- ` 목록. 설계 근거(문서 장 · ADR)를 적는다
- **작성자:** 커밋은 Claude가 하고, 작성자는 사용자(`채영민 <94206927+yeongminChae@users.noreply.github.com>`)로 한다 (`git commit --author`)
- **AI 표시:** AI가 만든 커밋은 끝에 `Co-Authored-By: Claude …` 한 줄을 붙인다. 사용자가 직접 짠 커밋에는 붙이지 않는다. `Step` · `Agent` 트레일러는 쓰지 않는다 (2026-12-29 사용자 결정)

### 커밋 단위

- **하나의 커밋 = 하나의 목적.** 리팩토링 · 버그 수정 · 기능 · API 변경을 한 커밋에 섞지 않는다
- 이력에서 자리 잡은 순서: **`refactor`(자리 만들기) → `feat`(기능) → `test`(검증) → `docs`(주석 · 문서)**. 테스트와 기능을 같은 커밋에 넣지 않는다
- 각 커밋은 최소한 컴파일된다. PR 전체로는 `./gradlew build`(테스트 포함)가 통과해야 한다
- `wip`는 푸시하지 않는다. 남겨야 하면 PR 전에 제대로 된 커밋으로 다시 만든다 (이미 푸시한 커밋은 다시 쓰지 않는다)
- 잘못 머지한 것은 히스토리를 고치지 않고 `git revert`로 되돌린다

### 브랜치

```text
feature/* · fix/* · refactor/* ─PR→ develop ─(마일스톤마다 PR)→ main
```

| 브랜치 | 이름 | 예 |
|---|---|---|
| 단계 작업 | `feature/<단계 소문자>-<짧은 이름>` | `feature/pa1-postgres`, `feature/po1-skeleton` |
| 단계 밖 버그 | `fix/<이름>` | `fix/eot-double-call` |
| 단계 밖 구조 변경 | `refactor/<이름>` | `refactor/reversal-transaction-split` |
| 설정 · CI | `chore/<이름>` · `ci/<이름>` | `ci/github-actions-testcontainers` |
| 문서 | `docs/<이름>` 또는 `develop` 직접 | |

- `main` · `develop`에 코드 커밋을 직접 올리지 않는다. **문서만 바꾼 커밋(`docs`)은 `develop`에 바로 올려도 된다**
- Codex · Claude 세션이 만든 브랜치 이름(`codex/…` · `claude/…`)도 단계 작업이면 위 규칙 이름으로 만든다

#### 단계 하나 = 브랜치 하나 = PR 하나 (2026-12-24 사용자 결정)

- **브랜치:** 단계를 시작할 때 최신 `develop`에서 하나만 만든다 (예: `feature/po1-skeleton`). 그 단계의 작업은 끝날 때까지 이 브랜치 하나에서 한다
- **작업:** Codex가 만든 코드도 사람이 직접 짠 코드도 그 브랜치에 커밋으로만 쌓는다. Codex용 브랜치나 PR은 따로 만들지 않는다. AI가 만든 커밋은 `Co-Authored-By` 줄로 구분한다
- **PR:** 단계가 끝나면 `develop`으로 PR 하나만 올린다. CI 통과 뒤 사용자가 머지하고 브랜치는 지운다
- **동시 작업:** 사용자가 그 브랜치에서 직접 코딩하는 동안 Claude · Codex는 그 브랜치에 푸시하지 않는다. 사용자가 끝났다고 알린 뒤 최신 상태를 받아 이어간다

### PR

- 제목: `[단계] 한국어 요약` (예: `[PA1] PostgreSQL 통일 · Recovery 기본 켜기`). 단계 밖이면 커밋 제목 형식
- 본문: 단계 명세(`docs/impl/…`) 링크, 바뀐 것, 확인한 테스트, 명세와 다르게 한 것
- **머지 방식: Merge commit** (Squash · Rebase 쓰지 않음). 커밋 단위 이력이 eval 근거다
- CI 통과 뒤 사용자가 머지한다. AI는 머지하지 않는다
- `develop` → `main`은 마일스톤(M1 ~ M5, Retail-Platform `docs/phase3.md` 5장)마다 `Merge develop into main: <마일스톤 요약>` PR

### 구현 흐름과 확인 시점 — Claude가 Codex를 부르고 검증, 사용자가 승인

| 순서 | 누가 | 하는 일 |
|---|---|---|
| 1 | Claude | 설계 · 구현할 것을 총정리한다: 단계 명세(`docs/impl/…`)와 Codex 작업 지시 (범위 · 완료 기준) |
| 2 | Claude → Codex | Codex를 호출한다. **Codex는 작업 트리만 바꾸고 커밋 · 푸시하지 않는다** |
| 3 | Claude | Codex 결과 diff를 검증한다: 명세 대조, `./gradlew build`, 숨김 테스트, ArchUnit, 리뷰 |
| 4 | Claude → 사용자 | 검증 결과를 보고한다: 바뀐 파일, 통과 · 실패, 지적 사항, 판정(수정 필요 / 커밋 가능) |
| 5a | Claude → Codex | 수정할 것이 있으면 지적을 담아 Codex를 **다시 호출**하고 3으로 (재호출 횟수는 eval에 남김) |
| 5b | Claude | 수정할 것이 없으면 **사용자 확인 뒤** 커밋 · 푸시 |
| 6 | 사용자 | PR 생성 · 머지 결정. AI는 머지하지 않는다 |

- AI는 사용자 확인 없이 커밋 · 푸시하지 않는다.
- Codex 결과를 고치는 것은 Codex 재호출이 원칙이다. 사용자가 직접 고친 커밋에는 `Co-Authored-By` 줄을 붙이지 않는다.
