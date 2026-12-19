package com.maker.lease.web.app.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.maker.lease.common.exception.LeaseException;
import com.maker.lease.model.entity.UserInfo;
import com.maker.lease.model.enums.BaseStatus;
import com.maker.lease.web.app.mapper.LeaseAgreementMapper;
import com.maker.lease.web.app.service.SmsService;
import com.maker.lease.web.app.service.UserInfoService;
import com.maker.lease.web.app.vo.user.LoginVo;
import com.maker.lease.web.app.vo.user.PasswordChange;
import com.maker.lease.web.app.vo.user.PhoneChange;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.script.RedisScript;

import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LoginServiceImplTest {
    private static final String PHONE = "13800000000";
    private static final String FAILURES = "app:login:failures:" + PHONE;

    @Mock private StringRedisTemplate redis;
    @Mock private ValueOperations<String, String> values;
    @Mock private UserInfoService users;
    @Mock private SmsService sms;
    @Mock private LeaseAgreementMapper agreements;
    @InjectMocks private LoginServiceImpl service;
    private final LoginVo request = new LoginVo();

    @BeforeAll
    static void initializeUserMapping() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), UserInfo.class);
    }

    @BeforeEach
    void setUp() {
        request.setPhone(PHONE);
        request.setPassword("sample password");
        request.setCode("123456");
    }

    @Test
    void lockedAccountRejectsBothMethodsBeforeReadingCredentials() {
        when(redis.opsForValue()).thenReturn(values);
        when(values.get(FAILURES)).thenReturn("5");
        request.setCode(null);
        assertEquals(512, assertThrows(LeaseException.class, () -> service.login(request)).getCode());
        request.setPassword(null);
        request.setCode("123456");
        assertEquals(512, assertThrows(LeaseException.class, () -> service.login(request)).getCode());
        verifyNoInteractions(users);
    }

    @Test
    void registrationHashSupportsLoginAndFifthFailureLocksAccount() {
        when(redis.execute(any(RedisScript.class), eq(List.of("app:login:register:" + PHONE)),
                eq("123456"), eq("5"))).thenReturn(0L);
        when(users.save(any())).thenReturn(true);
        service.register(request);
        ArgumentCaptor<UserInfo> saved = ArgumentCaptor.forClass(UserInfo.class);
        verify(users).save(saved.capture());
        UserInfo user = saved.getValue();
        assertNotEquals(request.getPassword(), user.getPassword());
        user.setId(1L);
        when(users.getOne(any())).thenReturn(user);
        when(redis.opsForValue()).thenReturn(values);
        when(redis.execute(any(RedisScript.class), eq(List.of(FAILURES)), eq("5"), eq("success"), eq("900")))
                .thenReturn(0L);
        when(redis.execute(any(RedisScript.class), eq(List.of(FAILURES)), eq("5"), eq("failure"), eq("900")))
                .thenReturn(5L);
        request.setCode(null);
        assertFalse(service.login(request).isBlank());
        request.setPassword("wrong password");
        assertEquals(512, assertThrows(LeaseException.class, () -> service.login(request)).getCode());
    }

    @Test
    void resetRequiresDedicatedCodeAndClearsLockOnlyAfterSaving() {
        when(redis.execute(any(RedisScript.class), eq(List.of("app:login:reset:" + PHONE)),
                eq("123456"), eq("5"))).thenReturn(-1L, 0L);
        assertThrows(LeaseException.class, () -> service.resetPassword(request));
        verifyNoInteractions(users);
        verify(redis, never()).delete(FAILURES);
        when(users.getOne(any())).thenReturn(existingAccount());
        when(users.update(any())).thenReturn(true);
        service.resetPassword(request);
        var order = inOrder(users, redis);
        order.verify(users).update(argThat(wrapper -> wrapper instanceof LambdaUpdateWrapper<?> update
                && update.getSqlSet().contains("password") && update.getSqlSet().contains("auth_version + 1")
                && !update.getParamNameValuePairs().containsValue(request.getPassword())));
        order.verify(redis).delete(FAILURES);
    }

    @Test
    void originalPhoneMustMatchBeforeSendingCodeOrChangingBinding() {
        when(users.getOne(any())).thenReturn(existingAccount());
        assertThrows(LeaseException.class, () -> service.sendProfileCode(1L, "oldPhone", null, null));
        assertThrows(LeaseException.class, () -> service.sendProfileCode(1L, "oldPhone", "13900000000", null));
        PhoneChange change = new PhoneChange();
        change.setOldPhone("13900000000");
        change.setNewPhone("13700000000");
        change.setOldCode("123456");
        change.setNewCode("654321");
        assertEquals(202, assertThrows(LeaseException.class, () -> service.changePhone(1L, change)).getCode());
        verifyNoInteractions(redis, sms, agreements);
        verify(users, never()).update(any());
    }

    @Test
    void samePhoneIsRejectedBeforeSendingOrConsumingCodes() {
        when(users.getOne(any())).thenReturn(existingAccount());
        PhoneChange change = new PhoneChange();
        change.setOldPhone(PHONE);
        change.setNewPhone(PHONE);
        String message = "原手机号跟更改手机号一致，请更换";
        assertEquals(message, assertThrows(LeaseException.class,
                () -> service.sendProfileCode(1L, "newPhone", null, PHONE)).getMessage());
        assertEquals(message, assertThrows(LeaseException.class,
                () -> service.changePhone(1L, change)).getMessage());
        verifyNoInteractions(redis, sms, agreements);
        verify(users, never()).update(any());
    }

    @Test
    void matchingOriginalPhoneReceivesItsOwnCode() {
        when(users.getOne(any())).thenReturn(existingAccount());
        when(redis.opsForValue()).thenReturn(values);
        when(values.setIfAbsent(anyString(), eq("1"), anyLong(), eq(TimeUnit.SECONDS))).thenReturn(true);
        when(sms.sendCode(PHONE)).thenReturn("123456");
        service.sendProfileCode(1L, "oldPhone", PHONE, null);
        verify(sms).sendCode(PHONE);
        verify(values).set(eq("app:login:profile:1:2:oldPhone:" + PHONE), eq("123456"),
                anyLong(), eq(TimeUnit.SECONDS));
    }

    @Test
    void phoneChangeUsesBothCodesAndBindsExistingLeasesOnlyAfterUpdate() {
        PhoneChange change = new PhoneChange();
        change.setOldPhone(PHONE);
        change.setOldCode("123456");
        change.setNewCode("654321");
        change.setNewPhone("13900000000");
        when(users.getOne(any())).thenReturn(existingAccount(), existingAccount(), null);
        when(redis.execute(any(RedisScript.class), eq(List.of(
                "app:login:profile:1:2:oldPhone:" + PHONE, "app:login:profile:1:2:newPhone:13900000000")),
                eq("123456"), eq("654321"), eq("5"))).thenReturn(4L, 0L);
        assertEquals(506, assertThrows(LeaseException.class, () -> service.changePhone(1L, change)).getCode());
        verify(users, never()).update(any());
        verifyNoInteractions(agreements);
        when(users.update(any())).thenReturn(true);
        service.changePhone(1L, change);
        var order = inOrder(users, agreements);
        order.verify(users).update(any());
        order.verify(agreements).bindAgreements(PHONE, 1L);
    }

    @Test
    void registeredPhoneCannotReplaceBinding() {
        PhoneChange change = new PhoneChange();
        change.setOldPhone(PHONE);
        change.setOldCode("123456");
        change.setNewCode("654321");
        change.setNewPhone("13900000000");
        when(users.getOne(any())).thenReturn(existingAccount());
        when(redis.execute(any(RedisScript.class), anyList(), anyString(), anyString(), anyString())).thenReturn(0L);
        assertEquals(513, assertThrows(LeaseException.class, () -> service.changePhone(1L, change)).getCode());
        verify(users, never()).update(any());
        verifyNoInteractions(agreements);
    }

    @Test
    void smsOnlyUserCanSetPasswordWithDedicatedCode() {
        PasswordChange change = new PasswordChange();
        change.setCode("123456");
        change.setNewPassword("1234567");
        assertEquals(202, assertThrows(LeaseException.class, () -> service.changePassword(1L, change)).getCode());
        verifyNoInteractions(redis);
        change.setNewPassword("example-pass");
        when(users.getOne(any())).thenReturn(existingAccount());
        when(redis.execute(any(RedisScript.class), eq(List.of("app:login:profile:1:2:password:" + PHONE)),
                eq("123456"), eq("5"))).thenReturn(0L);
        when(users.update(any())).thenReturn(true);
        service.changePassword(1L, change);
        verify(users).update(any());
        verify(redis).delete(FAILURES);
    }

    private UserInfo existingAccount() {
        UserInfo user = new UserInfo();
        user.setId(1L);
        user.setPhone(PHONE);
        user.setAuthVersion(2);
        user.setStatus(BaseStatus.ENABLE);
        return user;
    }
}
