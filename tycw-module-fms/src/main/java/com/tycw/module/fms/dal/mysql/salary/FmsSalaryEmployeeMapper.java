package com.tycw.module.fms.dal.mysql.salary;

import com.tycw.framework.mybatis.core.mapper.BaseMapperX;
import com.tycw.framework.mybatis.core.query.LambdaQueryWrapperX;
import com.tycw.module.fms.dal.dataobject.salary.FmsSalaryEmployeeDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * FMS 员工薪酬档案 Mapper
 *
 * @author 通用财务
 */
@Mapper
public interface FmsSalaryEmployeeMapper extends BaseMapperX<FmsSalaryEmployeeDO> {

    default List<FmsSalaryEmployeeDO> selectListByAccountSetId(Long accountSetId) {
        return selectList(new LambdaQueryWrapperX<FmsSalaryEmployeeDO>()
                .eq(FmsSalaryEmployeeDO::getAccountSetId, accountSetId));
    }

    default FmsSalaryEmployeeDO selectByAccountSetIdAndAuxiliaryItemId(Long accountSetId, Long auxiliaryItemId) {
        return selectOne(new LambdaQueryWrapperX<FmsSalaryEmployeeDO>()
                .eq(FmsSalaryEmployeeDO::getAccountSetId, accountSetId)
                .eq(FmsSalaryEmployeeDO::getAuxiliaryItemId, auxiliaryItemId));
    }

}
