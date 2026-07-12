package com.hd.lab.system.service;

import com.hd.lab.business.dto.PageResult;
import com.hd.lab.common.BusinessException;
import com.hd.lab.common.ErrorCode;
import com.hd.lab.system.dto.role.RoleSaveRequest;
import com.hd.lab.system.mapper.SystemRoleManagementMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
public class SystemRoleService {
    private final SystemRoleManagementMapper mapper;
    public SystemRoleService(SystemRoleManagementMapper mapper){this.mapper=mapper;}
    public PageResult<Map<String,Object>> page(int page,int size,String keyword,String status){int p=Math.max(1,page),s=Math.min(Math.max(1,size),100);return new PageResult<>(mapper.selectPage(keyword,status,(long)(p-1)*s,s),mapper.countPage(keyword,status),p,s);}
    public Map<String,Object> detail(Long id){Map<String,Object> role=mapper.selectRole(id);if(role==null)throw bad("角色不存在");return role;}
    @Transactional public Map<String,Object> create(RoleSaveRequest request,Long operatorId){if(mapper.countCode(request.roleCode())>0)throw bad("角色编码已存在");Map<String,Object> role=values(request,operatorId);mapper.insertRole(role);return detail(((Number)role.get("id")).longValue());}
    @Transactional public Map<String,Object> update(Long id,RoleSaveRequest request,Long operatorId){detail(id);Map<String,Object> role=values(request,operatorId);role.put("id",id);mapper.updateRole(role);return detail(id);}
    @Transactional public void status(Long id,String status,Long operatorId){Map<String,Object> role=detail(id);if("ROLE_ADMIN".equals(role.get("roleCode"))&&"disabled".equals(status))throw bad("管理员角色不可停用");mapper.updateStatus(id,status,operatorId);}
    @Transactional public void delete(Long id,Long operatorId){Map<String,Object> role=detail(id);if(Boolean.TRUE.equals(role.get("isSystem"))||asInt(role.get("isSystem"))==1)throw bad("系统内置角色不可删除");if(mapper.countUsers(id)>0)throw bad("角色已分配用户，不能删除");mapper.deleteRolePermissions(id);mapper.deleteRole(id,operatorId);}
    private Map<String,Object> values(RoleSaveRequest r,Long op){Map<String,Object> m=new HashMap<>();m.put("roleCode",r.roleCode());m.put("roleName",r.roleName());m.put("description",r.description());m.put("sortOrder",r.sortOrder());m.put("status",r.status());m.put("operatorId",op);return m;}
    private int asInt(Object value){return value instanceof Number n?n.intValue():0;}
    private BusinessException bad(String m){return new BusinessException(ErrorCode.BAD_REQUEST,m);}
}
