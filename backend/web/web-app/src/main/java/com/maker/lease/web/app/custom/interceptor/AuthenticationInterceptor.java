package com.maker.lease.web.app.custom.interceptor;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.maker.lease.common.exception.LeaseException;
import com.maker.lease.common.login.LoginIdentity;
import com.maker.lease.common.login.LoginUser;
import com.maker.lease.common.login.LoginUserHolder;
import com.maker.lease.common.result.ResultCodeEnum;
import com.maker.lease.common.utils.JwtUtil;
import com.maker.lease.model.entity.UserInfo;
import com.maker.lease.model.enums.BaseStatus;
import com.maker.lease.web.app.mapper.UserInfoMapper;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
@RequiredArgsConstructor
public class AuthenticationInterceptor implements HandlerInterceptor {
    private final UserInfoMapper users;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String token = request.getHeader("access-token");
        if (!StringUtils.hasText(token)) {
            throw new LeaseException(ResultCodeEnum.APP_LOGIN_AUTH);   // 501
        }
        Claims claims = JwtUtil.parseJwt(token);
        Long userId = claims.get("userId", Long.class);
        String username = claims.get("userName", String.class);
        String userIdentity = claims.get("userIdentity", String.class);

        // 只允许app端用户访问，拒绝后台账号token
        if (!LoginIdentity.APP_USER.equals(userIdentity)) {
            throw new LeaseException(ResultCodeEnum.APP_ACCESS_FORBIDDEN); // 508
        }
        Integer version = claims.get("authVersion", Integer.class); // jwt版本号校验，防止旧jwt还能用
        if (userId == null || !StringUtils.hasText(username) || !users.exists(new LambdaQueryWrapper<UserInfo>()
                .eq(UserInfo::getId, userId)
                .eq(UserInfo::getPhone, username)
                .eq(UserInfo::getStatus, BaseStatus.ENABLE)
                .eq(UserInfo::getAuthVersion, version == null ? 0 : version))) {
            throw new LeaseException(ResultCodeEnum.TOKEN_INVALID);
        }
        LoginUserHolder.setLoginUser(new LoginUser(userId, username, userIdentity));

        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) throws Exception {
        LoginUserHolder.clear();
    }
}
