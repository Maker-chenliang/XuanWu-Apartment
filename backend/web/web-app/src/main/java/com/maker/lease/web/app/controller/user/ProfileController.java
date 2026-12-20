package com.maker.lease.web.app.controller.user;

import com.maker.lease.common.login.LoginUserHolder;
import com.maker.lease.common.result.Result;
import com.maker.lease.web.app.service.AvatarStorage;
import com.maker.lease.web.app.service.LoginService;
import com.maker.lease.web.app.service.UserInfoService;
import com.maker.lease.web.app.vo.user.PasswordChange;
import com.maker.lease.web.app.vo.user.PhoneChange;
import com.maker.lease.web.app.vo.user.UserInfoVo;
import com.maker.lease.web.app.vo.user.UserSubmitVo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Tag(name = "个人资料")
@RestController
@RequestMapping("/app/profile")
@RequiredArgsConstructor
public class ProfileController {
    private final UserInfoService users;
    private final LoginService login;
    private final AvatarStorage avatars;

    @GetMapping(value = "/avatar/{imageId}", produces = MediaType.IMAGE_JPEG_VALUE)
    @Operation(summary = "读取当前租客头像")
    public byte[] avatar(@PathVariable UUID imageId) {
        return avatars.read(LoginUserHolder.getLoginUser().getUserId(), imageId);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "保存头像和昵称")
    public Result<UserInfoVo> save(@ModelAttribute UserSubmitVo profile) {
        return Result.ok(users.saveProfile(LoginUserHolder.getLoginUser().getUserId(), profile));
    }

    @PostMapping("/code")
    @Operation(summary = "获取改密、验证原手机号或验证新手机号的短信验证码")
    public Result<Void> code(@RequestParam String purpose,
                             @RequestParam(required = false) String oldPhone,
                             @RequestParam(required = false) String newPhone) {
        login.sendProfileCode(LoginUserHolder.getLoginUser().getUserId(), purpose, oldPhone, newPhone);
        return Result.ok();
    }

    @PutMapping("/phone")
    @Operation(summary = "更换绑定手机号")
    public Result<Void> phone(@RequestBody PhoneChange request) {
        login.changePhone(LoginUserHolder.getLoginUser().getUserId(), request);
        return Result.ok();
    }

    @PutMapping("/password")
    @Operation(summary = "设置或修改登录密码")
    public Result<Void> password(@RequestBody PasswordChange request) {
        login.changePassword(LoginUserHolder.getLoginUser().getUserId(), request);
        return Result.ok();
    }
}
