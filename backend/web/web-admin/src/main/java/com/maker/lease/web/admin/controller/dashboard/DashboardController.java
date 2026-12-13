package com.maker.lease.web.admin.controller.dashboard;

import com.maker.lease.common.result.Result;
import com.maker.lease.web.admin.service.DashboardService;
import com.maker.lease.web.admin.vo.dashboard.DashboardOverviewVo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "运营工作台")
@RestController
@RequestMapping("/admin/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @Operation(summary = "获取运营工作台概览")
    @GetMapping("/overview")
    public Result<DashboardOverviewVo> overview() {
        return Result.ok(dashboardService.getOverview());
    }
}
