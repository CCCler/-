package com.hd.lab.system.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface SysRoleMapper {

    @Select("""
        SELECT r.role_code
        FROM sys_role r
        JOIN sys_user_role ur ON ur.role_id = r.id
        WHERE ur.user_id = #{userId}
          AND r.status = 'enabled'
          AND r.deleted = 0
        ORDER BY r.id
        """)
    List<String> selectRoleCodesByUserId(Long userId);
}
