package cn.iocoder.yudao.module.fms.dal.mysql.salary;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.fms.dal.dataobject.salary.FmsSalarySheetItemDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.Collection;
import java.util.List;

/**
 * FMS 月度工资表明细 Mapper
 *
 * @author 芋道源码
 */
@Mapper
public interface FmsSalarySheetItemMapper extends BaseMapperX<FmsSalarySheetItemDO> {

    default List<FmsSalarySheetItemDO> selectListBySheetId(Long sheetId) {
        return selectList(new LambdaQueryWrapperX<FmsSalarySheetItemDO>()
                .eq(FmsSalarySheetItemDO::getSheetId, sheetId));
    }

    default void deleteBySheetId(Long sheetId) {
        delete(new LambdaQueryWrapperX<FmsSalarySheetItemDO>()
                .eq(FmsSalarySheetItemDO::getSheetId, sheetId));
    }

    default List<FmsSalarySheetItemDO> selectListBySheetIds(Collection<Long> sheetIds) {
        if (sheetIds.isEmpty()) {
            return List.of();
        }
        return selectList(new LambdaQueryWrapperX<FmsSalarySheetItemDO>()
                .in(FmsSalarySheetItemDO::getSheetId, sheetIds));
    }

    default FmsSalarySheetItemDO selectBySheetIdAndEmployeeId(Long sheetId, Long employeeId) {
        return selectOne(new LambdaQueryWrapperX<FmsSalarySheetItemDO>()
                .eq(FmsSalarySheetItemDO::getSheetId, sheetId)
                .eq(FmsSalarySheetItemDO::getEmployeeId, employeeId));
    }

}
