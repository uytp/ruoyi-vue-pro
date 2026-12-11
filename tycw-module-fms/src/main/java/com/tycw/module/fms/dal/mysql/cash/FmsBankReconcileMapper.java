package com.tycw.module.fms.dal.mysql.cash;

import com.tycw.framework.mybatis.core.mapper.BaseMapperX;
import com.tycw.framework.mybatis.core.query.LambdaQueryWrapperX;
import com.tycw.module.fms.dal.dataobject.cash.FmsBankReconcileDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * FMS 银行余额调节表 Mapper
 *
 * @author 通用财务
 */
@Mapper
public interface FmsBankReconcileMapper extends BaseMapperX<FmsBankReconcileDO> {

    default FmsBankReconcileDO selectByAccountSetIdAndSubjectIdAndMonth(Long accountSetId, Long subjectId,
            String month) {
        return selectOne(new LambdaQueryWrapperX<FmsBankReconcileDO>()
                .eq(FmsBankReconcileDO::getAccountSetId, accountSetId)
                .eq(FmsBankReconcileDO::getSubjectId, subjectId)
                .eq(FmsBankReconcileDO::getMonth, month));
    }

    default List<FmsBankReconcileDO> selectListByAccountSetId(Long accountSetId) {
        return selectList(new LambdaQueryWrapperX<FmsBankReconcileDO>()
                .eq(FmsBankReconcileDO::getAccountSetId, accountSetId)
                .orderByDesc(FmsBankReconcileDO::getMonth));
    }

}
