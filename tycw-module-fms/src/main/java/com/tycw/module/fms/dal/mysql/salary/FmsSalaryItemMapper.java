package com.tycw.module.fms.dal.mysql.salary;

import com.tycw.framework.mybatis.core.mapper.BaseMapperX;
import com.tycw.framework.mybatis.core.query.LambdaQueryWrapperX;
import com.tycw.module.fms.dal.dataobject.salary.FmsSalaryItemDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * FMS 工资项目设置 Mapper
 *
 * @author 通用财务
 */
@Mapper
public interface FmsSalaryItemMapper extends BaseMapperX<FmsSalaryItemDO> {

    default List<FmsSalaryItemDO> selectListByAccountSetId(Long accountSetId) {
        return selectList(new LambdaQueryWrapperX<FmsSalaryItemDO>()
                .eq(FmsSalaryItemDO::getAccountSetId, accountSetId)
                .orderByAsc(FmsSalaryItemDO::getSort));
    }

    default FmsSalaryItemDO selectByAccountSetIdAndCode(Long accountSetId, String code) {
        return selectOne(new LambdaQueryWrapperX<FmsSalaryItemDO>()
                .eq(FmsSalaryItemDO::getAccountSetId, accountSetId)
                .eq(FmsSalaryItemDO::getCode, code));
    }

}
