package cn.iocoder.yudao.module.fms.controller.admin.salary.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Schema(description = "管理后台 - FMS 月度工资表明细（单个员工） Response VO")
@Data
public class FmsSalarySheetItemRespVO {

    @Schema(description = "员工薪酬档案编号", example = "1")
    private Long employeeId;

    @Schema(description = "员工编码", example = "ZG001")
    private String employeeCode;

    @Schema(description = "员工姓名", example = "张三")
    private String employeeName;

    @Schema(description = "应发合计", example = "9000.00")
    private BigDecimal grossSalary;

    @Schema(description = "社保个人缴费", example = "840.00")
    private BigDecimal socialPersonal;

    @Schema(description = "社保单位缴费", example = "2000.00")
    private BigDecimal socialCompany;

    @Schema(description = "公积金个人缴费", example = "960.00")
    private BigDecimal fundPersonal;

    @Schema(description = "公积金单位缴费", example = "960.00")
    private BigDecimal fundCompany;

    @Schema(description = "本月计税收入额", example = "7200.00")
    private BigDecimal taxableIncome;

    @Schema(description = "累计收入额（年度，含本月）", example = "9000.00")
    private BigDecimal cumulativeIncome;

    @Schema(description = "累计减除费用", example = "5000.00")
    private BigDecimal cumulativeDeduction;

    @Schema(description = "累计社保公积金个人部分", example = "1800.00")
    private BigDecimal cumulativeSpecialDeduction;

    @Schema(description = "累计专项附加扣除", example = "1000.00")
    private BigDecimal cumulativeAdditionalDeduction;

    @Schema(description = "累计应纳税所得额", example = "1200.00")
    private BigDecimal cumulativeTaxableIncome;

    @Schema(description = "累计应纳税额", example = "36.00")
    private BigDecimal cumulativeTaxPayable;

    @Schema(description = "累计已预缴税额（不含本月）", example = "0.00")
    private BigDecimal cumulativeTaxPaid;

    @Schema(description = "本月应预扣个税", example = "36.00")
    private BigDecimal taxAmount;

    @Schema(description = "本月扣款合计", example = "1836.00")
    private BigDecimal deductionTotal;

    @Schema(description = "实发", example = "7164.00")
    private BigDecimal netSalary;

    @Schema(description = "各工资项目的取值，key 为工资项目编号")
    private List<ItemValue> itemValues;

    @Schema(description = "工资项目取值")
    @Data
    public static class ItemValue {

        @Schema(description = "工资项目编号", example = "1")
        private Long itemId;

        @Schema(description = "工资项目编码", example = "BASE_SALARY")
        private String itemCode;

        @Schema(description = "金额", example = "8000.00")
        private BigDecimal amount;

    }

}
