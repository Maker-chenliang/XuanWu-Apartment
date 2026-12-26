package com.maker.lease.web.app.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.maker.lease.common.exception.LeaseException;
import com.maker.lease.common.login.LoginUser;
import com.maker.lease.common.result.ResultCodeEnum;
import com.maker.lease.model.entity.ApartmentInfo;
import com.maker.lease.model.entity.LeaseAgreement;
import com.maker.lease.model.entity.LeaseTerm;
import com.maker.lease.model.entity.PaymentType;
import com.maker.lease.model.entity.RoomInfo;
import com.maker.lease.model.enums.LeaseSourceType;
import com.maker.lease.model.enums.LeaseStatus;
import com.maker.lease.web.app.mapper.ApartmentInfoMapper;
import com.maker.lease.web.app.mapper.GraphInfoMapper;
import com.maker.lease.web.app.mapper.LeaseAgreementMapper;
import com.maker.lease.web.app.mapper.LeaseTermMapper;
import com.maker.lease.web.app.mapper.PaymentTypeMapper;
import com.maker.lease.web.app.mapper.RoomInfoMapper;
import com.maker.lease.web.app.service.LeaseAgreementService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.maker.lease.web.app.vo.agreement.AgreementDetailVo;
import com.maker.lease.web.app.vo.agreement.AgreementItemVo;
import com.maker.lease.web.app.vo.graph.GraphVo;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * @author liubo
 * @description 针对表【lease_agreement(租约信息表)】的数据库操作Service实现
 * @createDate 2023-07-26 11:12:39
 */
@Service
public class LeaseAgreementServiceImpl extends ServiceImpl<LeaseAgreementMapper, LeaseAgreement>
        implements LeaseAgreementService {
    @Autowired
    private LeaseAgreementMapper leaseAgreementMapper;
    @Autowired
    private ApartmentInfoMapper apartmentInfoMapper;
    @Autowired
    private RoomInfoMapper roomInfoMapper;
    @Autowired
    private GraphInfoMapper graphInfoMapper;
    @Autowired
    private PaymentTypeMapper paymentTypeMapper;
    @Autowired
    private LeaseTermMapper leaseTermMapper;

    @Override
    public List<AgreementItemVo> getAgreementItemList(Long userId) {
        return leaseAgreementMapper.getAgreementItemList(userId);
    }

    @Override
    public boolean belongsTo(Long id, Long userId) {
        return leaseAgreementMapper.belongsTo(id, userId);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void saveRenewal(LeaseAgreement request, LoginUser tenant) {
        Long roomId = request.getRoomId();
        if (roomId == null || request.getLeaseTermId() == null || request.getPaymentTypeId() == null) {
            throw new LeaseException(ResultCodeEnum.PARAM_ERROR);
        }
        RoomInfo room = roomInfoMapper.selectOne(new LambdaQueryWrapper<RoomInfo>()
                .eq(RoomInfo::getId, roomId).last("FOR UPDATE"));
        if (room == null) {
            throw new LeaseException(ResultCodeEnum.DATA_ERROR);
        }
        LeaseAgreement source = renewalSource(request, tenant.getUserId());
        LeaseTerm term = leaseTermMapper.getRoomLeaseTermList(roomId).stream()
                .filter(item -> request.getLeaseTermId().equals(item.getId()))
                .findFirst().orElseThrow(() -> new LeaseException(ResultCodeEnum.PARAM_ERROR));
        PaymentType payment = paymentTypeMapper.getRoomPaymentTypeList(roomId).stream()
                .filter(item -> request.getPaymentTypeId().equals(item.getId()))
                .findFirst().orElseThrow(() -> new LeaseException(ResultCodeEnum.PARAM_ERROR));
        if (term.getMonthCount() == null || term.getMonthCount() <= 0 || payment.getPayMonthCount() == null
                || !payment.getPayMonthCount().matches("[0-9]+")
                || term.getMonthCount() < Integer.parseInt(payment.getPayMonthCount())) {
            throw new LeaseException(ResultCodeEnum.PARAM_ERROR.getCode(), "租期或支付方式不匹配");
        }

        boolean creating = request.getId() == null;
        Date start = creating ? source.getLeaseEndDate() : source.getLeaseStartDate();
        if (start == null) {
            throw new LeaseException(ResultCodeEnum.DATA_ERROR);
        }
        Date end = Date.from(Instant.ofEpochMilli(start.getTime()).atZone(ZoneId.of("Asia/Shanghai"))
                .plusMonths(term.getMonthCount()).toInstant());
        if (creating) {
            LeaseAgreement renewal = new LeaseAgreement();
            BeanUtils.copyProperties(source, renewal, "id", "createTime", "updateTime", "isDeleted");
            renewal.setPhone(tenant.getUsername());
            renewal.setAppUserId(tenant.getUserId());
            renewal.setLeaseStartDate(start);
            renewal.setLeaseEndDate(end);
            renewal.setLeaseTermId(term.getId());
            renewal.setPaymentTypeId(payment.getId());
            renewal.setStatus(LeaseStatus.RENEWING);
            renewal.setSourceType(LeaseSourceType.RENEW);
            save(renewal);
        } else if (!lambdaUpdate().eq(LeaseAgreement::getId, source.getId())
                .eq(LeaseAgreement::getStatus, LeaseStatus.RENEWING)
                .set(LeaseAgreement::getLeaseTermId, term.getId())
                .set(LeaseAgreement::getPaymentTypeId, payment.getId())
                .set(!term.getId().equals(source.getLeaseTermId()), LeaseAgreement::getLeaseEndDate, end)
                .update()) {
            throw new LeaseException(ResultCodeEnum.LEASE_STATUS_CHANGED);
        }
    }

    private LeaseAgreement renewalSource(LeaseAgreement request, Long userId) {
        if (request.getId() != null) {
            if (!belongsTo(request.getId(), userId)) {
                throw new LeaseException(ResultCodeEnum.APP_ACCESS_FORBIDDEN);
            }
            LeaseAgreement pending = getById(request.getId());
            if (pending == null || pending.getStatus() != LeaseStatus.RENEWING
                    || !request.getRoomId().equals(pending.getRoomId())) {
                throw new LeaseException(ResultCodeEnum.LEASE_STATUS_CHANGED);
            }
            return pending;
        }
        List<LeaseAgreement> active = lambdaQuery().eq(LeaseAgreement::getRoomId, request.getRoomId())
                .in(LeaseAgreement::getStatus, LeaseStatus.SIGNING, LeaseStatus.SIGNED,
                        LeaseStatus.WITHDRAWING, LeaseStatus.RENEWING)
                .orderByDesc(LeaseAgreement::getLeaseEndDate).list();
        if (active.stream().anyMatch(item -> item.getStatus() == LeaseStatus.RENEWING)) {
            throw new LeaseException(ResultCodeEnum.REPEAT_SUBMIT.getCode(), "该房间已有待确认的续约申请");
        }
        if (active.isEmpty() || active.stream().anyMatch(item -> item.getStatus() != LeaseStatus.SIGNED)
                || !Objects.equals(active.getFirst().getLeaseEndDate(), request.getLeaseStartDate())) {
            throw new LeaseException(ResultCodeEnum.LEASE_STATUS_CHANGED);
        }
        LeaseAgreement original = active.getFirst();
        if (!belongsTo(original.getId(), userId)) {
            throw new LeaseException(ResultCodeEnum.APP_ACCESS_FORBIDDEN);
        }
        return original;
    }

    @Override
    public AgreementDetailVo getDetailById(Long id) {
        // 1.查询租约信息
        LeaseAgreement leaseAgreement = leaseAgreementMapper.selectById(id);
        if (leaseAgreement == null) {
            return null;
        }
        // 2.查询公寓信息
        ApartmentInfo apartmentInfo = apartmentInfoMapper.selectById(leaseAgreement.getApartmentId());

        // 3.查询房间信息
        RoomInfo roomInfo = roomInfoMapper.selectById(leaseAgreement.getRoomId());

        // 4.查询图片列表
        List<GraphVo> roomGraphVoList = graphInfoMapper.getRoomGraphList(leaseAgreement.getRoomId());
        List<GraphVo> apartmentGraphVoList = graphInfoMapper.getApartmentGraphList(leaseAgreement.getApartmentId());

        // 5.查询支付方式
        PaymentType paymentType = paymentTypeMapper.selectById(leaseAgreement.getPaymentTypeId());

        // 6.查询租期
        LeaseTerm leaseTerm = leaseTermMapper.selectById(leaseAgreement.getLeaseTermId());

        AgreementDetailVo agreementDetailVo = new AgreementDetailVo();
        BeanUtils.copyProperties(leaseAgreement, agreementDetailVo);
        agreementDetailVo.setApartmentName(apartmentInfo.getName());
        agreementDetailVo.setRoomNumber(roomInfo.getRoomNumber());
        agreementDetailVo.setApartmentGraphVoList(apartmentGraphVoList);
        agreementDetailVo.setRoomGraphVoList(roomGraphVoList);
        agreementDetailVo.setPaymentTypeName(paymentType.getName());
        agreementDetailVo.setLeaseTermMonthCount(leaseTerm.getMonthCount());
        agreementDetailVo.setLeaseTermUnit(leaseTerm.getUnit());

        return agreementDetailVo;
    }
}
