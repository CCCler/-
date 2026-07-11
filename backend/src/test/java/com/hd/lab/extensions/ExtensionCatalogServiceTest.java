package com.hd.lab.extensions;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hd.lab.extensions.mapper.ExtensionCatalogMapper;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ExtensionCatalogServiceTest {

    @Test
    void readsModuleConfigurationAndEndpointsFromDatabaseRows() {
        ExtensionCatalogMapper mapper = mock(ExtensionCatalogMapper.class);
        ExtensionCatalogService service = new ExtensionCatalogService(mapper, new ObjectMapper());
        when(mapper.selectModules()).thenReturn(List.of(Map.of(
            "key", "sample",
            "name", "Sample",
            "subsystem", "Inspection",
            "description", "Sample inspection",
            "rolesJson", "[\"researcher\"]",
            "statusesJson", "[\"enabled\"]",
            "featuresJson", "[{\"title\":\"Register\",\"description\":\"Create sample\"}]",
            "flowJson", "[\"register\"]",
            "tablesJson", "[\"sample\"]"
        )));
        when(mapper.selectEndpoints("sample")).thenReturn(List.of(Map.of("path", "/api/samples")));

        List<Map<String, Object>> modules = service.modules();

        assertThat(modules).singleElement().satisfies(module -> {
            assertThat(module.get("key")).isEqualTo("sample");
            assertThat(module.get("roles")).isEqualTo(List.of("researcher"));
            assertThat(module.get("endpoints")).isEqualTo(List.of(Map.of("path", "/api/samples")));
        });
    }
}
