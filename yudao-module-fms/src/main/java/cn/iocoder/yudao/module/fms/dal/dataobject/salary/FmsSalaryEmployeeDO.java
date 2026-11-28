package cn.iocoder.yudao.module.fms.dal.dataobject.salary;

import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * FMS 员工薪酬档案 DO
 *
 * @author 芋道源码
 */
@TableName("fms_salary_employee")
@KeySequence("fms_salary_employee_seq")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class FmsSalaryEmployeeDO extends BaseDO {

    /** 状态：在职 */
    public static final int STATUS_ACTIVE = 0;
    /** 状态：离职 */
    public static final int STATUS_LEFT = 1;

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
     * 关联辅助核算-职员类的辅助项
     */
    private Long auxiliaryItemId;
    /**
     * 基本工资标准
     */
    private BigDecimal baseSalary;
    /**
     * 社保缴费基数
     */
    private BigDecimal socialBase;
    /**
     * 公积金缴费基数
     */
    private BigDecimal fundBase;
    /**
     * 社保个人缴费比例（百分数）
     */
    private BigDecimal socialPersonalRate;
    /**
     * 社保单位缴费比例（百分数）
     */
    private BigDecimal socialCompanyRate;
    /**
     * 公积金个人缴费比例（百分数）
     */
    private BigDecimal fundPersonalRate;
    /**
     * 公积金单位缴费比例（百分数）
     */
    private BigDecimal fundCompanyRate;
    /**
     * 入职日期
     */
    private LocalDate entryDate;
    /**
     * 离职日期
     */
    private LocalDate leaveDate;
    /**
     * 状态：0 在职 1 离职
     */
    private Integer status;
    /**
     * 备注
     */
    private String remark;

}
