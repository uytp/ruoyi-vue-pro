package cn.iocoder.yudao.module.fms.dal.mysql.salary;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.fms.dal.dataobject.salary.FmsSalaryTaxDeductionDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * FMS 个税专项附加扣除设置 Mapper
 *
 * @author 芋道源码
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
