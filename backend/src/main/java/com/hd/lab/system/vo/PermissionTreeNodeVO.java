package com.hd.lab.system.vo;

import java.util.ArrayList;
import java.util.List;

public class PermissionTreeNodeVO {
    private Long id;
    private String permissionCode;
    private String permissionName;
    private String permissionType;
    private String resource;
    private String action;
    private boolean checked;
    private boolean halfChecked;
    private List<PermissionTreeNodeVO> children = new ArrayList<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getPermissionCode() { return permissionCode; }
    public void setPermissionCode(String permissionCode) { this.permissionCode = permissionCode; }
    public String getPermissionName() { return permissionName; }
    public void setPermissionName(String permissionName) { this.permissionName = permissionName; }
    public String getPermissionType() { return permissionType; }
    public void setPermissionType(String permissionType) { this.permissionType = permissionType; }
    public String getResource() { return resource; }
    public void setResource(String resource) { this.resource = resource; }
    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }
    public boolean isChecked() { return checked; }
    public void setChecked(boolean checked) { this.checked = checked; }
    public boolean isHalfChecked() { return halfChecked; }
    public void setHalfChecked(boolean halfChecked) { this.halfChecked = halfChecked; }
    public List<PermissionTreeNodeVO> getChildren() { return children; }
    public void setChildren(List<PermissionTreeNodeVO> children) { this.children = children; }
}
