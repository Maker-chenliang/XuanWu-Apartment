package com.maker.lease.web.app.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.maker.lease.common.constant.RedisConstant;
import com.maker.lease.common.exception.LeaseException;
import com.maker.lease.common.login.LoginIdentity;
import com.maker.lease.common.result.ResultCodeEnum;
import com.maker.lease.common.utils.JwtUtil;
import com.maker.lease.model.entity.UserInfo;
import com.maker.lease.model.enums.BaseStatus;
import com.maker.lease.web.app.service.LoginService;
import com.maker.lease.web.app.service.SmsService;
import com.maker.lease.web.app.service.UserInfoService;
import com.maker.lease.web.app.vo.user.LoginVo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
public class LoginServiceImpl implements LoginService {
    private static final int MAX_CODE_ATTEMPTS = 5;
    // Redis 中的新码和已有验证码都是原始值，输错后在同一个键上追加次数。
    private static final DefaultRedisScript<Long> VERIFY_CODE = new DefaultRedisScript<>("""
            local stored = redis.call('GET', KEYS[1])
            if not stored or stored == '' then return -1 end
            local code, failures = string.match(stored, '^([^:]+):(%d+)$')
            code = code or stored
            if code == ARGV[1] then
                redis.call('DEL', KEYS[1])
                return 0
            end
            local attempts = (tonumber(failures) or 0) + 1
            local remaining = tonumber(ARGV[2]) - attempts
            if remaining <= 0 then
                redis.call('DEL', KEYS[1])
                return -2
            end
            local ttl = redis.call('PTTL', KEYS[1])
            if ttl <= 0 then return -1 end
            redis.call('PSETEX', KEYS[1], ttl, code .. ':' .. attempts)
            return remaining
            """, Long.class);

    @Autowired
    private SmsService smsService;// 阿里云验证码服务
    @Autowired
    private StringRedisTemplate redisTemplate;
    @Autowired
    private UserInfoService userInfoService;
    @Override
    public void sendCode(String phone) {
        String limitKey = "app:login:sms:limit:" + phone;
        // 同一手机号 60 秒内只能申请发送一次。
        Boolean success = redisTemplate.opsForValue().setIfAbsent(limitKey, "1", RedisConstant.APP_LOGIN_CODE_RESEND_TIME_SEC, TimeUnit.SECONDS);
        if (!Boolean.TRUE.equals(success)) {
            throw new LeaseException(ResultCodeEnum.APP_SEND_SMS_TOO_OFTEN);// 验证码发送频繁
        }
        String code;
        try {
             code = smsService.sendCode(phone);
        } catch (RuntimeException e) {
            redisTemplate.delete(limitKey);   // 发送失败放行，允许重试
            throw e;
        }
        redisTemplate.opsForValue().set(RedisConstant.APP_LOGIN_PREFIX+phone,code,RedisConstant.APP_LOGIN_CODE_TTL_SEC, TimeUnit.SECONDS);// 存验证码
    }

    @Override
    public String login(LoginVo loginVo) {
        if(!StringUtils.hasText(loginVo.getPhone()))
        {
            throw new LeaseException(ResultCodeEnum.APP_LOGIN_PHONE_EMPTY);
        }
        if(!StringUtils.hasText(loginVo.getCode())){
            throw new LeaseException(ResultCodeEnum.APP_LOGIN_CODE_EMPTY);
        }
        String key = RedisConstant.APP_LOGIN_PREFIX + loginVo.getPhone();
        Long remaining = redisTemplate.execute(VERIFY_CODE, List.of(key),
                loginVo.getCode(), String.valueOf(MAX_CODE_ATTEMPTS));
        if (remaining == null) {
            throw new LeaseException(ResultCodeEnum.SERVICE_ERROR);
        }
        if (remaining != 0) {
            throw switch (remaining.intValue()) {
                case -1 -> new LeaseException(ResultCodeEnum.APP_LOGIN_CODE_EXPIRED);
                case -2 -> new LeaseException(ResultCodeEnum.APP_LOGIN_CODE_EXPIRED.getCode(),
                        "验证码输错次数过多，请重新获取");
                default -> new LeaseException(ResultCodeEnum.APP_LOGIN_CODE_ERROR.getCode(),
                        "验证码错误，还可尝试 " + remaining + " 次");
            };
        }
        LambdaQueryWrapper<UserInfo> userWrapper=new LambdaQueryWrapper<>();
        userWrapper.eq(UserInfo::getPhone,loginVo.getPhone());
        UserInfo userInfo = userInfoService.getOne(userWrapper);
        if(userInfo==null){
            userInfo = new UserInfo();
            userInfo.setPhone(loginVo.getPhone());
            userInfo.setStatus(BaseStatus.ENABLE);
            userInfo.setNickname("用户-"+loginVo.getPhone().substring(6));
            userInfoService.save(userInfo);
        }
        if (userInfo.getStatus().equals(BaseStatus.DISABLE)) {
            throw new LeaseException(ResultCodeEnum.APP_ACCOUNT_DISABLED_ERROR);
        }
        // 统一标定app端用户
        return JwtUtil.generateJwt(userInfo.getId(), userInfo.getPhone(), LoginIdentity.APP_USER);
    }

    @Override
    public UserInfo getUserInfoById(Long userId) {
        UserInfo userInfo = userInfoService.getById(userId);
        return userInfo;
    }
}
