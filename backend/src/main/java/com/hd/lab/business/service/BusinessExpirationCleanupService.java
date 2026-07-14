package com.hd.lab.business.service;

import com.hd.lab.business.mapper.BusinessMapper;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BusinessExpirationCleanupService {

    private final BusinessMapper businessMapper;

    public BusinessExpirationCleanupService(BusinessMapper businessMapper) {
        this.businessMapper = businessMapper;
    }

    @Scheduled(fixedDelayString = "${app.business.expiration-cleanup-delay-ms:60000}")
    @Transactional
    public CleanupResult cleanupExpiredRecords() {
        int reservations = businessMapper.deleteExpiredReservations();
        int borrows = businessMapper.deleteExpiredBorrows();
        return new CleanupResult(reservations, borrows);
    }

    public record CleanupResult(int reservations, int borrows) {
    }
}
