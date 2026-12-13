package com.maker.lease.web.admin.service;

import com.maker.lease.web.admin.mapper.DashboardMapper;
import com.maker.lease.web.admin.vo.dashboard.DashboardOverviewVo;
import com.maker.lease.web.admin.vo.dashboard.DashboardOverviewVo.AppointmentDay;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");

    private final DashboardMapper dashboardMapper;

    @Transactional(readOnly = true)
    public DashboardOverviewVo getOverview() {
        LocalDate today = LocalDate.now(BUSINESS_ZONE);
        LocalDate tomorrow = today.plusDays(1);
        LocalDate trendStart = tomorrow.minusDays(30);
        LocalDate dueThrough = today.plusDays(30);
        LocalDateTime todayStart = today.atStartOfDay();

        Map<LocalDate, Long> dailyCounts = dashboardMapper
                .selectAppointmentTrend(trendStart.atStartOfDay(), tomorrow.atStartOfDay())
                .stream() // 集合转换为流
                .collect(Collectors.toMap(AppointmentDay::date, AppointmentDay::count)); // 收集流中的数据,将流转换成 Map
        List<AppointmentDay> trend = trendStart.datesUntil(tomorrow)
                .map(date -> new AppointmentDay(date, dailyCounts.getOrDefault(date, 0L))) // 转换流中的每个元素
                .toList();

        return new DashboardOverviewVo(
                today,
                dueThrough,
                dashboardMapper.countWaitingAppointments(todayStart, tomorrow.atStartOfDay()),
                dashboardMapper.selectRoomAvailability(),
                dashboardMapper.selectAgreementSummary(today, dueThrough),
                trend,
                dashboardMapper.selectUpcomingAppointments(todayStart)
        );
    }
}
