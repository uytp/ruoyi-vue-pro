package cn.iocoder.yudao.module.fms.dal.mysql.salary;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.fms.dal.dataobject.salary.FmsSalarySheetDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * FMS 月度工资表（表头） Mapper
 *
 * @author 芋道源码
 */
@Mapper
public interface FmsSalarySheetMapper extends BaseMapperX<FmsSalarySheetDO> {

    default FmsSalarySheetDO selectByAccountSetIdAndPeriod(Long accountSetId, String period) {
        return selectOne(new LambdaQueryWrapperX<FmsSalarySheetDO>()
                .eq(FmsSalarySheetDO::getAccountSetId, accountSetId)
                .eq(FmsSalarySheetDO::getPeriod, period));
    }

    default List<FmsSalarySheetDO> selectListByAccountSetId(Long accountSetId) {
        return selectList(new LambdaQueryWrapperX<FmsSalarySheetDO>()
                .eq(FmsSalarySheetDO::getAccountSetId, accountSetId)
                .orderByAsc(FmsSalarySheetDO::getPeriod));
    }

    /**
     * 查询某个年度（period 以 year- 开头）、在某个月份之前（不含）的所有工资表，按月份升序。
     * 用于累计预扣法逐月滚算。
     */
    default List<FmsSalarySheetDO> selectListByAccountSetIdAndYearBefore(Long accountSetId, String year,
            String beforePeriod) {
        return selectList(new LambdaQueryWrapperX<FmsSalarySheetDO>()
                .eq(FmsSalarySheetDO::getAccountSetId, accountSetId)
                .likeRight(FmsSalarySheetDO::getPeriod, year)
                .lt(FmsSalarySheetDO::getPeriod, beforePeriod)
                .orderByAsc(FmsSalarySheetDO::getPeriod));
    }

}
