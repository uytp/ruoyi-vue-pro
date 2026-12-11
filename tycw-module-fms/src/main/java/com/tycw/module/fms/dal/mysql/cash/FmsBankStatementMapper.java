package com.tycw.module.fms.dal.mysql.cash;

import com.tycw.framework.mybatis.core.mapper.BaseMapperX;
import com.tycw.framework.mybatis.core.query.LambdaQueryWrapperX;
import com.tycw.module.fms.dal.dataobject.cash.FmsBankStatementDO;
import org.apache.ibatis.annotations.Mapper;

import java.time.LocalDate;
import java.util.List;

/**
 * FMS 银行对账单 Mapper
 *
 * @author 通用财务
 */
@Mapper
public interface FmsBankStatementMapper extends BaseMapperX<FmsBankStatementDO> {

    default List<FmsBankStatementDO> selectListByAccountSetIdAndSubjectId(Long accountSetId, Long subjectId,
            LocalDate beginDate, LocalDate endDate) {
        return selectList(new LambdaQueryWrapperX<FmsBankStatementDO>()
                .eq(FmsBankStatementDO::getAccountSetId, accountSetId)
                .eq(FmsBankStatementDO::getSubjectId, subjectId)
                .geIfPresent(FmsBankStatementDO::getStatementDate, beginDate)
                .leIfPresent(FmsBankStatementDO::getStatementDate, endDate)
                .orderByAsc(FmsBankStatementDO::getStatementDate)
                .orderByAsc(FmsBankStatementDO::getId));
    }

    default List<FmsBankStatementDO> selectListByReferenceNos(Long accountSetId, List<String> referenceNos) {
        return selectList(new LambdaQueryWrapperX<FmsBankStatementDO>()
                .eq(FmsBankStatementDO::getAccountSetId, accountSetId)
                .in(FmsBankStatementDO::getReferenceNo, referenceNos));
    }

}
