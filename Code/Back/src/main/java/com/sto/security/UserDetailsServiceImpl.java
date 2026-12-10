package com.sto.security;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.sto.module.user.entity.SysUser;
import com.sto.module.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserDetailsService {

    private final SysUserMapper userMapper;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        // 支持用户名登录，也支持手机号登录（演示账号已配置手机号）
        SysUser user = userMapper.selectOne(
                Wrappers.<SysUser>lambdaQuery().eq(SysUser::getUsername, username).last("LIMIT 1"));
        if (user == null) {
            user = userMapper.selectOne(
                    Wrappers.<SysUser>lambdaQuery().eq(SysUser::getPhone, username).last("LIMIT 1"));
        }
        if (user == null) {
            throw new UsernameNotFoundException("用户不存在: " + username);
        }
        return new LoginUser(
                user.getId(),
                user.getUsername(),
                user.getPassword(),
                user.getRole(),
                user.getStatus() != null && user.getStatus() == 1);
    }
}
