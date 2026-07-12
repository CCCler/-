package com.hd.lab.audit.aspect;

import com.hd.lab.audit.annotation.OperationAudit;
import com.hd.lab.audit.context.AuditEvent;
import com.hd.lab.audit.context.AuditChangeContext;
import com.hd.lab.audit.service.OperationAuditService;
import com.hd.lab.audit.support.AuditDataSanitizer;
import com.hd.lab.audit.support.AuditRequestResolver;
import com.hd.lab.common.ApiResponse;
import com.hd.lab.security.LoginUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;
import java.util.UUID;

@Aspect
@Component
public class OperationAuditAspect {
    private static final Logger log = LoggerFactory.getLogger(OperationAuditAspect.class);
    private final OperationAuditService service;
    private final AuditDataSanitizer sanitizer;
    public OperationAuditAspect(OperationAuditService service, AuditDataSanitizer sanitizer) { this.service=service; this.sanitizer=sanitizer; }

    @Around("@annotation(definition)")
    public Object audit(ProceedingJoinPoint point, OperationAudit definition) throws Throwable {
        AuditChangeContext.clear();
        long started = System.nanoTime(); Object result = null; Throwable failure = null;
        try { result = point.proceed(); return result; }
        catch (Throwable ex) { failure = ex; throw ex; }
        finally { persist(point, definition, result, failure, (int)Math.max(1,(System.nanoTime()-started)/1_000_000)); }
    }

    private void persist(ProceedingJoinPoint point, OperationAudit d, Object result, Throwable failure, int costMs) {
        try {
            ServletRequestAttributes attrs=(ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            HttpServletRequest request=attrs==null?null:attrs.getRequest(); HttpServletResponse response=attrs==null?null:attrs.getResponse();
            LoginUser user=currentUser(); int businessCode=result instanceof ApiResponse<?> api?api.getCode():(failure==null?0:50000);
            MethodSignature signature=(MethodSignature)point.getSignature();
            AuditEvent event=new AuditEvent("AUD-"+UUID.randomUUID(),d.module(),bizId(d.bizIdExpression(),signature.getParameterNames(),point.getArgs()),d.bizType(),d.action(),d.operationName(),d.type().name(),
                user==null?null:user.getUserId(),user==null?null:user.getUsername(),user==null?null:user.getRealName(),user==null?null:String.join(",",user.getRoles()),null,
                request==null?null:request.getMethod(),request==null?null:request.getRequestURI(),signature.getDeclaringTypeName()+"."+signature.getName(),
                d.recordRequest()?sanitizer.sanitize(point.getArgs()):null,d.recordResponse()?sanitizer.sanitize(result):null,AuditChangeContext.take(),
                AuditRequestResolver.ip(request),AuditRequestResolver.userAgent(request),AuditRequestResolver.traceId(request),failure==null&&businessCode==0,
                response==null?200:response.getStatus(),businessCode,failure==null?null:failure.getClass().getName(),failure==null?null:failure.getMessage(),costMs,"WEB","backend-api",LocalDateTime.now());
            service.save(event);
        } catch (RuntimeException ex) { log.error("Operation audit persistence failed for {}", point.getSignature().toShortString(), ex); }
    }
    private LoginUser currentUser(){Authentication a=SecurityContextHolder.getContext().getAuthentication();return a!=null&&a.getPrincipal() instanceof LoginUser u?u:null;}
    private Long bizId(String expression,String[] names,Object[] args){if(expression==null||!expression.startsWith("#"))return null;String key=expression.substring(1);for(int i=0;i<names.length;i++)if(key.equals(names[i])&&args[i] instanceof Number n)return n.longValue();return null;}
}
