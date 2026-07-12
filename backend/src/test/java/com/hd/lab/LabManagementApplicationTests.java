package com.hd.lab;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "app.monitor.scheduling-enabled=false")
class LabManagementApplicationTests {

    @Test
    void contextLoads() {
    }
}
