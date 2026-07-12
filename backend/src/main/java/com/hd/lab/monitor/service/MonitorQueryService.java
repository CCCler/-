package com.hd.lab.monitor.service;

import com.hd.lab.monitor.config.MonitorProperties;
import com.hd.lab.monitor.model.CollectedMetric;
import com.hd.lab.monitor.model.MonitorCollectionResult;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class MonitorQueryService {
    private final MonitorCollectionService collections; private final MonitorSnapshotService snapshots;
    private final MonitorProperties properties; private final JdbcTemplate jdbc;
    public MonitorQueryService(MonitorCollectionService collections,MonitorSnapshotService snapshots,MonitorProperties properties,JdbcTemplate jdbc){this.collections=collections;this.snapshots=snapshots;this.properties=properties;this.jdbc=jdbc;}

    public Map<String,Object> realtime(String category){
        MonitorCollectionResult result=collections.collect();
        List<CollectedMetric> metrics=result.metrics().stream().filter(m->category==null||category.equals(m.category())).toList();
        Map<String,Object> response=new LinkedHashMap<>();response.put("nodeKey",result.nodeKey());response.put("collectedAt",result.collectedAt());
        response.put("collectionDurationMs",result.collectionDurationMs());response.put("partial",result.partial());response.put("errors",result.errors());response.put("metrics",metrics);return response;
    }

    public List<Map<String,Object>> trend(String metricCode,String dimensionKey,LocalDateTime start,LocalDateTime end){return snapshots.trend(properties.requiredNodeKey(),metricCode,dimensionKey,start,end);}

    public Map<String,Object> operationPerformance(LocalDateTime start,LocalDateTime end){
        List<Map<String,Object>> rows=jdbc.queryForList("""
            SELECT module,action,controller_method AS controllerMethod,COUNT(*) sampleCount,
              SUM(success=1) successCount,SUM(success=0) failureCount,AVG(cost_ms) averageCostMs,MAX(cost_ms) maxCostMs
            FROM operation_log WHERE created_at BETWEEN ? AND ? AND cost_ms IS NOT NULL AND controller_method IS NOT NULL
            GROUP BY module,action,controller_method ORDER BY sampleCount DESC LIMIT ?
            """,Timestamp.valueOf(start),Timestamp.valueOf(end),Math.max(1,Math.min(properties.getPerformanceTopN(),100)));
        return Map.of("scope","KEY_BUSINESS_OPERATIONS","startTime",start,"endTime",end,"items",rows);
    }

    public Map<String,Object> openApiPerformance(LocalDateTime start,LocalDateTime end){
        List<Map<String,Object>> rows=jdbc.queryForList("""
            SELECT COALESCE(c.client_code,'unknown') clientCode,l.method,l.path,COUNT(*) sampleCount,
              SUM(l.status_code<400) successCount,SUM(l.status_code>=400) failureCount,AVG(l.cost_ms) averageCostMs,MAX(l.cost_ms) maxCostMs
            FROM api_log l LEFT JOIN api_client c ON c.id=l.client_id WHERE l.created_at BETWEEN ? AND ?
            GROUP BY c.client_code,l.method,l.path ORDER BY sampleCount DESC LIMIT ?
            """,Timestamp.valueOf(start),Timestamp.valueOf(end),Math.max(1,Math.min(properties.getPerformanceTopN(),100)));
        return Map.of("scope","THIRD_PARTY_OPEN_API","startTime",start,"endTime",end,"items",rows);
    }
}
