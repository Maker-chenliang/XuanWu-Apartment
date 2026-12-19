package com.maker.lease.web.app.vo.user;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PasswordChange {
    private String currentPassword;
    private String newPassword;
    private String code;
}
