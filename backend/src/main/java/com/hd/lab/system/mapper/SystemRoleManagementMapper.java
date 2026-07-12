package com.hd.lab.system.mapper;

import org.apache.ibatis.annotations.*;
import java.util.List;
import java.util.Map;

@Mapper
public interface SystemRoleManagementMapper {
    @Select("""
      <script>SELECT r.id,r.role_code roleCode,r.role_name roleName,r.description,r.status,r.sort_order sortOrder,r.is_system isSystem,
      (SELECT COUNT(*) FROM sys_user_role ur WHERE ur.role_id=r.id) userCount,
      (SELECT COUNT(*) FROM sys_role_permission rp WHERE rp.role_id=r.id) permissionCount
      FROM sys_role r WHERE r.deleted=0 <if test='keyword != null and keyword != &quot;&quot;'>AND (r.role_code LIKE CONCAT('%',#{keyword},'%') OR r.role_name LIKE CONCAT('%',#{keyword},'%'))</if>
      <if test='status != null and status != &quot;&quot;'>AND r.status=#{status}</if> ORDER BY r.sort_order,r.id LIMIT #{offset},#{size}</script>""") List<Map<String,Object>> selectPage(@Param("keyword")String keyword,@Param("status")String status,@Param("offset")long offset,@Param("size")long size);
    @Select("""
      <script>SELECT COUNT(*) FROM sys_role WHERE deleted=0 <if test='keyword != null and keyword != &quot;&quot;'>AND (role_code LIKE CONCAT('%',#{keyword},'%') OR role_name LIKE CONCAT('%',#{keyword},'%'))</if><if test='status != null and status != &quot;&quot;'>AND status=#{status}</if></script>""") long countPage(@Param("keyword")String keyword,@Param("status")String status);
    @Select("SELECT id,role_code roleCode,role_name roleName,description,status,sort_order sortOrder,is_system isSystem FROM sys_role WHERE id=#{id} AND deleted=0") Map<String,Object> selectRole(Long id);
    @Select("SELECT COUNT(*) FROM sys_role WHERE role_code=#{code} AND deleted=0") int countCode(String code);
    @Insert("INSERT INTO sys_role(role_code,role_name,description,status,sort_order,is_system,created_by,updated_by,deleted) VALUES(#{roleCode},#{roleName},#{description},#{status},#{sortOrder},0,#{operatorId},#{operatorId},0)") @Options(useGeneratedKeys=true,keyProperty="id") int insertRole(Map<String,Object> role);
    @Update("UPDATE sys_role SET role_name=#{roleName},description=#{description},sort_order=#{sortOrder},updated_by=#{operatorId} WHERE id=#{id} AND deleted=0") int updateRole(Map<String,Object> role);
    @Update("UPDATE sys_role SET status=#{status},updated_by=#{operatorId} WHERE id=#{id} AND deleted=0") int updateStatus(@Param("id")Long id,@Param("status")String status,@Param("operatorId")Long operatorId);
    @Update("UPDATE sys_role SET deleted=1,updated_by=#{operatorId} WHERE id=#{id} AND deleted=0") int deleteRole(@Param("id")Long id,@Param("operatorId")Long operatorId);
    @Select("SELECT COUNT(*) FROM sys_user_role WHERE role_id=#{roleId}") int countUsers(Long roleId);
    @Delete("DELETE FROM sys_role_permission WHERE role_id=#{roleId}") int deleteRolePermissions(Long roleId);
}
