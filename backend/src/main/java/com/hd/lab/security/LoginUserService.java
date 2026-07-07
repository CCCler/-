package com.hd.lab.security;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.hd.lab.system.entity.SysUser;
import com.hd.lab.system.mapper.SysPermissionMapper;
import com.hd.lab.system.mapper.SysRoleMapper;
import com.hd.lab.system.mapper.SysUserMapper;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class LoginUserService implements UserDetailsService {

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysPermissionMapper permissionMapper;

    public LoginUserService(SysUserMapper userMapper, SysRoleMapper roleMapper, SysPermissionMapper permissionMapper) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.permissionMapper = permissionMapper;
    }

    @Override
    public UserDetails loadUserByUsername(String username) {
        SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
            .eq(SysUser::getUsername, username)
            .eq(SysUser::getDeleted, 0)
            .last("LIMIT 1"));
        if (user == null) {
            throw new UsernameNotFoundException("账号或密码错误");
        }
        List<String> roles = roleMapper.selectRoleCodesByUserId(user.getId());
        List<String> permissions = permissionMapper.selectPermissionCodesByUserId(user.getId());
        return new LoginUser(user, roles, permissions);
    }
}
