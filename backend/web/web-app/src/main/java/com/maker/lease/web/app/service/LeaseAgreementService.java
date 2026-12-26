package com.maker.lease.web.app.service;

import com.maker.lease.common.login.LoginUser;
import com.maker.lease.model.entity.LeaseAgreement;
import com.baomidou.mybatisplus.extension.service.IService;
import com.maker.lease.web.app.vo.agreement.AgreementDetailVo;
import com.maker.lease.web.app.vo.agreement.AgreementItemVo;

import java.util.List;

/**
* @author liubo
* @description 针对表【lease_agreement(租约信息表)】的数据库操作Service
* @createDate 2023-07-26 11:12:39
*/
public interface LeaseAgreementService extends IService<LeaseAgreement> {
    /**
    *获取个人租约
     */
    List<AgreementItemVo> getAgreementItemList(Long userId);

    /**
     *判断租约归属
     */
    boolean belongsTo(Long id, Long userId);

    void saveRenewal(LeaseAgreement request, LoginUser tenant);

    AgreementDetailVo getDetailById(Long id);
}
