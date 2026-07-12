package com.hd.lab.audit;

import com.hd.lab.audit.controller.OperationAuditController;
import com.hd.lab.system.controller.SystemUserController;
import org.junit.jupiter.api.Test;
import java.util.Arrays;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuditParameterMetadataTest {
    @Test void compilerRetainsNamesNeededBySpringAndAuditExpressions() {
        var page=Arrays.stream(OperationAuditController.class.getDeclaredMethods()).filter(m->m.getName().equals("page")).findFirst().orElseThrow();
        var roles=Arrays.stream(SystemUserController.class.getDeclaredMethods()).filter(m->m.getName().equals("roles")&&m.getParameterCount()==3).findFirst().orElseThrow();
        assertTrue(page.getParameters()[0].isNamePresent());
        assertTrue(roles.getParameters()[0].isNamePresent());
    }
}
