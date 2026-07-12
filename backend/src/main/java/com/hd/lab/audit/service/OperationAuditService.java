package com.hd.lab.audit.service;

import com.hd.lab.audit.context.AuditEvent;

@FunctionalInterface
public interface OperationAuditService { void save(AuditEvent event); }
