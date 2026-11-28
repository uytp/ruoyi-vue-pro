package cn.iocoder.yudao.module.fms.controller.admin.salary.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Schema(description = "管理后台 - FMS 月度工资表 Response VO")
@Data
public class FmsSalarySheetRespVO {

    @Schema(description = "编号", example = "1")
    private Long id;

    @Schema(description = "所属月份 yyyy-MM", example = "2027-01")
    private String period;

    @Schema(description = "状态：0 草稿 1 已核算 2 已生成凭证", example = "1")
    private Integer status;

    @Schema(description = "计提工资的凭证编号")
    private Long voucherId;

    @Schema(description = "计提工资的凭证号，如记-5")
    private String voucherNo;

    @Schema(description = "发放工资的凭证编号")
    private Long payVoucherId;

    @Schema(description = "发放工资的凭证号")
    private String payVoucherNo;

    @Schema(description = "应发合计", example = "80000.00")
    private BigDecimal totalGross;

    @Schema(description = "扣款合计", example = "15000.00")
    private BigDecimal totalDeduction;

    @Schema(description = "实发合计", example = "65000.00")
    private BigDecimal totalNet;

    @Schema(description = "工资项目列（表头用，固定顺序）")
    private List<FmsSalaryItemRespVO> items;

    @Schema(description = "每个员工的明细")
    private List<FmsSalarySheetItemRespVO> employeeItems;

}
