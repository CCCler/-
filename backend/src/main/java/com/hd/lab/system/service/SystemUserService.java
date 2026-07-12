package com.hd.lab.system.service;

import com.hd.lab.audit.context.AuditChangeContext;
import com.hd.lab.business.dto.PageResult;
import com.hd.lab.common.BusinessException;
import com.hd.lab.common.ErrorCode;
import com.hd.lab.system.dto.user.UserSaveRequest;
import com.hd.lab.system.dto.user.UserUpdateRequest;
import com.hd.lab.system.mapper.SystemUserManagementMapper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class SystemUserService {
    private final SystemUserManagementMapper mapper;
    private final PasswordEncoder passwordEncoder;
    public SystemUserService(SystemUserManagementMapper mapper, PasswordEncoder passwordEncoder) { this.mapper=mapper; this.passwordEncoder=passwordEncoder; }

    public PageResult<Map<String,Object>> page(int page,int size,String keyword,String status,Long roleId) {
        int safePage=Math.max(page,1), safeSize=Math.min(Math.max(size,1),100);
        return new PageResult<>(mapper.selectPage(keyword,status,roleId,(long)(safePage-1)*safeSize,safeSize),mapper.countPage(keyword,status,roleId),safePage,safeSize);
    }
    public Map<String,Object> detail(Long id) {
        Map<String,Object> user=mapper.selectUser(id); if(user==null) throw bad("用户不存在");
        Map<String,Object> result=new LinkedHashMap<>(user); result.put("roles",mapper.selectRoles(id)); return result;
    }
    @Transactional public Map<String,Object> create(UserSaveRequest request,Long operatorId) {
        if(mapper.countUsername(request.username())>0) throw bad("用户名已存在");
        Map<String,Object> user=new HashMap<>(); user.put("username",request.username()); user.put("password",passwordEncoder.encode(request.password()==null||request.password().isBlank()?"123456":request.password())); user.put("realName",request.realName()); user.put("phone",request.phone()); user.put("email",request.email()); user.put("dept",request.dept()); user.put("userType",request.userType()); user.put("operatorId",operatorId);
        mapper.insertUser(user); Long id=((Number)user.get("id")).longValue(); assignRolesInternal(id,request.roleIds(),operatorId); return detail(id);
    }
    @Transactional public Map<String,Object> update(Long id,UserUpdateRequest request,Long operatorId) {
        requireUser(id); Map<String,Object> user=new HashMap<>(); user.put("id",id); user.put("realName",request.realName()); user.put("phone",request.phone()); user.put("email",request.email()); user.put("dept",request.dept()); user.put("userType",request.userType()); user.put("operatorId",operatorId); mapper.updateUser(user); return detail(id);
    }
    @Transactional public void updateStatus(Long id,String status,Long operatorId) {
        if(!Set.of("enabled","disabled").contains(status)) throw bad("不支持的用户状态");
        requireUser(id); String before=String.valueOf(mapper.selectUser(id).get("status")); if("disabled".equals(status)&&Objects.equals(id,operatorId)) throw bad("管理员不能禁用自己");
        if("disabled".equals(status)&&mapper.hasRole(id,"ROLE_ADMIN")&&mapper.countEnabledUsersByRole("ROLE_ADMIN")<=1) throw bad("必须保留至少一个有效管理员");
        mapper.updateStatus(id,status,operatorId); AuditChangeContext.set(before,status);
    }
    @Transactional public void delete(Long id,Long operatorId) {
        requireUser(id); if(Objects.equals(id,operatorId)) throw bad("管理员不能删除自己");
        if(mapper.hasRole(id,"ROLE_ADMIN")&&mapper.countEnabledUsersByRole("ROLE_ADMIN")<=1) throw bad("必须保留至少一个有效管理员");
        mapper.deleteUserRoles(id); mapper.deleteUser(id,operatorId);
    }
    @Transactional public void resetPassword(Long id,String password,Long operatorId) { requireUser(id); if(password==null||password.length()<6) throw bad("密码长度不能少于6位"); mapper.resetPassword(id,passwordEncoder.encode(password),operatorId); }
    public List<Map<String,Object>> roles(Long id) { requireUser(id); return mapper.selectRoles(id); }
    @Transactional public void assignRoles(Long id,List<Long> roleIds,Long operatorId) { requireUser(id); List<String> before=mapper.selectRoles(id).stream().map(r->String.valueOf(r.get("roleCode"))).toList(); if(mapper.hasRole(id,"ROLE_ADMIN")&&!containsAdmin(roleIds)&&mapper.countEnabledUsersByRole("ROLE_ADMIN")<=1) throw bad("必须保留至少一个有效管理员"); assignRolesInternal(id,roleIds,operatorId); List<String> after=mapper.selectRoles(id).stream().map(r->String.valueOf(r.get("roleCode"))).toList(); AuditChangeContext.set(before,after); }
    private boolean containsAdmin(List<Long> ids) { return ids!=null&&!ids.isEmpty()&&mapper.countRoleCodeInIds(ids,"ROLE_ADMIN")>0; }
    private void assignRolesInternal(Long id,List<Long> roleIds,Long operatorId) { List<Long> ids=roleIds==null?List.of():roleIds.stream().distinct().toList(); mapper.deleteUserRoles(id); for(Long roleId:ids) mapper.insertUserRole(id,roleId,operatorId); }
    private void requireUser(Long id) { if(mapper.selectUser(id)==null) throw bad("用户不存在"); }
    private BusinessException bad(String message) { return new BusinessException(ErrorCode.BAD_REQUEST,message); }
}
