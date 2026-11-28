package cn.iocoder.yudao.module.fms.dal.dataobject.salary;

import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.math.BigDecimal;

/**
 * FMS 个税专项附加扣除设置 DO
 *
 * @author 芋道源码
 */
@TableName("fms_salary_tax_deduction")
@KeySequence("fms_salary_tax_deduction_seq")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class FmsSalaryTaxDeductionDO extends BaseDO {

    /**
     * 编号
     */
    @TableId
    private Long id;
    /**
     * 账套编号
     */
    private Long accountSetId;
    /**
     * 关联 FmsSalaryEmployeeDO
     */
    private Long employeeId;
    /**
     * 生效起始月 yyyy-MM
     */
    private String startPeriod;
    /**
     * 生效结束月 yyyy-MM，为空表示一直有效
     */
    private String endPeriod;
    /**
     * 子女教育（每月定额）
     */
    private BigDecimal childEducation;
    /**
     * 继续教育（每月定额）
     */
    private BigDecimal continueEducation;
    /**
     * 住房贷款利息（每月定额）
     */
    private BigDecimal housingLoan;
    /**
     * 住房租金（每月定额）
     */
    private BigDecimal housingRent;
    /**
     * 赡养老人（每月定额）
     */
    private BigDecimal elderCare;
    /**
     * 3岁以下婴幼儿照护（每月定额）
     */
    private BigDecimal infantCare;
    /**
     * 其他扣除
     */
    private BigDecimal otherDeduction;

}
