package cn.iocoder.yudao.module.fms.service.salary;

import cn.iocoder.yudao.module.fms.controller.admin.salary.vo.*;

import java.util.List;

/**
 * FMS 工资 Service 接口
 *
 * @author 芋道源码
 */
public interface FmsSalaryService {

    // ==================== 工资项目 ====================

    List<FmsSalaryItemRespVO> getItemList(Long accountSetId, Long userId);

    Long saveItem(FmsSalaryItemSaveReqVO reqVO, Long userId);

    void deleteItem(Long accountSetId, Long id, Long userId);

    // ==================== 员工薪酬档案 ====================

    List<FmsSalaryEmployeeRespVO> getEmployeeList(Long accountSetId, Integer status, Long userId);

    Long saveEmployee(FmsSalaryEmployeeSaveReqVO reqVO, Long userId);

    void deleteEmployee(Long accountSetId, Long id, Long userId);

    // ==================== 个税专项附加扣除 ====================

    List<FmsSalaryTaxDeductionRespVO> getDeductionList(Long accountSetId, Long employeeId, Long userId);

    Long saveDeduction(FmsSalaryTaxDeductionSaveReqVO reqVO, Long userId);

    void deleteDeduction(Long accountSetId, Long id, Long userId);

    // ==================== 月度工资核算 ====================

    /**
     * 获得某个月的工资表：已核算显示实际结果，还没核算显示空壳（在职员工名单 + 工资项目列）
     */
    FmsSalarySheetRespVO getSheet(Long accountSetId, String period, Long userId);

    /**
     * 核算工资：按录入的手工项目取值，自动算五险一金和累计预扣法个税，保存工资表和明细
     *
     * @return 工资表编号
     */
    Long calcSheet(FmsSalaryCalcReqVO reqVO, Long userId);

    /**
     * 生成工资凭证（计提）：借管理费用等（按工资项目对应科目），贷应付职工薪酬
     *
     * @return 凭证编号
     */
    Long generateVoucher(Long accountSetId, String period, Long userId);

    /**
     * 撤销工资凭证（计提）：删除凭证，工资表状态回退为已核算
     */
    void revokeVoucher(Long accountSetId, String period, Long userId);

    /**
     * 发放工资：生成发放凭证，借应付职工薪酬，贷银行存款/库存现金
     *
     * @return 凭证编号
     */
    Long payVoucher(Long accountSetId, String period, Long paySubjectId, Long userId);

}
