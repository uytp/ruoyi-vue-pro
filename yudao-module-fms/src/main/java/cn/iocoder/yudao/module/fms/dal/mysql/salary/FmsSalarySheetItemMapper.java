package cn.iocoder.yudao.module.fms.dal.mysql.salary;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.fms.dal.dataobject.salary.FmsSalarySheetItemDO;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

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

    /**
     * 物理删除某工资表下已被逻辑删除（deleted=1）的明细行。
     *
     * 背景（2026-11-30 真机测试发现）：deleteBySheetId 走的是 MyBatis-Plus 的逻辑删除，
     * 只是把 deleted 改成 1，不会真正清掉记录。工资表明细的唯一索引是
     * (sheet_id, employee_id, deleted, tenant_id)，“核算 -> 生成凭证 -> 撤销 -> 再次核算”
     * 反复几轮后，同一个 sheet_id+employee_id 会积累多条 deleted=1 的历史行，一旦某次撤销
     * 时的逻辑删除 UPDATE 撞上已有的 deleted=1 行，会在这个唯一索引上报
     * SQLIntegrityConstraintViolationException，表现为前端看到的“系统异常”（500）。
     * 撤销凭证（revokeVoucher）之后调用本方法把本月的历史软删除行彻底清掉，避免这个积累。
     */
    @Delete("DELETE FROM fms_salary_sheet_item WHERE sheet_id = #{sheetId} AND deleted = 1")
    void purgeDeletedBySheetId(@Param("sheetId") Long sheetId);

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
