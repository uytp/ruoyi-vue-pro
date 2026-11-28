package cn.iocoder.yudao.module.fms.dal.mysql.salary;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.fms.dal.dataobject.salary.FmsSalaryItemDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * FMS 工资项目设置 Mapper
 *
 * @author 芋道源码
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
