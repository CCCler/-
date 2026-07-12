package com.hd.lab.monitor.model;

import java.time.LocalDateTime;

public record MonitorCollectionContext(String snapshotBatchNo, String nodeKey, LocalDateTime collectedAt) {}
