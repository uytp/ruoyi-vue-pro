package cn.iocoder.yudao.module.erp.controller.admin.finance.vo.integration;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Schema(description = "管理后台 - ERP 存货成本结转请求 VO")
@Data
public class ErpInventoryCostReqVO {

    @Schema(description = "会计期间，格式 yyyy-MM", requiredMode = Schema.RequiredMode.REQUIRED, example = "2026-11")
    @NotBlank(message = "会计期间不能为空")
    private String period;

}
