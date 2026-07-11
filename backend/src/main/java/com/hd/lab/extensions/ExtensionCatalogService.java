package com.hd.lab.extensions;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hd.lab.extensions.mapper.ExtensionCatalogMapper;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ExtensionCatalogService {

    private final ExtensionCatalogMapper mapper;
    private final ObjectMapper objectMapper;

    public ExtensionCatalogService(ExtensionCatalogMapper mapper, ObjectMapper objectMapper) {
        this.mapper = mapper;
        this.objectMapper = objectMapper;
    }

    public List<Map<String, Object>> modules() {
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> row : mapper.selectModules()) {
            Map<String, Object> module = new LinkedHashMap<>(row);
            String key = String.valueOf(module.remove("key"));
            module.put("key", key);
            module.put("roles", readJson(module.remove("rolesJson")));
            module.put("statuses", readJson(module.remove("statusesJson")));
            module.put("features", readJson(module.remove("featuresJson")));
            module.put("flow", readJson(module.remove("flowJson")));
            module.put("tables", readJson(module.remove("tablesJson")));
            module.put("endpoints", mapper.selectEndpoints(key));
            result.add(module);
        }
        return result;
    }

    private Object readJson(Object value) {
        try {
            return objectMapper.readValue(String.valueOf(value), new TypeReference<Object>() { });
        } catch (Exception exception) {
            throw new IllegalStateException("invalid extension module configuration", exception);
        }
    }
}
