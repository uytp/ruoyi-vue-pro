package com.tycw.module.fms.dal.mysql.config;

import com.tycw.framework.mybatis.core.mapper.BaseMapperX;
import com.tycw.framework.mybatis.core.query.LambdaQueryWrapperX;
import com.tycw.module.fms.dal.dataobject.config.FmsCurrencyRateDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface FmsCurrencyRateMapper extends BaseMapperX<FmsCurrencyRateDO> {

    default List<FmsCurrencyRateDO> selectListByAccountSetId(Long accountSetId, Long currencyId) {
        return selectList(new LambdaQueryWrapperX<FmsCurrencyRateDO>()
                .eq(FmsCurrencyRateDO::getAccountSetId, accountSetId)
                .eqIfPresent(FmsCurrencyRateDO::getCurrencyId, currencyId)
                .orderByDesc(FmsCurrencyRateDO::getMonth)
                .orderByDesc(FmsCurrencyRateDO::getId));
    }

    default FmsCurrencyRateDO selectByMonth(Long accountSetId, Long currencyId, String month) {
        return selectOne(FmsCurrencyRateDO::getAccountSetId, accountSetId,
                FmsCurrencyRateDO::getCurrencyId, currencyId, FmsCurrencyRateDO::getMonth, month);
    }

    default FmsCurrencyRateDO selectByIdAndAccountSetId(Long id, Long accountSetId) {
        return selectOne(FmsCurrencyRateDO::getId, id, FmsCurrencyRateDO::getAccountSetId, accountSetId);
    }

}
