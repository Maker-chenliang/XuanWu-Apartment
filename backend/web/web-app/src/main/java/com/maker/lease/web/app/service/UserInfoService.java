package com.maker.lease.web.app.service;

import com.maker.lease.model.entity.UserInfo;
import com.baomidou.mybatisplus.extension.service.IService;
import com.maker.lease.web.app.vo.user.UserInfoVo;
import com.maker.lease.web.app.vo.user.UserSubmitVo;

/**
* @author liubo
* @description 针对表【user_info(用户信息表)】的数据库操作Service
* @createDate 2023-07-26 11:12:39
*/
public interface UserInfoService extends IService<UserInfo> {
    UserInfoVo saveProfile(Long userId, UserSubmitVo profile);
}
