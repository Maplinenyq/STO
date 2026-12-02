package com.sto.config;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.sto.module.user.entity.SysUser;
import com.sto.module.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class DataInitializer {

    private final SysUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    /**
     * 初始化演示账号，避免手写 BCrypt 密码；已存在则跳过。
     */
    @Bean
    public ApplicationRunner initDemoUsers() {
        return args -> {
            createIfAbsent("admin", "admin123", "系统管理员", "ADMIN");
            createIfAbsent("student", "123456", "演示学生", "STUDENT");
        };
    }

    private void createIfAbsent(String username, String password, String realName, String role) {
        Long count = userMapper.selectCount(
                Wrappers.<SysUser>lambdaQuery().eq(SysUser::getUsername, username));
        if (count != null && count > 0) {
            return;
        }
        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password));
        user.setRealName(realName);
        user.setRole(role);
        user.setStatus(1);
        userMapper.insert(user);
        log.info("已初始化演示账号 {} / {}", username, password);
    }
}
