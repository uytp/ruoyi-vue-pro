package cn.iocoder.yudao.module.fms.dal.mysql.salary;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.fms.dal.dataobject.salary.FmsSalaryEmployeeDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * FMS 员工薪酬档案 Mapper
 *
 * @author 芋道源码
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
