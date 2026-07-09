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
        SELECT l.id, l.method, l.path, l.status_code AS status, l.cost_ms AS costMs, l.created_at AS createdAt,
               c.client_name AS operator
        FROM api_log l
        LEFT JOIN api_client c ON c.id = l.client_id
        ORDER BY l.created_at DESC, l.id DESC
        LIMIT 50
        """)
    List<Map<String, Object>> selectApiLogs();

    @Select("SELECT 1")
    Integer pingDatabase();
}
