package cn.iocoder.yudao.module.fms.controller.admin.salary.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.math.BigDecimal;

@Schema(description = "管理后台 - FMS 个税专项附加扣除保存 Request VO")
@Data
public class FmsSalaryTaxDeductionSaveReqVO {

    @Schema(description = "编号，修改时必填", example = "1")
    private Long id;

    @Schema(description = "账套编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "账套编号不能为空")
    private Long accountSetId;

    @Schema(description = "关联员工薪酬档案编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "员工不能为空")
    private Long employeeId;

    @Schema(description = "生效起始月 yyyy-MM", requiredMode = Schema.RequiredMode.REQUIRED, example = "2027-01")
    @NotBlank(message = "生效起始月不能为空")
    @Pattern(regexp = "\\d{4}-\\d{2}", message = "生效起始月格式应为 yyyy-MM")
    private String startPeriod;

    @Schema(description = "生效结束月 yyyy-MM，不填表示一直有效", example = "2027-12")
    @Pattern(regexp = "\\d{4}-\\d{2}", message = "生效结束月格式应为 yyyy-MM")
    private String endPeriod;

    @Schema(description = "子女教育（每月定额）", example = "1000")
    @DecimalMin(value = "0", message = "子女教育扣除不能小于 0")
    private BigDecimal childEducation;

    @Schema(description = "继续教育（每月定额）", example = "0")
    @DecimalMin(value = "0", message = "继续教育扣除不能小于 0")
    private BigDecimal continueEducation;

    @Schema(description = "住房贷款利息（每月定额）", example = "1000")
    @DecimalMin(value = "0", message = "住房贷款利息扣除不能小于 0")
    private BigDecimal housingLoan;

    @Schema(description = "住房租金（每月定额）", example = "0")
    @DecimalMin(value = "0", message = "住房租金扣除不能小于 0")
    private BigDecimal housingRent;

    @Schema(description = "赡养老人（每月定额）", example = "2000")
    @DecimalMin(value = "0", message = "赡养老人扣除不能小于 0")
    private BigDecimal elderCare;

    @Schema(description = "3岁以下婴幼儿照护（每月定额）", example = "0")
    @DecimalMin(value = "0", message = "婴幼儿照护扣除不能小于 0")
    private BigDecimal infantCare;

    @Schema(description = "其他扣除", example = "0")
    @DecimalMin(value = "0", message = "其他扣除不能小于 0")
    private BigDecimal otherDeduction;

}
