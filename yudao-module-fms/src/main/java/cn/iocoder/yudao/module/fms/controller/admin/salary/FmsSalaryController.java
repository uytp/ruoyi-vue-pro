package cn.iocoder.yudao.module.fms.controller.admin.salary;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.fms.controller.admin.salary.vo.*;
import cn.iocoder.yudao.module.fms.service.salary.FmsSalaryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;
import static cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils.getLoginUserId;

@Tag(name = "管理后台 - FMS 工资")
@RestController
@RequestMapping("/fms/salary")
@Validated
public class FmsSalaryController {

    @Resource
    private FmsSalaryService salaryService;

    // ==================== 工资项目 ====================

    @GetMapping("/item/list")
    @Operation(summary = "获得工资项目列表")
    @PreAuthorize("@ss.hasPermission('fms:salary:item:query')")
    public CommonResult<List<FmsSalaryItemRespVO>> getItemList(@RequestParam("accountSetId") Long accountSetId) {
        return success(salaryService.getItemList(accountSetId, getLoginUserId()));
    }

    @PostMapping("/item/save")
    @Operation(summary = "新增或修改工资项目")
    @PreAuthorize("@ss.hasPermission('fms:salary:item:save')")
    public CommonResult<Long> saveItem(@Valid @RequestBody FmsSalaryItemSaveReqVO reqVO) {
        return success(salaryService.saveItem(reqVO, getLoginUserId()));
    }

    @DeleteMapping("/item/delete")
    @Operation(summary = "删除工资项目")
    @PreAuthorize("@ss.hasPermission('fms:salary:item:delete')")
    public CommonResult<Boolean> deleteItem(@RequestParam("accountSetId") Long accountSetId,
            @RequestParam("id") Long id) {
        salaryService.deleteItem(accountSetId, id, getLoginUserId());
        return success(true);
    }

    // ==================== 员工薪酬档案 ====================

    @GetMapping("/employee/list")
    @Operation(summary = "获得员工薪酬档案列表")
    @PreAuthorize("@ss.hasPermission('fms:salary:employee:query')")
    public CommonResult<List<FmsSalaryEmployeeRespVO>> getEmployeeList(@RequestParam("accountSetId") Long accountSetId,
            @RequestParam(value = "status", required = false) Integer status) {
        return success(salaryService.getEmployeeList(accountSetId, status, getLoginUserId()));
    }

    @PostMapping("/employee/save")
    @Operation(summary = "新增或修改员工薪酬档案")
    @PreAuthorize("@ss.hasPermission('fms:salary:employee:save')")
    public CommonResult<Long> saveEmployee(@Valid @RequestBody FmsSalaryEmployeeSaveReqVO reqVO) {
        return success(salaryService.saveEmployee(reqVO, getLoginUserId()));
    }

    @DeleteMapping("/employee/delete")
    @Operation(summary = "删除员工薪酬档案")
    @PreAuthorize("@ss.hasPermission('fms:salary:employee:delete')")
    public CommonResult<Boolean> deleteEmployee(@RequestParam("accountSetId") Long accountSetId,
            @RequestParam("id") Long id) {
        salaryService.deleteEmployee(accountSetId, id, getLoginUserId());
        return success(true);
    }

    // ==================== 个税专项附加扣除 ====================

    @GetMapping("/deduction/list")
    @Operation(summary = "获得个税专项附加扣除列表")
    @PreAuthorize("@ss.hasPermission('fms:salary:deduction:query')")
    public CommonResult<List<FmsSalaryTaxDeductionRespVO>> getDeductionList(
            @RequestParam("accountSetId") Long accountSetId,
            @RequestParam(value = "employeeId", required = false) Long employeeId) {
        return success(salaryService.getDeductionList(accountSetId, employeeId, getLoginUserId()));
    }

    @PostMapping("/deduction/save")
    @Operation(summary = "新增或修改个税专项附加扣除")
    @PreAuthorize("@ss.hasPermission('fms:salary:deduction:save')")
    public CommonResult<Long> saveDeduction(@Valid @RequestBody FmsSalaryTaxDeductionSaveReqVO reqVO) {
        return success(salaryService.saveDeduction(reqVO, getLoginUserId()));
    }

    @DeleteMapping("/deduction/delete")
    @Operation(summary = "删除个税专项附加扣除")
    @PreAuthorize("@ss.hasPermission('fms:salary:deduction:save')")
    public CommonResult<Boolean> deleteDeduction(@RequestParam("accountSetId") Long accountSetId,
            @RequestParam("id") Long id) {
        salaryService.deleteDeduction(accountSetId, id, getLoginUserId());
        return success(true);
    }

    // ==================== 月度工资核算 ====================

    @GetMapping("/sheet/get")
    @Operation(summary = "获得某个月的工资表")
    @PreAuthorize("@ss.hasPermission('fms:salary:sheet:query')")
    public CommonResult<FmsSalarySheetRespVO> getSheet(@RequestParam("accountSetId") Long accountSetId,
            @RequestParam("period") String period) {
        return success(salaryService.getSheet(accountSetId, period, getLoginUserId()));
    }

    @PostMapping("/sheet/calculate")
    @Operation(summary = "核算工资")
    @PreAuthorize("@ss.hasPermission('fms:salary:sheet:calculate')")
    public CommonResult<Long> calcSheet(@Valid @RequestBody FmsSalaryCalcReqVO reqVO) {
        return success(salaryService.calcSheet(reqVO, getLoginUserId()));
    }

    @PostMapping("/sheet/generate-voucher")
    @Operation(summary = "生成工资凭证（计提）")
    @PreAuthorize("@ss.hasPermission('fms:salary:sheet:generate')")
    public CommonResult<Long> generateVoucher(@RequestParam("accountSetId") Long accountSetId,
            @RequestParam("period") String period) {
        return success(salaryService.generateVoucher(accountSetId, period, getLoginUserId()));
    }

    @DeleteMapping("/sheet/revoke-voucher")
    @Operation(summary = "撤销工资凭证（计提）")
    @PreAuthorize("@ss.hasPermission('fms:salary:sheet:generate')")
    public CommonResult<Boolean> revokeVoucher(@RequestParam("accountSetId") Long accountSetId,
            @RequestParam("period") String period) {
        salaryService.revokeVoucher(accountSetId, period, getLoginUserId());
        return success(true);
    }

    @PostMapping("/sheet/pay")
    @Operation(summary = "发放工资")
    @PreAuthorize("@ss.hasPermission('fms:salary:sheet:pay')")
    public CommonResult<Long> payVoucher(@Valid @RequestBody FmsSalaryPayReqVO reqVO) {
        return success(salaryService.payVoucher(reqVO.getAccountSetId(), reqVO.getPeriod(),
                reqVO.getPaySubjectId(), getLoginUserId()));
    }

}
