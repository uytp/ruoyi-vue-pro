package cn.iocoder.yudao.module.erp.service.finance.integration;

import cn.iocoder.yudao.module.erp.dal.dataobject.finance.integration.ErpInventoryCostDO;

import java.util.List;

/**
 * ERP 存货成本结转 Service 接口（全月一次加权平均法）
 *
 * @author 芋道源码
 */
public interface ErpInventoryCostService {

    /**
     * 计算指定会计期间的存货成本，并生成成本结转 FMS 凭证（借主营业务成本，贷存货科目，按产品挂辅助核算）
     *
     * 若该期间已经结转过（存在成本记录且已生成凭证），直接抛业务异常，需先反结转才能重新结转。
     *
     * @param period 会计期间，格式 yyyy-MM
     * @param userId 操作人用户编号
     * @return 生成的 FMS 凭证编号；若本期无任何销售出库（出库数量为0），不生成凭证，返回 null
     */
    Long calculateAndGenerateCostVoucher(String period, Long userId);

    /**
     * 反结转：删除该期间的成本记录，并清理/反审核对应的 FMS 凭证
     *
     * @param period 会计期间，格式 yyyy-MM
     * @param userId 操作人用户编号
     */
    void cancelCostVoucher(String period, Long userId);

    /**
     * 查询指定期间的存货成本结转明细列表（按产品）
     *
     * @param period 会计期间，格式 yyyy-MM
     * @return 存货成本结转明细列表
     */
    List<ErpInventoryCostDO> getInventoryCostList(String period);

}
