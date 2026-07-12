package com.hd.lab.system.mapper;

import org.apache.ibatis.annotations.*;
import java.util.List;
import java.util.Map;

@Mapper
public interface SystemPermissionManagementMapper {
    @Select("SELECT id,permission_code permissionCode,permission_name permissionName,resource,action,permission_type permissionType,parent_id parentId,sort_order sortOrder,is_system isSystem FROM sys_permission WHERE status='enabled' AND deleted=0 ORDER BY sort_order,id") List<Map<String,Object>> selectEnabledPermissions();
    @Select("SELECT permission_id FROM sys_role_permission WHERE role_id=#{roleId}") List<Long> selectRolePermissionIds(Long roleId);
    @Select("SELECT role_code FROM sys_role WHERE id=#{roleId} AND deleted=0") String selectRoleCode(Long roleId);
    @Select("<script>SELECT permission_code FROM sys_permission WHERE status='enabled' AND deleted=0 AND id IN <foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach></script>") List<String> selectEnabledPermissionCodes(@Param("ids")List<Long> ids);
    @Delete("DELETE FROM sys_role_permission WHERE role_id=#{roleId}") int deleteRolePermissions(Long roleId);
    @Insert("INSERT INTO sys_role_permission(role_id,permission_id,created_at,created_by,created_time) VALUES(#{roleId},#{permissionId},NOW(),#{operatorId},NOW())") int insertRolePermission(@Param("roleId")Long roleId,@Param("permissionId")Long permissionId,@Param("operatorId")Long operatorId);
}
