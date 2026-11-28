package cn.iocoder.yudao.module.fms.dal.dataobject.salary;

import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.math.BigDecimal;

/**
 * FMS 月度工资表明细（每人每项） DO
 *
 * @author 芋道源码
 */
@TableName("fms_salary_sheet_item")
@KeySequence("fms_salary_sheet_item_seq")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class FmsSalarySheetItemDO extends BaseDO {

    /**
     * 编号
     */
    @TableId
    private Long id;
    /**
     * 关联 FmsSalarySheetDO
     */
    private Long sheetId;
    /**
     * 关联 FmsSalaryEmployeeDO
     */
    private Long employeeId;
    /**
     * 应发合计（该员工本月应发项之和）
     */
    private BigDecimal grossSalary;
    /**
     * 社保个人缴费
     */
    private BigDecimal socialPersonal;
    /**
     * 社保单位缴费
     */
    private BigDecimal socialCompany;
    /**
     * 公积金个人缴费
     */
    private BigDecimal fundPersonal;
    /**
     * 公积金单位缴费
     */
    private BigDecimal fundCompany;
    /**
     * 本月计税收入额
     */
    private BigDecimal taxableIncome;
    /**
     * 累计收入额（年度，含本月）
     */
    private BigDecimal cumulativeIncome;
    /**
     * 累计减除费用（5000 × 自然月数）
     */
    private BigDecimal cumulativeDeduction;
    /**
     * 累计社保公积金个人部分（年度）
     */
    private BigDecimal cumulativeSpecialDeduction;
    /**
     * 累计专项附加扣除（年度）
     */
    private BigDecimal cumulativeAdditionalDeduction;
    /**
     * 累计应纳税所得额
     */
    private BigDecimal cumulativeTaxableIncome;
    /**
     * 累计应纳税额
     */
    private BigDecimal cumulativeTaxPayable;
    /**
     * 累计已预缴税额（上月为止）
     */
    private BigDecimal cumulativeTaxPaid;
    /**
     * 本月应预扣个税
     */
    private BigDecimal taxAmount;
    /**
     * 本月扣款合计
     */
    private BigDecimal deductionTotal;
    /**
     * 实发
     */
    private BigDecimal netSalary;
    /**
     * 各工资项目的取值快照，JSON 字符串
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    private String itemValues;

}
