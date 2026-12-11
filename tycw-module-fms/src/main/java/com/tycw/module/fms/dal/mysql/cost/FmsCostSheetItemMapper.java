package com.tycw.module.fms.dal.mysql.cost;

import com.tycw.framework.mybatis.core.mapper.BaseMapperX;
import com.tycw.framework.mybatis.core.query.LambdaQueryWrapperX;
import com.tycw.module.fms.dal.dataobject.cost.FmsCostSheetItemDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface FmsCostSheetItemMapper extends BaseMapperX<FmsCostSheetItemDO> {

    default List<FmsCostSheetItemDO> selectListBySheetId(Long sheetId) {
        return selectList(new LambdaQueryWrapperX<FmsCostSheetItemDO>()
                .eq(FmsCostSheetItemDO::getSheetId, sheetId)
                .orderByAsc(FmsCostSheetItemDO::getProductCode)
                .orderByAsc(FmsCostSheetItemDO::getId));
    }

    default void deleteBySheetId(Long sheetId) {
        delete(new LambdaQueryWrapperX<FmsCostSheetItemDO>().eq(FmsCostSheetItemDO::getSheetId, sheetId));
    }

    default List<FmsCostSheetItemDO> selectListBySheetIds(java.util.Collection<Long> sheetIds) {
        if (sheetIds == null || sheetIds.isEmpty()) {
            return java.util.Collections.emptyList();
        }
        return selectList(new LambdaQueryWrapperX<FmsCostSheetItemDO>().in(FmsCostSheetItemDO::getSheetId, sheetIds));
    }

}
