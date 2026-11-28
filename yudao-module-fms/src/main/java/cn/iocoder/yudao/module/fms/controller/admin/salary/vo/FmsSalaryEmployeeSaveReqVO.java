package cn.iocoder.yudao.module.fms.controller.admin.salary.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Schema(description = "管理后台 - FMS 员工薪酬档案保存 Request VO")
@Data
public class FmsSalaryEmployeeSaveReqVO {

    @Schema(description = "编号，修改时必填", example = "1")
    private Long id;

    @Schema(description = "账套编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "账套编号不能为空")
    private Long accountSetId;

    @Schema(description = "关联辅助核算-职员类的辅助项编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "员工（职员辅助项）不能为空")
    private Long auxiliaryItemId;

    @Schema(description = "基本工资标准", example = "8000.00")
    @DecimalMin(value = "0", message = "基本工资标准不能小于 0")
    private BigDecimal baseSalary;

    @Schema(description = "社保缴费基数，不填取基本工资", example = "8000.00")
    @DecimalMin(value = "0", message = "社保缴费基数不能小于 0")
    private BigDecimal socialBase;

    @Schema(description = "公积金缴费基数，不填取基本工资", example = "8000.00")
    @DecimalMin(value = "0", message = "公积金缴费基数不能小于 0")
    private BigDecimal fundBase;

    @Schema(description = "社保个人缴费比例（百分数）", example = "10.5")
    @DecimalMin(value = "0", message = "社保个人缴费比例不能小于 0")
    @DecimalMax(value = "100", message = "社保个人缴费比例不能大于 100")
    private BigDecimal socialPersonalRate;

    @Schema(description = "社保单位缴费比例（百分数）", example = "25")
    @DecimalMin(value = "0", message = "社保单位缴费比例不能小于 0")
    @DecimalMax(value = "100", message = "社保单位缴费比例不能大于 100")
    private BigDecimal socialCompanyRate;

    @Schema(description = "公积金个人缴费比例（百分数）", example = "12")
    @DecimalMin(value = "0", message = "公积金个人缴费比例不能小于 0")
    @DecimalMax(value = "100", message = "公积金个人缴费比例不能大于 100")
    private BigDecimal fundPersonalRate;

    @Schema(description = "公积金单位缴费比例（百分数）", example = "12")
    @DecimalMin(value = "0", message = "公积金单位缴费比例不能小于 0")
    @DecimalMax(value = "100", message = "公积金单位缴费比例不能大于 100")
    private BigDecimal fundCompanyRate;

    @Schema(description = "入职日期", example = "2026-01-01")
    private LocalDate entryDate;

    @Schema(description = "离职日期，填了表示离职", example = "2026-12-31")
    private LocalDate leaveDate;

    @Schema(description = "备注")
    private String remark;

}
