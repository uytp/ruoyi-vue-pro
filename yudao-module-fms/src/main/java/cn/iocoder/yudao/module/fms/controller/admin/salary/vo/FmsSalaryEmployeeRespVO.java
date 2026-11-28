package cn.iocoder.yudao.module.fms.controller.admin.salary.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Schema(description = "管理后台 - FMS 员工薪酬档案 Response VO")
@Data
public class FmsSalaryEmployeeRespVO {

    @Schema(description = "编号", example = "1")
    private Long id;

    @Schema(description = "关联辅助核算-职员类的辅助项编号", example = "1")
    private Long auxiliaryItemId;

    @Schema(description = "员工编码（辅助项编码）", example = "ZG001")
    private String employeeCode;

    @Schema(description = "员工姓名（辅助项名称）", example = "张三")
    private String employeeName;

    @Schema(description = "基本工资标准", example = "8000.00")
    private BigDecimal baseSalary;

    @Schema(description = "社保缴费基数", example = "8000.00")
    private BigDecimal socialBase;

    @Schema(description = "公积金缴费基数", example = "8000.00")
    private BigDecimal fundBase;

    @Schema(description = "社保个人缴费比例（百分数）", example = "10.5")
    private BigDecimal socialPersonalRate;

    @Schema(description = "社保单位缴费比例（百分数）", example = "25")
    private BigDecimal socialCompanyRate;

    @Schema(description = "公积金个人缴费比例（百分数）", example = "12")
    private BigDecimal fundPersonalRate;

    @Schema(description = "公积金单位缴费比例（百分数）", example = "12")
    private BigDecimal fundCompanyRate;

    @Schema(description = "入职日期")
    private LocalDate entryDate;

    @Schema(description = "离职日期")
    private LocalDate leaveDate;

    @Schema(description = "状态：0 在职 1 离职", example = "0")
    private Integer status;

    @Schema(description = "备注")
    private String remark;

}
