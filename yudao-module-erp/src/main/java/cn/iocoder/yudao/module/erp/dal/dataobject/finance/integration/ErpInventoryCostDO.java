package cn.iocoder.yudao.module.erp.dal.dataobject.finance.integration;

import cn.iocoder.yudao.framework.mybatis.core.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.*;

import java.math.BigDecimal;

/**
 * ERP 存货成本结转（全月一次加权平均法） DO
 *
 * 按"账套+产品+会计期间"唯一记录一行：汇总该产品当月的入库/出库数量金额，
 * 算出月末加权平均单价，据此结转当月销售成本。
 *
 * @author 芋道源码
 */
@TableName(value = "erp_inventory_cost")
@KeySequence("erp_inventory_cost_seq")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ErpInventoryCostDO extends BaseDO {

    /**
     * 编号
     */
    @TableId
    private Long id;
    /**
     * 账套编号（FMS侧，跨模块不直接引用类型）
     */
    private Long accountSetId;
    /**
     * 产品编号
     *
     * 关联 {@link cn.iocoder.yudao.module.erp.dal.dataobject.product.ErpProductDO#getId()}
     */
    private Long productId;
    /**
     * 会计期间，格式 YYYY-MM
     */
    private String period;

    /**
     * 月初结存数量
     */
    private BigDecimal beginCount;
    /**
     * 月初结存金额
     */
    private BigDecimal beginAmount;
    /**
     * 本月入库数量（采购入库-采购退货）
     */
    private BigDecimal inCount;
    /**
     * 本月入库金额（采购入库-采购退货）
     */
    private BigDecimal inAmount;
    /**
     * 本月出库数量（销售出库-销售退货）
     */
    private BigDecimal outCount;
    /**
     * 月末加权平均单价 = (月初结存金额+本月入库金额)/(月初结存数量+本月入库数量)
     */
    private BigDecimal avgPrice;
    /**
     * 本月销售成本结转金额 = 本月出库数量 * 月末加权平均单价
     */
    private BigDecimal costAmount;
    /**
     * 月末结存数量 = 月初+入库-出库
     */
    private BigDecimal endCount;
    /**
     * 月末结存金额 = 月初金额+入库金额-成本结转金额
     */
    private BigDecimal endAmount;

    /**
     * 关联的成本结转 FMS 凭证编号（一个账套+月份汇总成一张凭证，所有产品该字段值相同）
     *
     * 关联 FmsVoucherDO 的 id（FMS侧，跨模块不直接引用类型）
     */
    private Long fmsVoucherId;

}
