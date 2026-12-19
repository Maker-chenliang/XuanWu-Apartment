package com.maker.lease.web.app.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.maker.lease.common.constant.RedisConstant;
import com.maker.lease.common.exception.LeaseException;
import com.maker.lease.common.login.LoginIdentity;
import com.maker.lease.common.result.ResultCodeEnum;
import com.maker.lease.common.utils.JwtUtil;
import com.maker.lease.model.entity.UserInfo;
import com.maker.lease.model.enums.BaseStatus;
import com.maker.lease.web.app.mapper.LeaseAgreementMapper;
import com.maker.lease.web.app.service.LoginService;
import com.maker.lease.web.app.service.SmsService;
import com.maker.lease.web.app.service.UserInfoService;
import com.maker.lease.web.app.vo.user.LoginVo;
import com.maker.lease.web.app.vo.user.PasswordChange;
import com.maker.lease.web.app.vo.user.PhoneChange;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
public class LoginServiceImpl implements LoginService {
    private static final int MAX_CODE_ATTEMPTS = 5;
    private static final int MAX_PASSWORD_ATTEMPTS = 5;
    private static final int LOCK_MINUTES = 15;
    private static final Pbkdf2PasswordEncoder PASSWORDS = new Pbkdf2PasswordEncoder(
            "", 16, 600_000, Pbkdf2PasswordEncoder.SecretKeyFactoryAlgorithm.PBKDF2WithHmacSHA256);
    private static final String DUMMY_HASH = PASSWORDS.encode(java.util.UUID.randomUUID().toString());
    private static final DefaultRedisScript<Long> RECORD_LOGIN = new DefaultRedisScript<>("""
            local failures = tonumber(redis.call('GET', KEYS[1]) or '0')
            if failures >= tonumber(ARGV[1]) then return failures end
            if ARGV[2] == 'success' then
                redis.call('DEL', KEYS[1])
                return 0
            end
            redis.call('SET', KEYS[1], failures + 1, 'EX', ARGV[3])
            return failures + 1
            """, Long.class);
    // Redis 中的新码和已有验证码都是原始值，输错后在同一个键上追加次数。
    private static final DefaultRedisScript<Long> VERIFY_CODE = new DefaultRedisScript<>("""
            for index, key in ipairs(KEYS) do
                local stored = redis.call('GET', key)
                if not stored or stored == '' then return -1 end
                local code, failures = string.match(stored, '^([^:]+):(%d+)$')
                if (code or stored) ~= ARGV[index] then
                    local attempts = (tonumber(failures) or 0) + 1
                    local remaining = tonumber(ARGV[#ARGV]) - attempts
                    if remaining <= 0 then
                        redis.call('DEL', key)
                        return -2
                    end
                    local ttl = redis.call('PTTL', key)
                    if ttl <= 0 then return -1 end
                    redis.call('PSETEX', key, ttl, (code or stored) .. ':' .. attempts)
                    return remaining
                end
            end
            redis.call('DEL', unpack(KEYS))
            return 0
            """, Long.class);

    @Autowired
    private SmsService smsService;// 阿里云验证码服务
    @Autowired
    private StringRedisTemplate redisTemplate;
    @Autowired
    private UserInfoService userInfoService;
    @Autowired
    private LeaseAgreementMapper agreements;

    @Override
    public void sendCode(String phone, String purpose) {
        validatePhone(phone);
        if (!List.of("login", "register", "reset").contains(purpose)) {
            throw new LeaseException(ResultCodeEnum.PARAM_ERROR);
        }
        deliverCode(phone, codeKey(phone, purpose));
    }

    @Override
    public void sendProfileCode(Long userId, String purpose, String oldPhone, String newPhone) {
        UserInfo user = getAccount(userId);
        String phone = switch (purpose) {
            case "password" -> user.getPhone();
            case "oldPhone" -> {
                checkOldPhone(user, oldPhone);
                yield user.getPhone();
            }
            case "newPhone" -> {
                checkNewPhone(user, newPhone);
                yield newPhone;
            }
            default -> throw new LeaseException(ResultCodeEnum.PARAM_ERROR);
        };
        deliverCode(phone, profileCodeKey(user, purpose, phone));
    }

    private String profileCodeKey(UserInfo user, String purpose, String phone) {
        return codeKey(phone, "profile:" + user.getId() + ":" + user.getAuthVersion() + ":" + purpose);
    }

    private void deliverCode(String phone, String key) {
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
        redisTemplate.opsForValue().set(key, code,
                RedisConstant.APP_LOGIN_CODE_TTL_SEC, TimeUnit.SECONDS);
    }

    private String codeKey(String phone, String purpose) {
        return RedisConstant.APP_LOGIN_PREFIX + ("login".equals(purpose) ? "" : purpose + ":") + phone;
    }

    private void validatePhone(String phone) {
        if (phone == null || !phone.matches("1[3-9][0-9]{9}")) {
            throw new LeaseException(ResultCodeEnum.PARAM_ERROR.getCode(), "请输入正确的手机号");
        }
    }

    private void verifyCode(LoginVo loginVo, String purpose) {
        verifyCodes(List.of(codeKey(loginVo.getPhone(), purpose)), loginVo.getCode());
    }

    private void verifyCodes(List<String> keys, String... codes) {
        for (String code : codes) {
            if (code == null || !code.matches("[0-9]{6}")) {
                throw new LeaseException(ResultCodeEnum.PARAM_ERROR.getCode(), "请输入六位短信验证码");
            }
        }
        String[] args = java.util.Arrays.copyOf(codes, codes.length + 1);
        args[codes.length] = String.valueOf(MAX_CODE_ATTEMPTS);
        Long remaining = redisTemplate.execute(VERIFY_CODE, keys, (Object[]) args);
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
    }

    @Override
    public String login(LoginVo loginVo) {
        String phone = loginVo.getPhone();
        validatePhone(phone);
        String failureKey = failureKey(phone);
        checkLock(failureKey);
        UserInfo user;
        if (loginVo.getPassword() != null) {
            if (loginVo.getCode() != null) {
                throw new LeaseException(ResultCodeEnum.PARAM_ERROR);
            }
            validatePassword(loginVo.getPassword());
            user = findUser(phone);
            verifyPassword(user, loginVo.getPassword(), failureKey);
        } else {
            verifyCode(loginVo, "login");
            user = findUser(phone);
            if (user == null) {
                user = createUser(phone, null);
            }
        }
        requireEnabled(user);
        recordLogin(failureKey, true);
        return JwtUtil.generateJwt(user.getId(), phone, LoginIdentity.APP_USER, user.getAuthVersion());
    }

    private void checkLock(String failureKey) {
        String attempts = redisTemplate.opsForValue().get(failureKey);
        if (attempts != null && Integer.parseInt(attempts) >= MAX_PASSWORD_ATTEMPTS) {
            throw locked();
        }
    }

    private void verifyPassword(UserInfo user, String password, String failureKey) {
        boolean configured = user != null && user.getPassword() != null
                && user.getPassword().matches("[0-9a-f]{96}");
        boolean matches = PASSWORDS.matches(password, configured ? user.getPassword() : DUMMY_HASH);
        if (!configured || !matches) {
            if (configured) {
                recordLogin(failureKey, false);
            }
            throw new LeaseException(511, "手机号或密码错误，未设置密码可通过短信验证设置");
        }
    }

    private String failureKey(String phone) {
        return RedisConstant.APP_LOGIN_PREFIX + "failures:" + phone;
    }

    private LeaseException locked() {
        return new LeaseException(512, "密码连续错误 " + MAX_PASSWORD_ATTEMPTS + " 次，账号已锁定 "
                + LOCK_MINUTES + " 分钟，可通过找回密码解锁");
    }

    private void recordLogin(String key, boolean success) {
        Long failures = redisTemplate.execute(RECORD_LOGIN, List.of(key), String.valueOf(MAX_PASSWORD_ATTEMPTS),
                success ? "success" : "failure", String.valueOf(TimeUnit.MINUTES.toSeconds(LOCK_MINUTES)));
        if (failures == null) {
            throw new LeaseException(ResultCodeEnum.SERVICE_ERROR);
        }
        if (failures >= MAX_PASSWORD_ATTEMPTS) {
            throw locked();
        }
    }

    private void validatePassword(String password) {
        if (!StringUtils.hasText(password) || password.length() < 8 || password.length() > 16) {
            throw new LeaseException(ResultCodeEnum.PARAM_ERROR.getCode(), "密码长度应为 8 至 16 位");
        }
    }

    private void verifyPasswordSetup(LoginVo loginVo, String purpose) {
        validatePhone(loginVo.getPhone());
        validatePassword(loginVo.getPassword());
        verifyCode(loginVo, purpose);
    }

    @Override
    public void register(LoginVo loginVo) {
        verifyPasswordSetup(loginVo, "register");
        if (findUser(loginVo.getPhone()) != null) {
            throw alreadyRegistered();
        }
        createUser(loginVo.getPhone(), PASSWORDS.encode(loginVo.getPassword()));
    }

    @Override
    @Transactional
    public void resetPassword(LoginVo loginVo) {
        verifyPasswordSetup(loginVo, "reset");
        UserInfo user = findUser(loginVo.getPhone());
        if (user == null) {
            throw new LeaseException(514, "该手机号尚未注册");
        }
        requireEnabled(user);
        savePassword(user, loginVo.getPassword());
    }

    @Override
    @Transactional
    public void changePassword(Long userId, PasswordChange request) {
        validatePassword(request.getNewPassword());
        UserInfo user = getAccount(userId);
        String phone = user.getPhone();
        if (request.getCode() != null) {
            verifyCodes(List.of(profileCodeKey(user, "password", phone)), request.getCode());
        } else {
            String key = failureKey(phone);
            checkLock(key);
            validatePassword(request.getCurrentPassword());
            verifyPassword(user, request.getCurrentPassword(), key);
        }
        savePassword(user, request.getNewPassword());
    }

    private void savePassword(UserInfo user, String password) {
        updateCredentials(user, new LambdaUpdateWrapper<UserInfo>()
                .set(UserInfo::getPassword, PASSWORDS.encode(password)));
        redisTemplate.delete(failureKey(user.getPhone()));
    }

    private void checkOldPhone(UserInfo user, String oldPhone) {
        validatePhone(oldPhone);
        if (!oldPhone.equals(user.getPhone())) {
            throw new LeaseException(ResultCodeEnum.PARAM_ERROR.getCode(), "原手机号与当前绑定号码不一致");
        }
    }

    private void checkNewPhone(UserInfo user, String newPhone) {
        validatePhone(newPhone);
        if (newPhone.equals(user.getPhone())) {
            throw new LeaseException(ResultCodeEnum.PARAM_ERROR.getCode(), "原手机号跟更改手机号一致，请更换");
        }
    }

    @Override
    @Transactional
    public void changePhone(Long userId, PhoneChange request) {
        UserInfo user = getAccount(userId);
        checkOldPhone(user, request.getOldPhone());
        String newPhone = request.getNewPhone();
        checkNewPhone(user, newPhone);
        verifyCodes(List.of(profileCodeKey(user, "oldPhone", user.getPhone()),
                        profileCodeKey(user, "newPhone", newPhone)),
                request.getOldCode(), request.getNewCode());
        if (findUser(newPhone) != null) {
            throw alreadyRegistered();
        }
        try {
            updateCredentials(user, new LambdaUpdateWrapper<UserInfo>().set(UserInfo::getPhone, newPhone));
        } catch (DuplicateKeyException exception) {
            throw alreadyRegistered();
        }
        agreements.bindAgreements(user.getPhone(), userId);
        redisTemplate.delete(List.of(failureKey(user.getPhone()), codeKey(user.getPhone(), "login"),
                codeKey(user.getPhone(), "reset"), codeKey(newPhone, "login"), codeKey(newPhone, "reset")));
    }

    private void updateCredentials(UserInfo user, LambdaUpdateWrapper<UserInfo> update) {
        update.eq(UserInfo::getId, user.getId())
                .eq(UserInfo::getStatus, BaseStatus.ENABLE)
                .eq(UserInfo::getPhone, user.getPhone())
                .eq(UserInfo::getAuthVersion, user.getAuthVersion())
                .setSql("auth_version = auth_version + 1");
        if (!userInfoService.update(update)) {
            throw new LeaseException(ResultCodeEnum.TOKEN_INVALID);
        }
    }

    private void requireEnabled(UserInfo user) {
        if (user.getStatus() != BaseStatus.ENABLE) {
            throw new LeaseException(ResultCodeEnum.APP_ACCOUNT_DISABLED_ERROR);
        }
    }

    private UserInfo findUser(String phone) {
        return userInfoService.getOne(accountFields().eq(UserInfo::getPhone, phone));
    }

    private LambdaQueryWrapper<UserInfo> accountFields() {
        return new LambdaQueryWrapper<UserInfo>().select(UserInfo::getId, UserInfo::getPhone,
                UserInfo::getStatus, UserInfo::getPassword, UserInfo::getAuthVersion);
    }

    private UserInfo getAccount(Long userId) {
        UserInfo user = userInfoService.getOne(accountFields().eq(UserInfo::getId, userId));
        if (user == null) {
            throw new LeaseException(ResultCodeEnum.TOKEN_INVALID);
        }
        requireEnabled(user);
        return user;
    }

    private LeaseException alreadyRegistered() {
        return new LeaseException(513, "该手机号已注册，请登录或找回密码");
    }

    private UserInfo createUser(String phone, String hash) {
        UserInfo user = new UserInfo();
        user.setPhone(phone);
        user.setPassword(hash);
        user.setAuthVersion(0);
        user.setStatus(BaseStatus.ENABLE);
        user.setNickname("用户-" + phone.substring(6));
        try {
            if (!userInfoService.save(user)) {
                throw new LeaseException(ResultCodeEnum.SERVICE_ERROR);
            }
        } catch (DuplicateKeyException exception) {
            throw alreadyRegistered();
        }
        return user;
    }

    @Override
    public UserInfo getUserInfoById(Long userId) {
        return userInfoService.getById(userId);
    }
}
