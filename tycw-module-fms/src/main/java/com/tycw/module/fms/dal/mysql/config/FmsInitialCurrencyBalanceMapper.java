package com.tycw.module.fms.dal.mysql.config;

import com.tycw.framework.mybatis.core.mapper.BaseMapperX;
import com.tycw.module.fms.dal.dataobject.config.FmsInitialCurrencyBalanceDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface FmsInitialCurrencyBalanceMapper extends BaseMapperX<FmsInitialCurrencyBalanceDO> {

    default List<FmsInitialCurrencyBalanceDO> selectListByAccountSetId(Long accountSetId) {
        return selectList(FmsInitialCurrencyBalanceDO::getAccountSetId, accountSetId);
    }

}
