package com.tycw.module.fms.dal.mysql.asset;

import com.tycw.framework.mybatis.core.mapper.BaseMapperX;
import com.tycw.framework.mybatis.core.query.LambdaQueryWrapperX;
import com.tycw.module.fms.dal.dataobject.asset.FmsAssetCategoryDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * FMS 固定资产类别 Mapper
 *
 * @author 通用财务
 */
@Mapper
public interface FmsAssetCategoryMapper extends BaseMapperX<FmsAssetCategoryDO> {

    default List<FmsAssetCategoryDO> selectListByAccountSetId(Long accountSetId) {
        return selectList(new LambdaQueryWrapperX<FmsAssetCategoryDO>()
                .eq(FmsAssetCategoryDO::getAccountSetId, accountSetId)
                .orderByAsc(FmsAssetCategoryDO::getCode));
    }

    default FmsAssetCategoryDO selectByAccountSetIdAndCode(Long accountSetId, String code) {
        return selectOne(new LambdaQueryWrapperX<FmsAssetCategoryDO>()
                .eq(FmsAssetCategoryDO::getAccountSetId, accountSetId)
                .eq(FmsAssetCategoryDO::getCode, code));
    }

}
