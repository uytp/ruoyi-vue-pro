package cn.iocoder.yudao.module.erp.dal.mysql.finance.integration;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.erp.dal.dataobject.finance.integration.ErpInventoryCostDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * ERP 存货成本结转 Mapper
 *
 * @author 芋道源码
 */
@Mapper
public interface ErpInventoryCostMapper extends BaseMapperX<ErpInventoryCostDO> {

    default List<ErpInventoryCostDO> selectListByAccountSetIdAndPeriod(Long accountSetId, String period) {
        return selectList(new LambdaQueryWrapperX<ErpInventoryCostDO>()
                .eq(ErpInventoryCostDO::getAccountSetId, accountSetId)
                .eq(ErpInventoryCostDO::getPeriod, period));
    }

    default ErpInventoryCostDO selectByAccountSetIdAndProductIdAndPeriod(Long accountSetId, Long productId, String period) {
        return selectOne(new LambdaQueryWrapperX<ErpInventoryCostDO>()
                .eq(ErpInventoryCostDO::getAccountSetId, accountSetId)
                .eq(ErpInventoryCostDO::getProductId, productId)
                .eq(ErpInventoryCostDO::getPeriod, period));
    }

    /**
     * 查询某产品"小于指定期间"的最近一条记录，用于取上月月末结存作为本月月初结存
     */
    default ErpInventoryCostDO selectLatestBeforePeriod(Long accountSetId, Long productId, String period) {
        return selectOne(new LambdaQueryWrapperX<ErpInventoryCostDO>()
                .eq(ErpInventoryCostDO::getAccountSetId, accountSetId)
                .eq(ErpInventoryCostDO::getProductId, productId)
                .lt(ErpInventoryCostDO::getPeriod, period)
                .orderByDesc(ErpInventoryCostDO::getPeriod)
                .last("LIMIT 1"));
    }

}
