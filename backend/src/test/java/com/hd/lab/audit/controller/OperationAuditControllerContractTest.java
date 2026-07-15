package com.hd.lab.audit.controller;

import com.hd.lab.audit.annotation.OperationAudit;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.Arrays;

import org.springframework.web.bind.annotation.GetMapping;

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

    @Test
    void exposesTheRealAuditModuleCatalog() {
        boolean hasModulesEndpoint = Arrays.stream(OperationAuditController.class.getDeclaredMethods())
            .map(method -> method.getAnnotation(GetMapping.class))
            .filter(annotation -> annotation != null)
            .flatMap(annotation -> Arrays.stream(annotation.value()))
            .anyMatch("/modules"::equals);

        assertEquals(true, hasModulesEndpoint);
    }
}
