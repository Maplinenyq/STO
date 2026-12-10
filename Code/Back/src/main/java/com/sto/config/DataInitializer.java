package com.sto.config;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.sto.module.user.entity.SysUser;
import com.sto.module.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class DataInitializer {

    private static final String ADMIN_PHONE = "13159283281";

    private final SysUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JdbcTemplate jdbcTemplate;

    /**
     * 初始化演示账号，避免手写 BCrypt 密码；已存在则跳过。
     */
    @Bean
    public ApplicationRunner initDemoUsers() {
        return args -> {
            ensurePhoneColumn();
            createIfAbsent("admin", "admin123", "系统管理员", "ADMIN", ADMIN_PHONE);
            createIfAbsent("student", "123456", "演示学生", "STUDENT", null);
        };
    }

    /**
     * 兼容已存在的数据库：为 sys_user 补充手机号字段与唯一索引。
     */
    private void ensurePhoneColumn() {
        Integer columnCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.COLUMNS "
                        + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_user' AND COLUMN_NAME = 'phone'",
                Integer.class);
        if (columnCount == null || columnCount == 0) {
            jdbcTemplate.execute(
                    "ALTER TABLE sys_user ADD COLUMN phone VARCHAR(20) DEFAULT NULL COMMENT '手机号' AFTER email");
            log.info("已为 sys_user 补充 phone 字段");
        }
        Integer indexCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.STATISTICS "
                        + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_user' AND INDEX_NAME = 'uk_phone'",
                Integer.class);
        if (indexCount == null || indexCount == 0) {
            jdbcTemplate.execute("ALTER TABLE sys_user ADD UNIQUE KEY uk_phone (phone)");
            log.info("已为 sys_user 补充 uk_phone 唯一索引");
        }
    }

    private void createIfAbsent(String username, String password, String realName, String role, String phone) {
        SysUser user = userMapper.selectOne(
                Wrappers.<SysUser>lambdaQuery().eq(SysUser::getUsername, username).last("LIMIT 1"));
        if (user == null) {
            SysUser created = new SysUser();
            created.setUsername(username);
            created.setPassword(passwordEncoder.encode(password));
            created.setRealName(realName);
            created.setRole(role);
            created.setPhone(phone);
            created.setStatus(1);
            userMapper.insert(created);
            log.info("已初始化演示账号 {} / {}", username, password);
            return;
        }
        // 演示账号已存在时补齐手机号
        if (phone != null && !phone.equals(user.getPhone())) {
            Long taken = userMapper.selectCount(Wrappers.<SysUser>lambdaQuery()
                    .eq(SysUser::getPhone, phone)
                    .ne(SysUser::getId, user.getId()));
            if (taken != null && taken > 0) {
                log.warn("手机号 {} 已被其他账号占用，跳过为 {} 设置手机号", phone, username);
                return;
            }
            user.setPhone(phone);
            userMapper.updateById(user);
            log.info("已将演示账号 {} 的手机号设为 {}", username, phone);
        }
    }
}
