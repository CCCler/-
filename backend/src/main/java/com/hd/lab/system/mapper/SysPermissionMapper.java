package com.hd.lab.system.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface SysPermissionMapper {

    @Select("""
        SELECT DISTINCT p.permission_code
        FROM sys_permission p
        JOIN sys_role_permission rp ON rp.permission_id = p.id
        JOIN sys_user_role ur ON ur.role_id = rp.role_id
        JOIN sys_role r ON r.id = ur.role_id
        WHERE ur.user_id = #{userId}
          AND p.status = 'enabled'
          AND p.deleted = 0
          AND r.status = 'enabled'
          AND r.deleted = 0
        ORDER BY p.permission_code
        """)
    List<String> selectPermissionCodesByUserId(Long userId);
}
