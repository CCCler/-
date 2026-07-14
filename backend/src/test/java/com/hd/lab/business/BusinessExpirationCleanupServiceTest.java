package com.hd.lab.business;

import com.hd.lab.business.mapper.BusinessMapper;
import com.hd.lab.business.service.BusinessExpirationCleanupService;
import org.junit.jupiter.api.Test;
import org.springframework.scheduling.annotation.Scheduled;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class BusinessExpirationCleanupServiceTest {

    @Test
    void cleanupRunsAutomaticallyEveryMinuteByDefault() throws NoSuchMethodException {
        Scheduled scheduled = BusinessExpirationCleanupService.class
            .getMethod("cleanupExpiredRecords")
            .getAnnotation(Scheduled.class);

        assertThat(scheduled).isNotNull();
        assertThat(scheduled.fixedDelayString()).isEqualTo("${app.business.expiration-cleanup-delay-ms:60000}");
    }

    @Test
    void cleanupLogicallyDeletesExpiredReservationsAndBorrows() {
        BusinessMapper mapper = mock(BusinessMapper.class);
        when(mapper.deleteExpiredReservations()).thenReturn(2);
        when(mapper.deleteExpiredBorrows()).thenReturn(3);
        BusinessExpirationCleanupService service = new BusinessExpirationCleanupService(mapper);

        BusinessExpirationCleanupService.CleanupResult result = service.cleanupExpiredRecords();

        assertThat(result.reservations()).isEqualTo(2);
        assertThat(result.borrows()).isEqualTo(3);
        var ordered = inOrder(mapper);
        ordered.verify(mapper).deleteExpiredReservations();
        ordered.verify(mapper).deleteExpiredBorrows();
    }
}
