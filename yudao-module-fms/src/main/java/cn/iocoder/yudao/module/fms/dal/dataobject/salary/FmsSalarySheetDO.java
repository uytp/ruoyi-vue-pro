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
 * FMS 月度工资表（表头） DO
 *
 * @author 芋道源码
 */
@TableName("fms_salary_sheet")
@KeySequence("fms_salary_sheet_seq")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class FmsSalarySheetDO extends BaseDO {

    /** 状态：草稿 */
    public static final int STATUS_DRAFT = 0;
    /** 状态：已核算 */
    public static final int STATUS_CALCULATED = 1;
    /** 状态：已生成凭证 */
    public static final int STATUS_VOUCHER_GENERATED = 2;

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
     * 所属月份 yyyy-MM
     */
    private String period;
    /**
     * 状态：0 草稿 1 已核算 2 已生成凭证
     */
    private Integer status;
    /**
     * 计提工资的凭证
     */
    private Long voucherId;
    /**
     * 发放工资的凭证
     */
    private Long payVoucherId;
    /**
     * 应发合计
     */
    private BigDecimal totalGross;
    /**
     * 扣款合计
     */
    private BigDecimal totalDeduction;
    /**
     * 实发合计
     */
    private BigDecimal totalNet;

}
