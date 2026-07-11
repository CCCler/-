package com.hd.lab.extensions;

import com.hd.lab.common.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
public class ExtensionCatalogController {

    private final ExtensionCatalogService service;

    public ExtensionCatalogController(ExtensionCatalogService service) {
        this.service = service;
    }

    @GetMapping("/api/extensions/modules")
    public ApiResponse<List<Map<String, Object>>> modules() {
        return ApiResponse.success(service.modules());
    }
}
