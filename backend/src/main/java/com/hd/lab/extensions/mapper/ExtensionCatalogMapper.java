package com.hd.lab.extensions.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface ExtensionCatalogMapper {

    @Select("""
        SELECT module_key AS `key`, module_name AS name, subsystem, description,
               roles_json AS rolesJson, statuses_json AS statusesJson, features_json AS featuresJson,
               flow_json AS flowJson, tables_json AS tablesJson
        FROM extension_module
        WHERE enabled = 1
        ORDER BY sort_order, id
        """)
    List<Map<String, Object>> selectModules();

    @Select("""
        SELECT feature, method, path, request_text AS request, response_text AS response,
               permission_text AS permission, status_text AS status
        FROM extension_module_endpoint
        WHERE module_key = #{moduleKey}
        ORDER BY sort_order, id
        """)
    List<Map<String, Object>> selectEndpoints(String moduleKey);
}
