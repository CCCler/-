package com.hd.lab.system.mapper;

import org.apache.ibatis.annotations.*;
import java.util.List;
import java.util.Map;

@Mapper
public interface SystemUserManagementMapper {
    @Select("""
      <script>SELECT u.id,u.username,u.real_name realName,u.phone,u.email,u.dept,u.user_type userType,u.status,u.last_login_at lastLoginAt,
      GROUP_CONCAT(DISTINCT r.role_name ORDER BY r.sort_order SEPARATOR ',') roleNames
      FROM sys_user u LEFT JOIN sys_user_role ur ON ur.user_id=u.id LEFT JOIN sys_role r ON r.id=ur.role_id AND r.deleted=0
      WHERE u.deleted=0
      <if test='keyword != null and keyword != &quot;&quot;'>AND (u.username LIKE CONCAT('%',#{keyword},'%') OR u.real_name LIKE CONCAT('%',#{keyword},'%') OR u.dept LIKE CONCAT('%',#{keyword},'%'))</if>
      <if test='status != null and status != &quot;&quot;'>AND u.status=#{status}</if>
      <if test='roleId != null'>AND EXISTS(SELECT 1 FROM sys_user_role x WHERE x.user_id=u.id AND x.role_id=#{roleId})</if>
      GROUP BY u.id ORDER BY u.id DESC LIMIT #{offset},#{size}</script>""")
    List<Map<String,Object>> selectPage(@Param("keyword") String keyword,@Param("status") String status,@Param("roleId") Long roleId,@Param("offset") long offset,@Param("size") long size);
    @Select("""
      <script>SELECT COUNT(*) FROM sys_user u WHERE u.deleted=0
      <if test='keyword != null and keyword != &quot;&quot;'>AND (u.username LIKE CONCAT('%',#{keyword},'%') OR u.real_name LIKE CONCAT('%',#{keyword},'%') OR u.dept LIKE CONCAT('%',#{keyword},'%'))</if>
      <if test='status != null and status != &quot;&quot;'>AND u.status=#{status}</if>
      <if test='roleId != null'>AND EXISTS(SELECT 1 FROM sys_user_role x WHERE x.user_id=u.id AND x.role_id=#{roleId})</if></script>""")
    long countPage(@Param("keyword") String keyword,@Param("status") String status,@Param("roleId") Long roleId);
    @Select("SELECT id,username,real_name realName,phone,email,dept,user_type userType,status,last_login_at lastLoginAt FROM sys_user WHERE id=#{id} AND deleted=0") Map<String,Object> selectUser(Long id);
    @Select("SELECT COUNT(*) FROM sys_user WHERE username=#{username} AND deleted=0") int countUsername(String username);
    @Insert("INSERT INTO sys_user(username,password,real_name,phone,email,dept,user_type,status,created_by,updated_by,deleted) VALUES(#{username},#{password},#{realName},#{phone},#{email},#{dept},#{userType},'enabled',#{operatorId},#{operatorId},0)")
    @Options(useGeneratedKeys=true,keyProperty="id") int insertUser(Map<String,Object> user);
    @Update("UPDATE sys_user SET real_name=#{realName},phone=#{phone},email=#{email},dept=#{dept},user_type=#{userType},updated_by=#{operatorId} WHERE id=#{id} AND deleted=0") int updateUser(Map<String,Object> user);
    @Update("UPDATE sys_user SET status=#{status},updated_by=#{operatorId} WHERE id=#{id} AND deleted=0") int updateStatus(@Param("id")Long id,@Param("status")String status,@Param("operatorId")Long operatorId);
    @Update("UPDATE sys_user SET deleted=1,updated_by=#{operatorId} WHERE id=#{id} AND deleted=0") int deleteUser(@Param("id")Long id,@Param("operatorId")Long operatorId);
    @Update("UPDATE sys_user SET password=#{password},updated_by=#{operatorId} WHERE id=#{id} AND deleted=0") int resetPassword(@Param("id")Long id,@Param("password")String password,@Param("operatorId")Long operatorId);
    @Select("SELECT COUNT(*)>0 FROM sys_user_role ur JOIN sys_role r ON r.id=ur.role_id WHERE ur.user_id=#{userId} AND r.role_code=#{roleCode} AND r.deleted=0") boolean hasRole(@Param("userId")Long userId,@Param("roleCode")String roleCode);
    @Select("SELECT COUNT(DISTINCT u.id) FROM sys_user u JOIN sys_user_role ur ON ur.user_id=u.id JOIN sys_role r ON r.id=ur.role_id WHERE r.role_code=#{roleCode} AND u.status='enabled' AND u.deleted=0 AND r.status='enabled' AND r.deleted=0") int countEnabledUsersByRole(String roleCode);
    @Select("<script>SELECT COUNT(*) FROM sys_role WHERE role_code=#{roleCode} AND status='enabled' AND deleted=0 AND id IN <foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach></script>")
    int countRoleCodeInIds(@Param("ids")List<Long> ids,@Param("roleCode")String roleCode);
    @Delete("DELETE FROM sys_user_role WHERE user_id=#{userId}") int deleteUserRoles(Long userId);
    @Insert("INSERT INTO sys_user_role(user_id,role_id,created_at,created_by,created_time) VALUES(#{userId},#{roleId},NOW(),#{operatorId},NOW())") int insertUserRole(@Param("userId")Long userId,@Param("roleId")Long roleId,@Param("operatorId")Long operatorId);
    @Select("SELECT r.id,r.role_code roleCode,r.role_name roleName FROM sys_role r JOIN sys_user_role ur ON ur.role_id=r.id WHERE ur.user_id=#{userId} AND r.deleted=0 ORDER BY r.sort_order,r.id") List<Map<String,Object>> selectRoles(Long userId);
}
