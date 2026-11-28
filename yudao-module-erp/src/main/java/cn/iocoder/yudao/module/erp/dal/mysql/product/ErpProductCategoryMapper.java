package cn.iocoder.yudao.module.erp.dal.mysql.product;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import cn.iocoder.yudao.module.erp.controller.admin.product.vo.category.ErpProductCategorySaveReqVO;
import cn.iocoder.yudao.module.erp.controller.admin.product.vo.category.ErpProductCategoryListReqVO;
import cn.iocoder.yudao.module.erp.dal.dataobject.product.ErpProductCategoryDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * ERP 产品分类 Mapper
 *
 * @author 芋道源码
 */
@Mapper
public interface ErpProductCategoryMapper extends BaseMapperX<ErpProductCategoryDO> {

    default List<ErpProductCategoryDO> selectList(ErpProductCategoryListReqVO reqVO) {
        return selectList(new LambdaQueryWrapperX<ErpProductCategoryDO>()
                .likeIfPresent(ErpProductCategoryDO::getName, reqVO.getName())
                .eqIfPresent(ErpProductCategoryDO::getStatus, reqVO.getStatus())
                .orderByDesc(ErpProductCategoryDO::getId));
    }

	default ErpProductCategoryDO selectByParentIdAndName(Long parentId, String name) {
	    return selectOne(ErpProductCategoryDO::getParentId, parentId, ErpProductCategoryDO::getName, name);
	}

    default Long selectCountByParentId(Long parentId) {
        return selectCount(ErpProductCategoryDO::getParentId, parentId);
    }

    /**
     * 更新分类，并显式处理 fmsInventorySubjectId 为 null 的情况（MyBatis-Plus 默认 updateById 不写入 null 字段，
     * 若 fmsInventorySubjectId 传 null 表示用户想清空映射，必须用 .set(..., null) 显式处理才能真正清空）
     */
    default void updateByIdWithFmsSubjectClear(ErpProductCategoryDO updateObj) {
        if (updateObj.getFmsInventorySubjectId() != null) {
            updateById(updateObj);
            return;
        }
        update(new LambdaUpdateWrapper<ErpProductCategoryDO>()
                .eq(ErpProductCategoryDO::getId, updateObj.getId())
                .set(ErpProductCategoryDO::getFmsInventorySubjectId, null));
    }

}
