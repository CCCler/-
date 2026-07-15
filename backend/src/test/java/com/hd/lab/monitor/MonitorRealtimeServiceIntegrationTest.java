package com.hd.lab.monitor;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Map;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class MonitorRealtimeServiceIntegrationTest {
    @Autowired MonitorRealtimeService service;

    @Test
    void aggregatesRealtimeOverviewFromTheConfiguredDatabase() {
        Map<String, Object> result = service.overview(null, null, null, null, null);
        assertTrue(result.containsKey("summary"));
        assertTrue(result.containsKey("environment"));
        assertTrue(result.containsKey("devices"));
        assertTrue(result.containsKey("efficiency"));
        assertTrue(result.containsKey("abnormal"));
    }

    @Autowired MonitorP15Service mapService;

    @Test
    void loadsAndFiltersTheConfiguredLaboratoryMap() {
        Map<String, Object> result = mapService.mapOverview("BUILDING-INFO", "3F", null, "A301");
        assertTrue(result.containsKey("summary"));
        assertTrue(result.containsKey("laboratories"));
        assertTrue(result.containsKey("buildings"));
        assertTrue(result.containsKey("floors"));
        List<Map<String, Object>> rooms = (List<Map<String, Object>>) result.get("laboratories");
        assertTrue(rooms.stream().allMatch(room -> String.valueOf(room.get("room_code")).contains("A301")));
        if (!rooms.isEmpty()) {
            long laboratoryId = ((Number) rooms.get(0).get("laboratory_id")).longValue();
            Map<String, Object> detail = mapService.mapDetail(laboratoryId);
            assertEquals(laboratoryId, ((Number) detail.get("id")).longValue());
            assertTrue(detail.containsKey("environment"));
            assertTrue(detail.containsKey("energyToday"));

            String status = String.valueOf(rooms.get(0).get("runtime_status"));
            Map<String, Object> statusResult = mapService.mapOverview("BUILDING-INFO", "3F", status, null);
            List<Map<String, Object>> statusRooms = (List<Map<String, Object>>) statusResult.get("laboratories");
            assertTrue(statusRooms.stream().allMatch(room -> status.equals(room.get("runtime_status"))));
        }
    }

    @Test
    void dashboardAlwaysReturnsACompleteSevenDayEnergyTrend() {
        Map<String, Object> dashboard = mapService.dashboard();
        List<Map<String, Object>> trend = (List<Map<String, Object>>) dashboard.get("energyTrend");
        assertEquals(7, trend.size());
        assertTrue(trend.stream().allMatch(point -> point.containsKey("label") && point.containsKey("value")));
    }
}
