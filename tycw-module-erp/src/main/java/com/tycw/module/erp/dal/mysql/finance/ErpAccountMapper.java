package com.tycw.module.erp.dal.mysql.finance;

import com.tycw.framework.common.pojo.PageResult;
import com.tycw.framework.mybatis.core.mapper.BaseMapperX;
import com.tycw.framework.mybatis.core.query.LambdaQueryWrapperX;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.tycw.module.erp.controller.admin.finance.vo.account.ErpAccountPageReqVO;
import com.tycw.module.erp.dal.dataobject.finance.ErpAccountDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * ERP 结算账户 Mapper
 *
 * @author 通用财务
 */
@Mapper
public interface ErpAccountMapper extends BaseMapperX<ErpAccountDO> {

    default PageResult<ErpAccountDO> selectPage(ErpAccountPageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<ErpAccountDO>()
                .likeIfPresent(ErpAccountDO::getName, reqVO.getName())
                .likeIfPresent(ErpAccountDO::getNo, reqVO.getNo())
                .eqIfPresent(ErpAccountDO::getRemark, reqVO.getRemark())
                .orderByDesc(ErpAccountDO::getId));
    }

    default ErpAccountDO selectByDefaultStatus() {
        return selectOne(ErpAccountDO::getDefaultStatus, true);
    }

    default List<ErpAccountDO> selectListByStatus(Integer status) {
        return selectList(ErpAccountDO::getStatus, status);
    }

    /**
     * 更新账户，并显式处理 fmsSubjectId 为 null 的情况（MyBatis-Plus 默认 updateById 不写入 null 字段，
     * 若 fmsSubjectId 传 null 表示用户想清空映射，必须用 .set(..., null) 显式处理才能真正清空）
     */
    default void updateByIdWithFmsSubjectClear(ErpAccountDO updateObj) {
        if (updateObj.getFmsSubjectId() != null) {
            updateById(updateObj);
            return;
        }
        update(new LambdaUpdateWrapper<ErpAccountDO>()
                .eq(ErpAccountDO::getId, updateObj.getId())
                .set(ErpAccountDO::getFmsSubjectId, null));
    }

}
