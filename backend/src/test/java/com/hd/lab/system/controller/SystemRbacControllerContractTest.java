package com.hd.lab.system.controller;

import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.lang.reflect.Method;

import static org.assertj.core.api.Assertions.assertThat;

class SystemRbacControllerContractTest {
    @Test
    void everyRbacEndpointDeclaresAuthorityProtection() {
        assertProtected(SystemUserController.class);
        assertProtected(SystemRoleController.class);
        assertProtected(SystemPermissionController.class);
    }

    @Test
    void everyRequestParameterAndPathVariableHasAnExplicitName() {
        for (Class<?> type : new Class<?>[]{SystemUserController.class, SystemRoleController.class}) {
            for (Method method : type.getDeclaredMethods()) {
                for (var parameter : method.getParameters()) {
                    RequestParam requestParam = parameter.getAnnotation(RequestParam.class);
                    if (requestParam != null) {
                        assertThat(requestParam.name().isBlank() && requestParam.value().isBlank())
                            .as(type.getSimpleName() + "." + method.getName())
                            .isFalse();
                    }
                    PathVariable pathVariable = parameter.getAnnotation(PathVariable.class);
                    if (pathVariable != null) {
                        assertThat(pathVariable.name().isBlank() && pathVariable.value().isBlank())
                            .as(type.getSimpleName() + "." + method.getName())
                            .isFalse();
                    }
                }
            }
        }
    }

    private void assertProtected(Class<?> type) {
        for (Method method : type.getDeclaredMethods()) {
            if (method.isSynthetic()) continue;
            assertThat(method.getAnnotation(PreAuthorize.class))
                .as(type.getSimpleName() + "." + method.getName())
                .isNotNull();
        }
    }
}
