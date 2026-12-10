package com.sto.module.auth.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.sto.common.api.ErrorCode;
import com.sto.common.exception.BusinessException;
import com.sto.module.auth.dto.LoginRequest;
import com.sto.module.auth.dto.LoginResponse;
import com.sto.module.auth.dto.RegisterRequest;
import com.sto.module.auth.dto.ResetPasswordRequest;
import com.sto.module.auth.dto.SmsCodeRequest;
import com.sto.module.auth.dto.SmsCodeResponse;
import com.sto.module.auth.dto.UpdateProfileRequest;
import com.sto.module.auth.dto.UserInfo;
import com.sto.module.user.entity.SysUser;
import com.sto.module.user.mapper.SysUserMapper;
import com.sto.security.JwtUtils;
import com.sto.security.LoginUser;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtUtils jwtUtils;
    private final SysUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final SmsCodeService smsCodeService;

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

    public SmsCodeResponse sendSmsCode(SmsCodeRequest request) {
        String phone = request.phone().trim();
        String scene = request.scene().trim().toUpperCase();
        if (!smsCodeService.isSupportedScene(scene)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "不支持的验证码场景");
        }
        if (SmsCodeService.SCENE_REGISTER.equals(scene) && findByPhoneOrUsername(phone) != null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "该手机号已注册，请直接登录");
        }
        if (SmsCodeService.SCENE_RESET.equals(scene) && findByPhoneOrUsername(phone) == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "该手机号未注册，请先注册账号");
        }
        String code = smsCodeService.send(scene, phone);
        return new SmsCodeResponse(code, 300, 60);
    }

    public LoginResponse register(RegisterRequest request) {
        String phone = request.phone().trim();
        if (findByPhoneOrUsername(phone) != null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "该手机号已注册，请直接登录");
        }
        smsCodeService.verify(SmsCodeService.SCENE_REGISTER, phone, request.code());

        SysUser user = new SysUser();
        user.setUsername(phone);
        user.setPhone(phone);
        user.setPassword(passwordEncoder.encode(request.password()));
        String name = request.name() == null ? "" : request.name().trim();
        user.setRealName(name.isEmpty() ? "同学" + phone.substring(phone.length() - 4) : name);
        user.setRole("STUDENT");
        user.setStatus(1);
        userMapper.insert(user);
        return buildLoginResponse(user);
    }

    public void resetPassword(ResetPasswordRequest request) {
        String phone = request.phone().trim();
        SysUser user = findByPhoneOrUsername(phone);
        if (user == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "该手机号未注册，请先注册账号");
        }
        smsCodeService.verify(SmsCodeService.SCENE_RESET, phone, request.code());
        user.setPassword(passwordEncoder.encode(request.password()));
        userMapper.updateById(user);
    }

    public UserInfo me(Long userId) {
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "用户不存在");
        }
        return toUserInfo(user);
    }

    public UserInfo updateProfile(Long userId, UpdateProfileRequest request) {
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "用户不存在");
        }
        user.setRealName(request.realName().trim());
        String email = request.email() == null ? "" : request.email().trim();
        user.setEmail(email.isEmpty() ? null : email);
        userMapper.updateById(user);
        return toUserInfo(user);
    }

    private UserInfo toUserInfo(SysUser user) {
        return new UserInfo(user.getId(), user.getUsername(), user.getRealName(),
                user.getRole(), user.getPhone(), user.getEmail());
    }

    private SysUser findByPhoneOrUsername(String account) {
        return userMapper.selectOne(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getPhone, account)
                .or()
                .eq(SysUser::getUsername, account)
                .last("LIMIT 1"));
    }

    private LoginResponse buildLoginResponse(SysUser user) {
        LoginUser loginUser = new LoginUser(
                user.getId(), user.getUsername(), user.getPassword(), user.getRole(), true);
        return new LoginResponse(
                jwtUtils.generate(loginUser),
                user.getId(),
                user.getUsername(),
                user.getRole(),
                user.getRealName());
    }
}
