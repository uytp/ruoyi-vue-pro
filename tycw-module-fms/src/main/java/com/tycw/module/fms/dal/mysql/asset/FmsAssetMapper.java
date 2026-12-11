package com.tycw.module.fms.dal.mysql.asset;

import com.tycw.framework.mybatis.core.mapper.BaseMapperX;
import com.tycw.framework.mybatis.core.query.LambdaQueryWrapperX;
import com.tycw.module.fms.dal.dataobject.asset.FmsAssetDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * FMS 固定资产卡片 Mapper
 *
 * @author 通用财务
 */
@Mapper
public interface FmsAssetMapper extends BaseMapperX<FmsAssetDO> {

    default List<FmsAssetDO> selectListByAccountSetId(Long accountSetId) {
        return selectList(new LambdaQueryWrapperX<FmsAssetDO>()
                .eq(FmsAssetDO::getAccountSetId, accountSetId)
                .orderByAsc(FmsAssetDO::getCode));
    }

    default FmsAssetDO selectByAccountSetIdAndCode(Long accountSetId, String code) {
        return selectOne(new LambdaQueryWrapperX<FmsAssetDO>()
                .eq(FmsAssetDO::getAccountSetId, accountSetId)
                .eq(FmsAssetDO::getCode, code));
    }

    default Long selectCountByCategoryId(Long accountSetId, Long categoryId) {
        return selectCount(new LambdaQueryWrapperX<FmsAssetDO>()
                .eq(FmsAssetDO::getAccountSetId, accountSetId)
                .eq(FmsAssetDO::getCategoryId, categoryId));
    }

}
