package com.maker.lease.web.admin.mapper;

import com.maker.lease.web.admin.vo.dashboard.DashboardOverviewVo.AgreementSummary;
import com.maker.lease.web.admin.vo.dashboard.DashboardOverviewVo.AppointmentDay;
import com.maker.lease.web.admin.vo.dashboard.DashboardOverviewVo.RoomAvailability;
import com.maker.lease.web.admin.vo.dashboard.DashboardOverviewVo.UpcomingAppointment;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface DashboardMapper {

    RoomAvailability selectRoomAvailability();

    AgreementSummary selectAgreementSummary(@Param("today") LocalDate today,
                                            @Param("dueThrough") LocalDate dueThrough);

    long countWaitingAppointments(@Param("from") LocalDateTime from,
                                  @Param("until") LocalDateTime until);

    List<AppointmentDay> selectAppointmentTrend(@Param("from") LocalDateTime from,
                                                @Param("until") LocalDateTime until);

    List<UpcomingAppointment> selectUpcomingAppointments(@Param("from") LocalDateTime from);
}
