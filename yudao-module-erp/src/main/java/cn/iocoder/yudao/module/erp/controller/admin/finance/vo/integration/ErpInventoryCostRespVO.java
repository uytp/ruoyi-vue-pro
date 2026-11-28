package cn.iocoder.yudao.module.erp.controller.admin.finance.vo.integration;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

@Schema(description = "管理后台 - ERP 存货成本结转明细 Response VO")
@Data
public class ErpInventoryCostRespVO {

    @Schema(description = "产品编号", example = "1")
    private Long productId;

    @Schema(description = "产品名称", example = "测试笔记本电脑")
    private String productName;

    @Schema(description = "会计期间", example = "2026-11")
    private String period;

    @Schema(description = "月初结存数量")
    private BigDecimal beginCount;

    @Schema(description = "月初结存金额")
    private BigDecimal beginAmount;

    @Schema(description = "本月入库数量")
    private BigDecimal inCount;

    @Schema(description = "本月入库金额")
    private BigDecimal inAmount;

    @Schema(description = "本月出库数量")
    private BigDecimal outCount;

    @Schema(description = "月末加权平均单价")
    private BigDecimal avgPrice;

    @Schema(description = "本月成本结转金额")
    private BigDecimal costAmount;

    @Schema(description = "月末结存数量")
    private BigDecimal endCount;

    @Schema(description = "月末结存金额")
    private BigDecimal endAmount;

    @Schema(description = "关联的FMS凭证编号")
    private Long fmsVoucherId;

}
