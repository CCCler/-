package com.hd.lab.system.mapper;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;
import java.util.Map;

@Mapper
public interface SystemManagementMapper {

    @Select("""
        SELECT id, username, real_name AS realName, phone, email, dept, user_type AS userType,
               status, last_login_at AS lastLoginAt, created_at AS createdAt, updated_at AS updatedAt
        FROM sys_user
        WHERE deleted = 0
          AND (#{keyword} IS NULL OR #{keyword} = ''
               OR username LIKE CONCAT('%', #{keyword}, '%')
               OR real_name LIKE CONCAT('%', #{keyword}, '%')
               OR dept LIKE CONCAT('%', #{keyword}, '%'))
          AND (#{status} IS NULL OR #{status} = '' OR status = #{status})
        ORDER BY id
        """)
    List<Map<String, Object>> selectUsers(@Param("keyword") String keyword, @Param("status") String status);

    @Select("SELECT COUNT(*) FROM sys_user WHERE id = #{id} AND deleted = 0")
    int countUserById(@Param("id") Long id);

    @Select("SELECT COUNT(*) FROM sys_user WHERE username = #{username} AND deleted = 0")
    int countUserByUsername(@Param("username") String username);

    @Insert("""
        INSERT INTO sys_user
        (username, password, real_name, phone, email, dept, user_type, status, created_by, updated_by, deleted)
        VALUES (#{username}, #{password}, #{realName}, #{phone}, #{email}, #{dept}, #{userType}, #{status}, #{operatorId}, #{operatorId}, 0)
        """)
    int insertUser(@Param("username") String username, @Param("password") String password,
                   @Param("realName") String realName, @Param("phone") String phone,
                   @Param("email") String email, @Param("dept") String dept,
                   @Param("userType") String userType, @Param("status") String status,
                   @Param("operatorId") Long operatorId);

    @Update("""
        UPDATE sys_user
        SET real_name = #{realName}, phone = #{phone}, email = #{email}, dept = #{dept},
            user_type = #{userType}, updated_by = #{operatorId}
        WHERE id = #{id} AND deleted = 0
        """)
    int updateUser(@Param("id") Long id, @Param("realName") String realName,
                   @Param("phone") String phone, @Param("email") String email,
                   @Param("dept") String dept, @Param("userType") String userType,
                   @Param("operatorId") Long operatorId);

    @Update("UPDATE sys_user SET status = #{status}, updated_by = #{operatorId} WHERE id = #{id} AND deleted = 0")
    int updateUserStatus(@Param("id") Long id, @Param("status") String status, @Param("operatorId") Long operatorId);

    @Select("""
        SELECT id, role_code AS roleCode, role_name AS roleName, description, status, created_at AS createdAt
        FROM sys_role
        WHERE deleted = 0
        ORDER BY id
        """)
    List<Map<String, Object>> selectRoles();

    @Select("""
        SELECT id, permission_code AS permissionCode, permission_name AS permissionName,
               resource, action, permission_type AS permissionType, parent_id AS parentId,
               sort_order AS sortOrder, status
        FROM sys_permission
        WHERE deleted = 0
        ORDER BY sort_order, id
        """)
    List<Map<String, Object>> selectPermissions();

    @Select({
        "<script>",
        "SELECT COUNT(*) FROM sys_role WHERE deleted = 0 AND id IN",
        "<foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach>",
        "</script>"
    })
    int countRolesByIds(@Param("ids") List<Long> ids);

    @Select({
        "<script>",
        "SELECT COUNT(*) FROM sys_permission WHERE deleted = 0 AND id IN",
        "<foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach>",
        "</script>"
    })
    int countPermissionsByIds(@Param("ids") List<Long> ids);

    @Select("SELECT COUNT(*) FROM sys_role WHERE id = #{id} AND deleted = 0")
    int countRoleById(@Param("id") Long id);

    @Delete("DELETE FROM sys_user_role WHERE user_id = #{userId}")
    int deleteUserRoles(@Param("userId") Long userId);

    @Insert("INSERT IGNORE INTO sys_user_role (user_id, role_id) VALUES (#{userId}, #{roleId})")
    int insertUserRole(@Param("userId") Long userId, @Param("roleId") Long roleId);

    @Delete("DELETE FROM sys_role_permission WHERE role_id = #{roleId}")
    int deleteRolePermissions(@Param("roleId") Long roleId);

    @Insert("INSERT IGNORE INTO sys_role_permission (role_id, permission_id) VALUES (#{roleId}, #{permissionId})")
    int insertRolePermission(@Param("roleId") Long roleId, @Param("permissionId") Long permissionId);

    @Select("""
        SELECT l.id, c.client_code AS clientId, l.path AS endpoint, l.method,
               l.status_code AS status, l.status_code AS statusCode,
               l.cost_ms AS costMs, l.cost_ms AS durationMs,
               l.created_at AS createdAt, l.created_at AS calledAt,
               c.client_name AS operator
        FROM api_log l
        LEFT JOIN api_client c ON c.id = l.client_id
        ORDER BY l.created_at DESC, l.id DESC
        LIMIT 50
        """)
    List<Map<String, Object>> selectApiLogs();

    @Select("""
        SELECT c.id, c.client_code AS clientId, c.client_name AS systemName,
               COALESCE((
                   SELECT CONCAT(l.method, ' ', l.path)
                   FROM api_log l
                   WHERE l.client_id = c.id
                   ORDER BY l.created_at DESC, l.id DESC
                   LIMIT 1
               ), '-') AS recentEndpoint,
               CASE c.status WHEN 'enabled' THEN '启用' WHEN 'disabled' THEN '停用' ELSE c.status END AS status,
               c.created_at AS createdAt,
               c.updated_at AS updatedAt
        FROM api_client c
        WHERE c.deleted = 0
        ORDER BY c.id
        """)
    List<Map<String, Object>> selectApiClients();

    @Select("""
        SELECT MIN(id) AS id, dict_type AS dictCode, dict_type AS dictName,
               COUNT(*) AS itemCount,
               SUM(CASE WHEN enabled = 1 THEN 1 ELSE 0 END) AS enabledCount
        FROM data_dictionary
        GROUP BY dict_type
        ORDER BY dict_type
        """)
    List<Map<String, Object>> selectDataDictionaries();

    @Select("""
        SELECT id, level, service_name AS serviceName, message, logged_at AS loggedAt
        FROM system_log
        ORDER BY logged_at DESC, id DESC
        LIMIT 100
        """)
    List<Map<String, Object>> selectSystemLogs();

    @Select("""
        SELECT id, host_name AS nodeName, host_name AS nodeNo, ip, role,
               CASE status WHEN 'normal' THEN 'UP' WHEN 'warning' THEN 'DEGRADED'
                   WHEN 'offline' THEN 'DOWN' ELSE status END AS serviceStatus,
               last_check_at AS lastCheckAt
        FROM server_node
        WHERE deleted = 0
        ORDER BY id
        """)
    List<Map<String, Object>> selectServerNodes();

    @Select("""
        SELECT id, CONCAT('BK-', DATE_FORMAT(created_at, '%Y%m%d'), '-', LPAD(id, 4, '0')) AS backupNo,
               backup_type AS backupType, file_path AS target,
               CASE status WHEN 'recorded' THEN '已登记' WHEN 'success' THEN '成功' WHEN 'failed' THEN '失败' ELSE status END AS backupStatus,
               created_at AS createdAt
        FROM backup_record
        ORDER BY created_at DESC, id DESC
        LIMIT 100
        """)
    List<Map<String, Object>> selectBackupRecords();

    @Insert("""
        INSERT INTO backup_record (backup_type, file_path, status, created_by)
        VALUES (#{backupType}, #{filePath}, 'recorded', #{operatorId})
        """)
    int insertBackupRecord(@Param("backupType") String backupType, @Param("filePath") String filePath,
                           @Param("operatorId") Long operatorId);

    @Select("SELECT LAST_INSERT_ID()")
    Long lastInsertId();

    @Select("SELECT 1")
    Integer pingDatabase();
}
