package com.sto.module.auth.service;

import com.sto.common.api.ErrorCode;
import com.sto.common.exception.BusinessException;
import com.sto.module.auth.dto.LoginRequest;
import com.sto.module.auth.dto.LoginResponse;
import com.sto.module.auth.dto.UserInfo;
import com.sto.module.user.entity.SysUser;
import com.sto.module.user.mapper.SysUserMapper;
import com.sto.security.JwtUtils;
import com.sto.security.LoginUser;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtUtils jwtUtils;
    private final SysUserMapper userMapper;

    public LoginResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.username(), request.password()));
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        SysUser user = userMapper.selectById(loginUser.getUserId());
        String realName = user == null ? loginUser.getUsername() : user.getRealName();
        return new LoginResponse(
                jwtUtils.generate(loginUser),
                loginUser.getUserId(),
                loginUser.getUsername(),
                loginUser.getRole(),
                realName);
    }

    public UserInfo me(Long userId) {
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "用户不存在");
        }
        return new UserInfo(user.getId(), user.getUsername(), user.getRealName(), user.getRole());
    }
}
