package com.hd.lab.system.service;

import com.hd.lab.audit.context.AuditChangeContext;
import com.hd.lab.common.BusinessException;
import com.hd.lab.common.ErrorCode;
import com.hd.lab.system.dto.role.RolePermissionAssignRequest;
import com.hd.lab.system.mapper.SystemPermissionManagementMapper;
import com.hd.lab.system.vo.PermissionTreeNodeVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
public class SystemPermissionService {
    private static final Set<String> ADMIN_CORE=Set.of("system:view","system:user:view","system:role:view","system:permission:tree");
    private final SystemPermissionManagementMapper mapper;
    public SystemPermissionService(SystemPermissionManagementMapper mapper){this.mapper=mapper;}
    public List<PermissionTreeNodeVO> tree(Long roleId){Set<Long> checked=roleId==null?Set.of():new HashSet<>(mapper.selectRolePermissionIds(roleId));Map<Long,PermissionTreeNodeVO> nodes=new LinkedHashMap<>();Map<Long,Long> parents=new HashMap<>();for(Map<String,Object> row:mapper.selectEnabledPermissions()){PermissionTreeNodeVO n=new PermissionTreeNodeVO();Long id=((Number)row.get("id")).longValue();n.setId(id);n.setPermissionCode((String)row.get("permissionCode"));n.setPermissionName((String)row.get("permissionName"));n.setPermissionType((String)row.get("permissionType"));n.setResource((String)row.get("resource"));n.setAction((String)row.get("action"));n.setChecked(checked.contains(id));nodes.put(id,n);Object parent=row.get("parentId");if(parent instanceof Number number)parents.put(id,number.longValue());}List<PermissionTreeNodeVO> roots=new ArrayList<>();for(var e:nodes.entrySet()){Long parent=parents.get(e.getKey());if(parent!=null&&nodes.containsKey(parent))nodes.get(parent).getChildren().add(e.getValue());else roots.add(e.getValue());}roots.forEach(this::calculateState);return roots;}
    private void calculateState(PermissionTreeNodeVO node){node.getChildren().forEach(this::calculateState);if(!node.getChildren().isEmpty()){boolean all=node.getChildren().stream().allMatch(PermissionTreeNodeVO::isChecked);boolean any=node.getChildren().stream().anyMatch(n->n.isChecked()||n.isHalfChecked());node.setHalfChecked(any&&!all);}}
    public List<Long> rolePermissionIds(Long roleId){if(mapper.selectRoleCode(roleId)==null)throw bad("角色不存在");return mapper.selectRolePermissionIds(roleId);}
    @Transactional public void assignRolePermissions(Long roleId,RolePermissionAssignRequest request,Long operatorId){String code=mapper.selectRoleCode(roleId);if(code==null)throw bad("角色不存在");List<Long> beforeIds=mapper.selectRolePermissionIds(roleId);List<String> before=beforeIds.isEmpty()?List.of():mapper.selectEnabledPermissionCodes(beforeIds);List<Long> ids=request.permissionIds().stream().distinct().toList();List<String> codes=ids.isEmpty()?List.of():mapper.selectEnabledPermissionCodes(ids);if(codes.size()!=ids.size())throw bad("权限不存在或已停用");if("ROLE_ADMIN".equals(code)&&!codes.containsAll(ADMIN_CORE))throw bad("管理员角色必须保留核心系统权限");mapper.deleteRolePermissions(roleId);for(Long id:ids)mapper.insertRolePermission(roleId,id,operatorId);AuditChangeContext.set(before,codes);}
    private BusinessException bad(String m){return new BusinessException(ErrorCode.BAD_REQUEST,m);}
}
