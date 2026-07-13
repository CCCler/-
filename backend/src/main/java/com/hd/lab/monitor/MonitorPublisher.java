package com.hd.lab.monitor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import java.util.Map;
@Component public class MonitorPublisher {private final SimpMessagingTemplate template;public MonitorPublisher(SimpMessagingTemplate t){template=t;}public void send(String type,Object data){template.convertAndSend("/topic/monitor", Map.of("type",type,"data",data));}}
