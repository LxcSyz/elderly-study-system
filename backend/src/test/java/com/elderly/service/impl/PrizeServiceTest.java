package com.elderly.service.impl;

import com.elderly.common.BizException;
import com.elderly.entity.Prize;
import com.elderly.entity.PrizeExchange;
import com.elderly.mapper.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PrizeServiceTest {
    private final PrizeMapper prizes = mock(PrizeMapper.class);
    private final PrizeExchangeMapper exchanges = mock(PrizeExchangeMapper.class);
    private final SysUserMapper users = mock(SysUserMapper.class);
    private final PointRecordMapper points = mock(PointRecordMapper.class);
    private final PrizeService service = new PrizeService(prizes, exchanges, users, points, mock(UserMessageMapper.class));

    @Test void rejectsLegacyNegativeCostBeforeChangingBalanceOrStock() {
        Prize prize = new Prize();
        prize.setStatus(1); prize.setStock(1); prize.setPointsCost(-10);
        when(prizes.selectById(1L)).thenReturn(prize);
        assertThrows(BizException.class, () -> service.exchange(2L, 1L));
        verifyNoInteractions(users, exchanges, points);
    }

    @Test void losingStateClaimCannotRefund() {
        PrizeExchange exchange = new PrizeExchange();
        exchange.setId(1L); exchange.setStatus("PENDING"); exchange.setPointsCost(3);
        when(exchanges.selectById(1L)).thenReturn(exchange);
        when(exchanges.update(isNull(), any())).thenReturn(0);
        assertThrows(BizException.class, () -> service.handle(1L, "CANCEL", 2L));
        verifyNoInteractions(users, prizes, points);
    }

    @Test void prizeValidationRejectsNegativeValuesButAllowsZero() {
        try (var factory = jakarta.validation.Validation.buildDefaultValidatorFactory()) {
            Prize prize = new Prize(); prize.setPointsCost(-1); prize.setStock(-1);
            assertEquals(2, factory.getValidator().validate(prize).size());
            prize.setPointsCost(0); prize.setStock(0);
            assertTrue(factory.getValidator().validate(prize).isEmpty());
        }
    }
}
