package com.tycw.module.fms.dal.mysql.salary;

import com.tycw.framework.mybatis.core.mapper.BaseMapperX;
import com.tycw.framework.mybatis.core.query.LambdaQueryWrapperX;
import com.tycw.module.fms.dal.dataobject.salary.FmsSalaryTaxDeductionDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * FMS 个税专项附加扣除设置 Mapper
 *
 * @author 通用财务
 */
@Mapper
public interface FmsSalaryTaxDeductionMapper extends BaseMapperX<FmsSalaryTaxDeductionDO> {

    default List<FmsSalaryTaxDeductionDO> selectListByEmployeeId(Long employeeId) {
        return selectList(new LambdaQueryWrapperX<FmsSalaryTaxDeductionDO>()
                .eq(FmsSalaryTaxDeductionDO::getEmployeeId, employeeId)
                .orderByAsc(FmsSalaryTaxDeductionDO::getStartPeriod));
    }

    default List<FmsSalaryTaxDeductionDO> selectListByAccountSetId(Long accountSetId) {
        return selectList(new LambdaQueryWrapperX<FmsSalaryTaxDeductionDO>()
                .eq(FmsSalaryTaxDeductionDO::getAccountSetId, accountSetId));
    }

}
