package com.hd.lab.audit.controller;

import com.hd.lab.audit.annotation.OperationAudit;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import com.hd.lab.audit.dto.OperationAuditQuery;

class OperationAuditControllerContractTest {

    @Test
    void auditQueryEndpointsNeverAuditThemselves() {
        assertFalse(OperationAuditController.class.isAnnotationPresent(OperationAudit.class));
        for (Method method : OperationAuditController.class.getDeclaredMethods()) {
            assertFalse(method.isAnnotationPresent(OperationAudit.class), method.getName());
        }
    }

    @Test
    void auditPagesAreLimitedToTenRecords() {
        OperationAuditQuery query = new OperationAuditQuery(1, 100, null, null, null, null, null, null, null, null, null, null, null, null);
        assertEquals(10, query.safeSize());
    }
}
