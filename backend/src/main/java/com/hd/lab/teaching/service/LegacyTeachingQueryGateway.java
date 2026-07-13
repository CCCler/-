package com.hd.lab.teaching.service;

import com.hd.lab.memberc.MemberCService;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;

@Component
public class LegacyTeachingQueryGateway {

    private static final int BATCH_SIZE = 100;

    private final MemberCService memberCService;

    public LegacyTeachingQueryGateway(MemberCService memberCService) {
        this.memberCService = memberCService;
    }

    public List<Map<String, Object>> courses() {
        return load(page -> memberCService.listCourses(page, BATCH_SIZE));
    }

    public List<Map<String, Object>> tasks() {
        return load(page -> memberCService.listExperimentTasks(page, BATCH_SIZE));
    }

    public List<Map<String, Object>> submissions() {
        // The gateway needs an unscoped legacy snapshot; TeachingQueryService applies the authoritative scope.
        return load(page -> memberCService.listExperimentSubmissions(page, BATCH_SIZE, null));
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> load(IntFunction<Map<String, Object>> loader) {
        List<Map<String, Object>> result = new ArrayList<>();
        int page = 1;
        long total;
        do {
            Map<String, Object> data = loader.apply(page++);
            Object records = data.get("records");
            if (records instanceof List<?> list) {
                result.addAll((List<Map<String, Object>>) list);
            }
            Object totalValue = data.get("total");
            total = totalValue instanceof Number number ? number.longValue() : result.size();
        } while (result.size() < total);
        return result;
    }
}
