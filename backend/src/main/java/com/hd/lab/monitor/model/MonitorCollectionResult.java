package com.hd.lab.monitor.model;

import java.time.LocalDateTime;
import java.util.List;

public record MonitorCollectionResult(String snapshotBatchNo, String nodeKey, LocalDateTime collectedAt,
                                      long collectionDurationMs, boolean partial, List<String> errors,
                                      List<CollectedMetric> metrics) {}
