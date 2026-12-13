package com.maker.lease.web.admin.vo.agreement;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

@Data
@Schema(description = "租约查询实体")
public class AgreementQueryVo {

    @Schema(description = "公寓所处省份id")
    private Long provinceId;

    @Schema(description = "公寓所处城市id")
    private Long cityId;

    @Schema(description = "公寓所处区域id")
    private Long districtId;

    @Schema(description = "公寓id")
    private Long apartmentId;

    @Schema(description = "房间号")
    private String roomNumber;

    @Schema(description = "用户姓名")
    private String name;

    @Schema(description = "用户手机号码")
    private String phone;

    @Schema(description = "租约状态")
    private Integer status;

    @Schema(description = "到期筛选起始日，租约须在该日已开始")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate expiringFrom;

    @Schema(description = "到期筛选截止日")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate expiringThrough;

}
