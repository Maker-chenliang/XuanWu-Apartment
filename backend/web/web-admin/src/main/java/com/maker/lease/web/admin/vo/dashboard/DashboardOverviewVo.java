package com.maker.lease.web.admin.vo.dashboard;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

// 首页运营数据总VO
public record DashboardOverviewVo(

        // 今天的日期
        LocalDate today,

        // 租约到期统计截止日期
        LocalDate dueThrough,

        // 今日待看房数量
        long todayWaitingCount,

        // 房间统计信息
        RoomAvailability rooms,

        // 租约统计信息
        AgreementSummary agreements,

        // 近30天预约趋势
        List<AppointmentDay> appointmentTrend,

        // 近期待看房预约列表
        List<UpcomingAppointment> upcomingAppointments

) {

    // 房间统计
    public record RoomAvailability(
            long total,      // 房间总数
            long published,  // 已发布数量
            long rentable    // 可出租数量
    ) {}

    // 租约统计
    public record AgreementSummary(
            long expiring,     // 即将到期
            long renewing,     // 待确认续约
            long withdrawing   // 待确认退租
    ) {}

    // 每日预约统计
    public record AppointmentDay(
            LocalDate date,  // 日期
            long count       // 预约数量
    ) {}

    // 近期预约信息
    public record UpcomingAppointment(
            String id,                     // 预约ID
            LocalDateTime appointmentTime, // 预约时间
            String apartmentName,          // 公寓名称
            String roomNumber,             // 房间号
            String name                    // 预约人姓名
    ) {}
}
