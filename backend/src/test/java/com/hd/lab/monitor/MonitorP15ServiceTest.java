package com.hd.lab.monitor;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import java.time.LocalDateTime;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class MonitorP15ServiceTest {
 @Test void unknownOccupancyIsNeverAssumedEmpty(){
  JdbcTemplate db=mock(JdbcTemplate.class);when(db.queryForList(startsWith("SELECT occupancy_status"),any(Object[].class))).thenReturn(List.of());when(db.queryForObject(startsWith("SELECT COUNT(*)FROM room_reservation"),eq(Long.class),any(Object[].class))).thenReturn(0L);
  MonitorP15Service service=new MonitorP15Service(db,mock(MonitorPublisher.class),mock(MonitorP1Service.class));
  assertEquals("UNKNOWN",service.occupancy(1).get("occupancy_status"));
 }
 @Test void runtimeChangePublishesRealDeviceEvent(){
  JdbcTemplate db=mock(JdbcTemplate.class);when(db.queryForMap(anyString(),any(Object[].class))).thenReturn(new HashMap<>(Map.of("status","IDLE")));
  MonitorPublisher publisher=mock(MonitorPublisher.class);MonitorP15Service service=new MonitorP15Service(db,publisher,mock(MonitorP1Service.class));
  service.runtime(new MonitorRequests.RuntimeStatus(1L,2L,"RUNNING","MANUAL","test",LocalDateTime.now()));
  verify(db,times(2)).update(anyString(),any(Object[].class));verify(publisher).send(eq("DEVICE_STATUS_CHANGED"),any());
 }
}
