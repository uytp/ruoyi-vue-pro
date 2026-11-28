package cn.iocoder.yudao.module.fms.dal.mysql.config;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.fms.dal.dataobject.config.FmsFinanceParameterDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * FMS 财务参数 Mapper
 *
 * @author 芋道源码
 */
@Mapper
public interface FmsFinanceParameterMapper extends BaseMapperX<FmsFinanceParameterDO> {

    default FmsFinanceParameterDO selectByAccountSetId(Long accountSetId) {
        return selectOne(FmsFinanceParameterDO::getAccountSetId, accountSetId);
    }

    /**
     * 获取当前租户下配置了"进销存默认记账账套"的财务参数记录
     *
     * 租户隔离由框架按当前登录用户的 tenant_id 自动注入，调用方不需要手动传递租户编号
     *
     * @return 财务参数（取第一条非空配置；理论上一个租户只应配置一条）
     */
    default FmsFinanceParameterDO selectDefaultBusinessAccountSet() {
        return selectOne(new LambdaQueryWrapperX<FmsFinanceParameterDO>()
                .isNotNull(FmsFinanceParameterDO::getDefaultBusinessAccountSetId));
    }

}
