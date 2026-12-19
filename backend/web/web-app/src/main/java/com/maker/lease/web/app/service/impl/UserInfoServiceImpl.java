package com.maker.lease.web.app.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.maker.lease.common.exception.LeaseException;
import com.maker.lease.common.result.ResultCodeEnum;
import com.maker.lease.model.entity.UserInfo;
import com.maker.lease.model.enums.BaseStatus;
import com.maker.lease.web.app.service.AvatarStorage;
import com.maker.lease.web.app.vo.user.UserInfoVo;
import com.maker.lease.web.app.vo.user.UserSubmitVo;
import lombok.RequiredArgsConstructor;
import com.maker.lease.web.app.service.UserInfoService;
import com.maker.lease.web.app.mapper.UserInfoMapper;
import org.springframework.stereotype.Service;

/**
* @author liubo
* @description 针对表【user_info(用户信息表)】的数据库操作Service实现
* @createDate 2023-07-26 11:12:39
*/
@Service
@RequiredArgsConstructor
public class UserInfoServiceImpl extends ServiceImpl<UserInfoMapper, UserInfo>
    implements UserInfoService{
    private final AvatarStorage avatars;

    @Override
    public UserInfoVo saveProfile(Long userId, UserSubmitVo profile) {
        String nickname = profile.getNickname() == null ? null : profile.getNickname().strip();
        if (nickname != null && (nickname.isBlank() || nickname.codePointCount(0, nickname.length()) > 20
                || nickname.codePoints().anyMatch(Character::isISOControl))) {
            throw new LeaseException(ResultCodeEnum.PARAM_ERROR.getCode(), "昵称应为 1 至 20 个字符");
        }
        if (nickname == null && profile.getAvatar() == null) {
            throw new LeaseException(ResultCodeEnum.PARAM_ERROR);
        }
        UserInfo user = getById(userId);
        if (user == null || user.getStatus() != BaseStatus.ENABLE) {
            throw new LeaseException(ResultCodeEnum.TOKEN_INVALID);
        }
        String previous = user.getAvatarUrl();
        String avatar = profile.getAvatar() == null ? null : avatars.upload(userId, profile.getAvatar());
        try {
            var update = lambdaUpdate().eq(UserInfo::getId, userId)
                    .eq(UserInfo::getStatus, BaseStatus.ENABLE)
                    .set(nickname != null, UserInfo::getNickname, nickname);
            if (avatar != null) {
                update.isNull(previous == null, UserInfo::getAvatarUrl)
                        .eq(previous != null, UserInfo::getAvatarUrl, previous)
                        .set(UserInfo::getAvatarUrl, avatar);
            }
            if (!update.update()) {
                throw new LeaseException(ResultCodeEnum.DATA_ERROR.getCode(), "资料已变化，请刷新后重试");
            }
        } catch (RuntimeException exception) {
            avatars.discard(userId, avatar);
            throw exception;
        }
        if (avatar != null) {
            avatars.discard(userId, previous);
        }
        return UserInfoVo.from(getById(userId));
    }
}




