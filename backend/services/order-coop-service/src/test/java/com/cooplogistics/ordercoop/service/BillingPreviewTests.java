package com.cooplogistics.ordercoop.service;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.Map;
import static org.assertj.core.api.Assertions.*;
class BillingPreviewTests {
    @Test void exactLargestRemainderWithStableTieBreak(){
        var lines=BillingPreview.split(new BigDecimal("10.00"),Map.of(3L,BigDecimal.ONE,2L,BigDecimal.ONE,1L,BigDecimal.ONE));
        assertThat(lines.getFirst()).isEqualTo(new BillingPreview.Line(1,new BigDecimal("3.34")));
        assertThat(lines.stream().map(BillingPreview.Line::montant).reduce(BigDecimal.ZERO,BigDecimal::add)).isEqualByComparingTo("10.00");
    }
}
