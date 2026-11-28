package cn.iocoder.yudao.module.fms.controller.admin.salary.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

@Schema(description = "管理后台 - FMS 个税专项附加扣除 Response VO")
@Data
public class FmsSalaryTaxDeductionRespVO {

    @Schema(description = "编号", example = "1")
    private Long id;

    @Schema(description = "关联员工薪酬档案编号", example = "1")
    private Long employeeId;

    @Schema(description = "员工姓名", example = "张三")
    private String employeeName;

    @Schema(description = "生效起始月 yyyy-MM", example = "2027-01")
    private String startPeriod;

    @Schema(description = "生效结束月 yyyy-MM，为空表示一直有效", example = "2027-12")
    private String endPeriod;

    @Schema(description = "子女教育（每月定额）", example = "1000")
    private BigDecimal childEducation;

    @Schema(description = "继续教育（每月定额）", example = "0")
    private BigDecimal continueEducation;

    @Schema(description = "住房贷款利息（每月定额）", example = "1000")
    private BigDecimal housingLoan;

    @Schema(description = "住房租金（每月定额）", example = "0")
    private BigDecimal housingRent;

    @Schema(description = "赡养老人（每月定额）", example = "2000")
    private BigDecimal elderCare;

    @Schema(description = "3岁以下婴幼儿照护（每月定额）", example = "0")
    private BigDecimal infantCare;

    @Schema(description = "其他扣除", example = "0")
    private BigDecimal otherDeduction;

    @Schema(description = "每月合计", example = "4000")
    private BigDecimal monthlyTotal;

}
