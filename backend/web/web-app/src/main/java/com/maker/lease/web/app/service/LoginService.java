package com.maker.lease.web.app.service;

import com.maker.lease.model.entity.UserInfo;
import com.maker.lease.web.app.vo.user.LoginVo;
import com.maker.lease.web.app.vo.user.PasswordChange;
import com.maker.lease.web.app.vo.user.PhoneChange;

public interface LoginService {
    void sendCode(String phone, String purpose);

    String login(LoginVo loginVo);

    void register(LoginVo loginVo);

    void resetPassword(LoginVo loginVo);

    void sendProfileCode(Long userId, String purpose, String oldPhone, String newPhone);

    void changePhone(Long userId, PhoneChange request);

    void changePassword(Long userId, PasswordChange request);

    UserInfo getUserInfoById(Long userId);
}
