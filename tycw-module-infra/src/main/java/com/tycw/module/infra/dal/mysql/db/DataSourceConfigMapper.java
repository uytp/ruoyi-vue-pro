package com.tycw.module.infra.dal.mysql.db;

import com.tycw.framework.mybatis.core.mapper.BaseMapperX;
import com.tycw.module.infra.dal.dataobject.db.DataSourceConfigDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 数据源配置 Mapper
 *
 * @author 通用财务
 */
@Mapper
public interface DataSourceConfigMapper extends BaseMapperX<DataSourceConfigDO> {
}
