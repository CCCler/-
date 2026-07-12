package com.hd.lab.audit.annotation;

import com.hd.lab.audit.enums.AuditOperationType;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface OperationAudit {
    String module();
    String action();
    String operationName();
    AuditOperationType type() default AuditOperationType.OTHER;
    String bizType() default "";
    String bizIdExpression() default "";
    boolean recordRequest() default true;
    boolean recordResponse() default false;
}
