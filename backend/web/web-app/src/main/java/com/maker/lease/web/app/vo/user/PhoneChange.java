package com.maker.lease.web.app.vo.user;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PhoneChange {
    private String oldPhone;
    private String newPhone;
    private String oldCode;
    private String newCode;
}
