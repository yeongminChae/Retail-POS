package com.toyproject.pos.integration;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * PostgreSQL 생성 키 (PO1 명세 2.4 · 2.5): useGeneratedKeys keyColumn 소문자, 시드 뒤 setval.
 */
class GeneratedKeyTest extends PosApiTestSupport {

    @Test
    @DisplayName("현금 결제 1건 저장 뒤 SALE_ID · PAYMENT_ID가 채워진다")
    void cashCheckout_fillsGeneratedKeys() throws Exception {
        String tranNo = newTranNo();
        addItem(POS_1, tranNo, CHIPS);
        ok(checkoutCash(POS_1, tranNo, 2000));

        long saleId = saleId(POS_1, tranNo);
        assertThat(saleId).isPositive();

        Long paymentId = jdbc.queryForObject(
                "SELECT PAYMENT_ID FROM PAYMENTS WHERE SALE_ID = ?", Long.class, saleId);
        assertThat(paymentId).isNotNull().isPositive();

        Long linkedSale = jdbc.queryForObject(
                "SELECT COUNT(*) FROM SALE_LINES WHERE SALE_ID = ?", Long.class, saleId);
        assertThat(linkedSale).isEqualTo(1L);
    }

    @Test
    @DisplayName("ID를 직접 넣은 시드 테이블도 다음 번호가 시드 ID 뒤에서 나온다 (setval)")
    void seededTables_sequenceIsAfterSeed() {
        Long maxBrand = jdbc.queryForObject("SELECT MAX(BRAND_ID) FROM BRAND", Long.class);
        Long newBrand = jdbc.queryForObject("""
                INSERT INTO BRAND (BRAND_NAME, CREATED_AT, UPDATED_AT)
                VALUES ('키 확인용', '2025-01-01 00:00:00', '2025-01-01 00:00:00')
                RETURNING BRAND_ID
                """, Long.class);
        try {
            assertThat(newBrand).isGreaterThan(maxBrand);
        } finally {
            jdbc.update("DELETE FROM BRAND WHERE BRAND_ID = ?", newBrand);
        }

        Long maxCategory = jdbc.queryForObject("SELECT MAX(CATEGORY_ID) FROM CATEGORY", Long.class);
        Long newCategory = jdbc.queryForObject("""
                INSERT INTO CATEGORY (CATEGORY_CODE, CATEGORY_NAME, CREATED_AT, UPDATED_AT)
                VALUES ('99', '키 확인용', '2025-01-01 00:00:00', '2025-01-01 00:00:00')
                RETURNING CATEGORY_ID
                """, Long.class);
        try {
            assertThat(newCategory).isGreaterThan(maxCategory);
        } finally {
            jdbc.update("DELETE FROM CATEGORY WHERE CATEGORY_ID = ?", newCategory);
        }
    }
}
