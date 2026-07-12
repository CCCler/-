package com.hd.lab.audit.aspect;

import com.hd.lab.audit.annotation.OperationAudit;
import com.hd.lab.system.controller.SystemRoleController;
import com.hd.lab.system.controller.SystemUserController;
import com.hd.lab.business.controller.BusinessController;
import com.hd.lab.memberc.MemberCController;
import com.hd.lab.system.controller.SystemController;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertNotNull;

class AuditedEndpointContractTest {
    @Test
    void criticalRbacMutationsRequireExplicitAuditAnnotations() {
        for (String name : new String[]{"create", "update", "status", "delete", "roles"}) {
            assertNotNull(findAudited(SystemUserController.class, name).getAnnotation(OperationAudit.class), name);
        }
        for (String name : new String[]{"create", "update", "status", "delete", "permissions"}) {
            assertNotNull(findAudited(SystemRoleController.class, name).getAnnotation(OperationAudit.class), name);
        }
        for (String name : new String[]{"approveBorrow", "approveReservation"}) assertNotNull(findAudited(BusinessController.class,name));
        for (String name : new String[]{"approveMaterialApplication", "exportReport"}) assertNotNull(findAudited(MemberCController.class,name));
        assertNotNull(findAudited(SystemController.class,"createBackup"));
    }
    private java.lang.reflect.Method findAudited(Class<?> type, String name) {
        return Arrays.stream(type.getDeclaredMethods()).filter(method -> method.getName().equals(name))
            .filter(method -> method.isAnnotationPresent(OperationAudit.class)).findFirst().orElseThrow();
    }
}
