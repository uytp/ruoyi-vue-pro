package cn.iocoder.yudao.module.fms.dal.dataobject.salary;

import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/**
 * FMS 工资项目设置 DO
 *
 * @author 芋道源码
 */
@TableName("fms_salary_item")
@KeySequence("fms_salary_item_seq")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class FmsSalaryItemDO extends BaseDO {

    /** 类别：应发项 */
    public static final int CATEGORY_GROSS = 1;
    /** 类别：扣款项 */
    public static final int CATEGORY_DEDUCTION = 2;

    /** 取值方式：手工录入 */
    public static final int CALC_TYPE_MANUAL = 1;
    /** 取值方式：系统计算 */
    public static final int CALC_TYPE_SYSTEM = 2;

    /** 系统计算项目固定编码：养老保险（个人） */
    public static final String CODE_SOCIAL_PERSONAL = "SOCIAL_PERSONAL";
    /** 系统计算项目固定编码：住房公积金（个人） */
    public static final String CODE_FUND_PERSONAL = "FUND_PERSONAL";
    /** 系统计算项目固定编码：个人所得税 */
    public static final String CODE_TAX = "TAX";

    /** 状态：启用 */
    public static final int STATUS_ENABLE = 0;
    /** 状态：停用 */
    public static final int STATUS_DISABLE = 1;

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
     * 项目编码
     */
    private String code;
    /**
     * 项目名称
     */
    private String name;
    /**
     * 类别：1 应发项 2 扣款项
     */
    private Integer category;
    /**
     * 取值方式：1 手工录入 2 系统计算
     */
    private Integer calcType;
    /**
     * 是否计入个税计税基数
     */
    private Boolean taxable;
    /**
     * 对应会计科目
     */
    private Long subjectId;
    /**
     * 排序
     */
    private Integer sort;
    /**
     * 状态：0 启用 1 停用
     */
    private Integer status;
    /**
     * 备注
     */
    private String remark;

}
