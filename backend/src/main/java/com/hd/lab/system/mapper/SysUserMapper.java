package com.hd.lab.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hd.lab.system.entity.SysUser;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {

    @Select("SELECT COUNT(*) FROM sys_user WHERE username = #{username} AND deleted = 0")
    int countByUsername(@Param("username") String username);

    @Select("SELECT COUNT(*) FROM sys_user WHERE phone = #{phone} AND deleted = 0")
    int countByPhone(@Param("phone") String phone);

    @Select("SELECT COUNT(*) FROM sys_user WHERE email = #{email} AND deleted = 0")
    int countByEmail(@Param("email") String email);

    @Select("""
        SELECT id
        FROM sys_role
        WHERE deleted = 0
          AND status = 'enabled'
          AND role_code IN ('student', 'STUDENT', 'ROLE_STUDENT')
        ORDER BY FIELD(role_code, 'student', 'STUDENT', 'ROLE_STUDENT')
        LIMIT 1
        """)
    Long selectStudentRoleId();

    @Insert("INSERT IGNORE INTO sys_user_role (user_id, role_id) VALUES (#{userId}, #{roleId})")
    int insertUserRole(@Param("userId") Long userId, @Param("roleId") Long roleId);
}
