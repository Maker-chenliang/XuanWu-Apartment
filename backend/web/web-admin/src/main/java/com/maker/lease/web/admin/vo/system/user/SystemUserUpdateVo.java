package com.maker.lease.web.admin.vo.system.user;

import com.maker.lease.model.entity.SystemUser;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;

@Data
@Schema(description = "客户信息+旧密码实体")
public class SystemUserUpdateVo extends SystemUser {
    private String oldPassword;
}
