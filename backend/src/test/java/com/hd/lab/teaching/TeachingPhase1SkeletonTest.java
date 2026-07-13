package com.hd.lab.teaching;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = "app.monitor.scheduling-enabled=false")
class TeachingPhase1SkeletonTest {

    private static final List<String> REQUIRED_TABLES = List.of(
        "teaching_class",
        "student_class",
        "course_class",
        "experiment_process",
        "experiment_attendance",
        "experiment_process_equipment",
        "score_history"
    );

    @Autowired
    private ApplicationContext applicationContext;

    @Test
    void teachingPackagesAndEnumsAreAvailable() {
        assertDoesNotThrow(() -> Class.forName("com.hd.lab.teaching.controller.package-info"));
        assertDoesNotThrow(() -> Class.forName("com.hd.lab.teaching.service.package-info"));
        assertDoesNotThrow(() -> Class.forName("com.hd.lab.teaching.dto.package-info"));
        assertDoesNotThrow(() -> Class.forName("com.hd.lab.teaching.vo.package-info"));
        assertDoesNotThrow(() -> Class.forName("com.hd.lab.teaching.entity.package-info"));
        assertDoesNotThrow(() -> Class.forName("com.hd.lab.teaching.enums.TaskStatus"));
        assertDoesNotThrow(() -> Class.forName("com.hd.lab.teaching.enums.SubmissionStatus"));
        assertDoesNotThrow(() -> Class.forName("com.hd.lab.teaching.enums.ProcessStatus"));
    }

    @Test
    void teachingMapperIsDiscoveredBySpring() throws Exception {
        Class<?> mapperType = Class.forName("com.hd.lab.teaching.mapper.TeachingSchemaMapper");
        assertTrue(applicationContext.getBeansOfType(mapperType).size() == 1,
            "TeachingSchemaMapper should be registered exactly once by @MapperScan");
    }

    @Test
    void migrationCreatesEveryPhaseOneTableWithLifecycleColumns() throws Exception {
        Path migration = Path.of("..", "database", "migration", "teaching-management-v1.sql");
        assertTrue(Files.exists(migration), "Consolidated teaching migration script should exist");
        String sql = Files.readString(migration).toLowerCase().replace("`", "");

        for (String table : REQUIRED_TABLES) {
            assertTrue(sql.contains("create table if not exists " + table), "missing table " + table);
        }
        assertTrue(count(sql, "id bigint(20) not null auto_increment") >= REQUIRED_TABLES.size());
        assertTrue(count(sql, "created_at datetime not null default current_timestamp") >= REQUIRED_TABLES.size());
        assertTrue(count(sql, "updated_at datetime not null default current_timestamp on update current_timestamp") >= REQUIRED_TABLES.size());
        assertTrue(count(sql, "deleted tinyint(4) not null default '0'") >= REQUIRED_TABLES.size());
    }

    private long count(String value, String fragment) {
        return value.lines().filter(line -> line.contains(fragment)).count();
    }
}
