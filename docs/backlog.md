# 나중에 설계할 것 (Retail-POS 안)

한 시스템(Retail-POS) 안에서 끝나는 미룬 항목. 시스템 간 항목은 Retail-Platform `docs/backlog.md`.

- 2026-12-09 Retail-Platform `docs/backlog.md`의 "Retail-POS 안" 절에서 옮김.

Retail-POS 정리 중 발견 (2026-11-20, Retail-POS `main` `fc282eb` 기준).

## 장바구니 저장소 · 동시성
- **해결 (P02 2.4):** 장바구니를 DB(거래 행 + 거래 라인)로 옮기고 인메모리 맵을 없앤다. 아래는 이전 기록.
- 장바구니는 인메모리. 같은 거래 키에 동시 요청이 오면 수량 변경 · 취소가 원자적이지 않음 (서로 다른 거래끼리는 안전 — `ConcurrentPosIntegrationTest`).
- 현재 전제: "한 거래는 한 단말(POS/키오스크)이 다룬다" — 코드 주석에 기록됨.
- 장바구니를 Redis · DB로 옮기거나 서버를 여러 대로 늘릴 때 동시성 정책과 함께 결정. 재기동 시 장바구니 유실 여부가 Q9와 연결됨.

## 미사용 코드 정리 (refactor)
- `domain/model/product/Product.java` — 클래스 전체 미사용 (상품 조회는 `ProductQueryDto`). 상품/메뉴 모델 설계 시 재사용 또는 삭제 결정 (ADR-0007: 상품은 ERP 사본).
- `Cart.getCartLineQty()` — 호출처 없음.
- `Payment`의 편의 메서드 `paymentId()` · `posNo()` · `tranNo()` · `requestedAt()` — 호출처 없음 (JSON 직렬화 대상 아님).

## 스키마 주석 불일치
- `schema.sql`의 `SALES.APPROVED_AT` · `RECEIPT_JOURNAL.APPROVED_AT` 주석은 "ISO8601"이지만 실제 저장 형식은 `yyyy-MM-dd HH:mm:ss` (Asia/Seoul).
- 운영 DB에서 추출한 파일이라 운영 스키마 주석부터 고쳐야 함 → 스키마 정리 시 Retail-POS `docs/schema-issues.md`와 함께.

## 문서 정정
- Retail-POS CLAUDE.md "미완성 부분"의 "`ProductController`의 엔드포인트는 주석 처리됨" → 실제로는 경로(`/api/products`)만 있고 엔드포인트 없음. 상품/메뉴 API 추가 시 갱신.

## 기존 보류 항목 (Retail-POS `docs/bugfix-plan.md` · `api-change-plan.md`)
- ~~B12c 성인 인증~~ → 설계 완료 (P04 2.7, 2026-12-19), B14b 계산원(현재 "테스터" 고정 → ADR-0011), B12d 재고 부족 차단(정책상 허용 → ADR-0010), B17 enum ↔ DB CHECK 불일치, T2 조회 트랜잭션, L5 결제 수단별 저장 정책(카드).
- `CartResDto` · `CartSummaryResDto` 필드가 현재 동일 (분리 유지 결정). 판매 응답 `storeCd` ↔ 장바구니 `strCd` 키 이름 불일치.

## 2단계에서 미룬 것
- 보류(거래 잠시 두기): 번호 행방 규칙 추가 필요 (P02 2.3).
- 시재 중간 입금 · 출금(회수): 마감 요약 · 대사 범위 확장 (P02 2.2).
- 충돌 거부된 판매의 새 거래번호 재발번 절차 (P03 1.4). 마감된 날의 마감 요약과 얽힘.
- 다른 점포 거래 반품 (P05 2.1). 본사 경유 조회 필요.
- 셀프 계산대의 성인 상품 (P04 2.7 #6, [pos-grill.md](pos-grill.md) 2-Q5). 셀프 계산대를 설계할 때 정한다. 검토할 아이디어:
  - 셀프 계산대가 근처 POS로 승인 요청을 보내고 POS의 점원이 승인 (직접 통신보다 점포 서버 경유가 나음)
  - 성인 상품이 담기면 결제 화면으로 못 넘어가고 직원 호출이 자동으로 켜지며, 직원이 처리할 때까지 화면 고정

## 다른 레포에 반영할 것
- Retail-Platform `contracts/기준정보-배포.md` · Retail-ERP: `PRODUCT`에 `adultOnly` 추가 (P06 2장, [pos-grill.md](pos-grill.md) 2-Q1). **POS 2단계 시작 전 ERP E05 그릴미 때 한다** (P07 3장 "단계를 시작하기 전에 할 것").
