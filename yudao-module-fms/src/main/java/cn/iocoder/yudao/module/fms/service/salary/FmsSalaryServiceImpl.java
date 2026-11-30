package cn.iocoder.yudao.module.fms.service.salary;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.module.fms.controller.admin.salary.vo.*;
import cn.iocoder.yudao.module.fms.controller.admin.voucher.vo.FmsVoucherEntrySaveReqVO;
import cn.iocoder.yudao.module.fms.controller.admin.voucher.vo.FmsVoucherSaveReqVO;
import cn.iocoder.yudao.module.fms.dal.dataobject.config.FmsAuxiliaryItemDO;
import cn.iocoder.yudao.module.fms.dal.dataobject.config.FmsSubjectDO;
import cn.iocoder.yudao.module.fms.dal.dataobject.salary.FmsSalaryEmployeeDO;
import cn.iocoder.yudao.module.fms.dal.dataobject.salary.FmsSalaryItemDO;
import cn.iocoder.yudao.module.fms.dal.dataobject.salary.FmsSalarySheetDO;
import cn.iocoder.yudao.module.fms.dal.dataobject.salary.FmsSalarySheetItemDO;
import cn.iocoder.yudao.module.fms.dal.dataobject.salary.FmsSalaryTaxDeductionDO;
import cn.iocoder.yudao.module.fms.dal.dataobject.config.FmsVoucherWordDO;
import cn.iocoder.yudao.module.fms.dal.dataobject.voucher.FmsVoucherDO;
import cn.iocoder.yudao.module.fms.dal.mysql.salary.FmsSalaryEmployeeMapper;
import cn.iocoder.yudao.module.fms.dal.mysql.salary.FmsSalaryItemMapper;
import cn.iocoder.yudao.module.fms.dal.mysql.salary.FmsSalarySheetItemMapper;
import cn.iocoder.yudao.module.fms.dal.mysql.salary.FmsSalarySheetMapper;
import cn.iocoder.yudao.module.fms.dal.mysql.salary.FmsSalaryTaxDeductionMapper;
import cn.iocoder.yudao.module.fms.enums.config.FmsAuxiliaryTypeEnum;
import cn.iocoder.yudao.module.fms.service.config.FmsAuxiliaryItemService;
import cn.iocoder.yudao.module.fms.service.config.FmsSubjectService;
import cn.iocoder.yudao.module.fms.service.config.FmsVoucherWordService;
import cn.iocoder.yudao.module.fms.service.voucher.FmsVoucherService;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjUtil;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertList;
import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertMap;
import static cn.iocoder.yudao.module.fms.enums.ErrorCodeConstants.*;
import static java.math.BigDecimal.ZERO;

/**
 * FMS 工资 Service 实现类
 *
 * @author 芋道源码
 */
@Service
public class FmsSalaryServiceImpl implements FmsSalaryService {

    /** 应付职工薪酬科目编码 */
    private static final String SUBJECT_CODE_SALARY_PAYABLE = "2211";

    @Resource
    private FmsSalaryItemMapper itemMapper;
    @Resource
    private FmsSalaryEmployeeMapper employeeMapper;
    @Resource
    private FmsSalaryTaxDeductionMapper deductionMapper;
    @Resource
    private FmsSalarySheetMapper sheetMapper;
    @Resource
    private FmsSalarySheetItemMapper sheetItemMapper;

    @Resource
    private FmsAuxiliaryItemService auxiliaryItemService;
    @Resource
    private FmsSubjectService subjectService;
    @Resource
    private FmsVoucherService voucherService;
    @Resource
    private FmsVoucherWordService voucherWordService;

    // ==================== 工资项目 ====================

    @Override
    public List<FmsSalaryItemRespVO> getItemList(Long accountSetId, Long userId) {
        Map<Long, FmsSubjectDO> subjectMap = getSubjectMap(accountSetId, userId);
        return convertList(itemMapper.selectListByAccountSetId(accountSetId), item -> {
            FmsSalaryItemRespVO vo = new FmsSalaryItemRespVO();
            vo.setId(item.getId());
            vo.setCode(item.getCode());
            vo.setName(item.getName());
            vo.setCategory(item.getCategory());
            vo.setCalcType(item.getCalcType());
            vo.setTaxable(item.getTaxable());
            vo.setSubjectId(item.getSubjectId());
            vo.setSubjectName(subjectLabel(subjectMap.get(item.getSubjectId())));
            vo.setSort(item.getSort());
            vo.setStatus(item.getStatus());
            vo.setRemark(item.getRemark());
            return vo;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long saveItem(FmsSalaryItemSaveReqVO reqVO, Long userId) {
        FmsSalaryItemDO item;
        if (reqVO.getId() == null) {
            item = new FmsSalaryItemDO();
            item.setAccountSetId(reqVO.getAccountSetId());
            String code = reqVO.getCode();
            if (code == null || code.isBlank()) {
                code = "ITEM" + System.currentTimeMillis();
            }
            FmsSalaryItemDO exists = itemMapper.selectByAccountSetIdAndCode(reqVO.getAccountSetId(), code);
            if (exists != null) {
                throw exception(SALARY_ITEM_CODE_DUPLICATE, code);
            }
            item.setCode(code);
        } else {
            item = validateItem(reqVO.getAccountSetId(), reqVO.getId());
        }
        item.setName(reqVO.getName());
        item.setCategory(reqVO.getCategory());
        item.setCalcType(ObjUtil.defaultIfNull(reqVO.getCalcType(), FmsSalaryItemDO.CALC_TYPE_MANUAL));
        item.setTaxable(ObjUtil.defaultIfNull(reqVO.getTaxable(), Boolean.TRUE));
        item.setSubjectId(reqVO.getSubjectId());
        item.setSort(ObjUtil.defaultIfNull(reqVO.getSort(), 0));
        item.setStatus(ObjUtil.defaultIfNull(reqVO.getStatus(), FmsSalaryItemDO.STATUS_ENABLE));
        item.setRemark(reqVO.getRemark());
        if (item.getId() == null) {
            itemMapper.insert(item);
        } else {
            itemMapper.updateById(item);
        }
        return item.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteItem(Long accountSetId, Long id, Long userId) {
        validateItem(accountSetId, id);
        itemMapper.deleteById(id);
    }

    // ==================== 员工薪酬档案 ====================

    @Override
    public List<FmsSalaryEmployeeRespVO> getEmployeeList(Long accountSetId, Integer status, Long userId) {
        Map<Long, FmsAuxiliaryItemDO> auxiliaryItemMap = convertMap(
                auxiliaryItemService.getAuxiliaryItemListByAccountSetId(accountSetId, userId),
                FmsAuxiliaryItemDO::getId);
        List<FmsSalaryEmployeeRespVO> result = new ArrayList<>();
        for (FmsSalaryEmployeeDO employee : employeeMapper.selectListByAccountSetId(accountSetId)) {
            if (status != null && !Objects.equals(employee.getStatus(), status)) {
                continue;
            }
            FmsSalaryEmployeeRespVO vo = new FmsSalaryEmployeeRespVO();
            vo.setId(employee.getId());
            vo.setAuxiliaryItemId(employee.getAuxiliaryItemId());
            FmsAuxiliaryItemDO auxiliaryItem = auxiliaryItemMap.get(employee.getAuxiliaryItemId());
            vo.setEmployeeCode(auxiliaryItem == null ? null : auxiliaryItem.getCode());
            vo.setEmployeeName(auxiliaryItem == null ? null : auxiliaryItem.getName());
            vo.setBaseSalary(employee.getBaseSalary());
            vo.setSocialBase(employee.getSocialBase());
            vo.setFundBase(employee.getFundBase());
            vo.setSocialPersonalRate(employee.getSocialPersonalRate());
            vo.setSocialCompanyRate(employee.getSocialCompanyRate());
            vo.setFundPersonalRate(employee.getFundPersonalRate());
            vo.setFundCompanyRate(employee.getFundCompanyRate());
            vo.setEntryDate(employee.getEntryDate());
            vo.setLeaveDate(employee.getLeaveDate());
            vo.setStatus(employee.getStatus());
            vo.setRemark(employee.getRemark());
            result.add(vo);
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long saveEmployee(FmsSalaryEmployeeSaveReqVO reqVO, Long userId) {
        validateRate(reqVO.getSocialPersonalRate());
        validateRate(reqVO.getSocialCompanyRate());
        validateRate(reqVO.getFundPersonalRate());
        validateRate(reqVO.getFundCompanyRate());
        List<FmsAuxiliaryItemDO> auxiliaryItems = auxiliaryItemService.validateAuxiliaryItemList(
                reqVO.getAccountSetId(), Collections.singletonList(reqVO.getAuxiliaryItemId()));
        FmsAuxiliaryItemDO auxiliaryItem = CollUtil.getFirst(auxiliaryItems);
        if (auxiliaryItem == null
                || !Objects.equals(auxiliaryItem.getAuxiliaryTypeId(), getEmployeeAuxiliaryTypeId(reqVO.getAccountSetId(), userId))) {
            throw exception(SALARY_EMPLOYEE_AUX_TYPE_INVALID);
        }

        FmsSalaryEmployeeDO employee;
        if (reqVO.getId() == null) {
            FmsSalaryEmployeeDO exists = employeeMapper.selectByAccountSetIdAndAuxiliaryItemId(
                    reqVO.getAccountSetId(), reqVO.getAuxiliaryItemId());
            if (exists != null) {
                throw exception(SALARY_EMPLOYEE_DUPLICATE);
            }
            employee = new FmsSalaryEmployeeDO();
            employee.setAccountSetId(reqVO.getAccountSetId());
            employee.setAuxiliaryItemId(reqVO.getAuxiliaryItemId());
        } else {
            employee = validateEmployee(reqVO.getAccountSetId(), reqVO.getId());
        }
        employee.setBaseSalary(ObjUtil.defaultIfNull(reqVO.getBaseSalary(), ZERO));
        employee.setSocialBase(ObjUtil.defaultIfNull(reqVO.getSocialBase(), employee.getBaseSalary()));
        employee.setFundBase(ObjUtil.defaultIfNull(reqVO.getFundBase(), employee.getBaseSalary()));
        employee.setSocialPersonalRate(ObjUtil.defaultIfNull(reqVO.getSocialPersonalRate(), ZERO));
        employee.setSocialCompanyRate(ObjUtil.defaultIfNull(reqVO.getSocialCompanyRate(), ZERO));
        employee.setFundPersonalRate(ObjUtil.defaultIfNull(reqVO.getFundPersonalRate(), ZERO));
        employee.setFundCompanyRate(ObjUtil.defaultIfNull(reqVO.getFundCompanyRate(), ZERO));
        employee.setEntryDate(reqVO.getEntryDate());
        employee.setLeaveDate(reqVO.getLeaveDate());
        employee.setStatus(reqVO.getLeaveDate() == null
                ? FmsSalaryEmployeeDO.STATUS_ACTIVE : FmsSalaryEmployeeDO.STATUS_LEFT);
        employee.setRemark(reqVO.getRemark());
        if (employee.getId() == null) {
            employeeMapper.insert(employee);
        } else {
            employeeMapper.updateById(employee);
        }
        return employee.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteEmployee(Long accountSetId, Long id, Long userId) {
        validateEmployee(accountSetId, id);
        employeeMapper.deleteById(id);
    }

    // ==================== 个税专项附加扣除 ====================

    @Override
    public List<FmsSalaryTaxDeductionRespVO> getDeductionList(Long accountSetId, Long employeeId, Long userId) {
        Map<Long, String> employeeNames = getEmployeeNameMap(accountSetId, userId);
        List<FmsSalaryTaxDeductionDO> list = employeeId != null
                ? deductionMapper.selectListByEmployeeId(employeeId)
                : deductionMapper.selectListByAccountSetId(accountSetId);
        return convertList(list, deduction -> {
            FmsSalaryTaxDeductionRespVO vo = new FmsSalaryTaxDeductionRespVO();
            vo.setId(deduction.getId());
            vo.setEmployeeId(deduction.getEmployeeId());
            vo.setEmployeeName(employeeNames.get(deduction.getEmployeeId()));
            vo.setStartPeriod(deduction.getStartPeriod());
            vo.setEndPeriod(deduction.getEndPeriod());
            vo.setChildEducation(deduction.getChildEducation());
            vo.setContinueEducation(deduction.getContinueEducation());
            vo.setHousingLoan(deduction.getHousingLoan());
            vo.setHousingRent(deduction.getHousingRent());
            vo.setElderCare(deduction.getElderCare());
            vo.setInfantCare(deduction.getInfantCare());
            vo.setOtherDeduction(deduction.getOtherDeduction());
            vo.setMonthlyTotal(monthlyDeductionTotal(deduction));
            return vo;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long saveDeduction(FmsSalaryTaxDeductionSaveReqVO reqVO, Long userId) {
        validateEmployee(reqVO.getAccountSetId(), reqVO.getEmployeeId());
        if (reqVO.getEndPeriod() != null && reqVO.getEndPeriod().compareTo(reqVO.getStartPeriod()) < 0) {
            throw exception(SALARY_DEDUCTION_PERIOD_INVALID);
        }
        FmsSalaryTaxDeductionDO deduction;
        if (reqVO.getId() == null) {
            deduction = new FmsSalaryTaxDeductionDO();
            deduction.setAccountSetId(reqVO.getAccountSetId());
            deduction.setEmployeeId(reqVO.getEmployeeId());
        } else {
            deduction = deductionMapper.selectById(reqVO.getId());
            if (deduction == null || !Objects.equals(deduction.getAccountSetId(), reqVO.getAccountSetId())) {
                throw exception(SALARY_DEDUCTION_NOT_EXISTS);
            }
        }
        deduction.setStartPeriod(reqVO.getStartPeriod());
        deduction.setEndPeriod(reqVO.getEndPeriod());
        deduction.setChildEducation(ObjUtil.defaultIfNull(reqVO.getChildEducation(), ZERO));
        deduction.setContinueEducation(ObjUtil.defaultIfNull(reqVO.getContinueEducation(), ZERO));
        deduction.setHousingLoan(ObjUtil.defaultIfNull(reqVO.getHousingLoan(), ZERO));
        deduction.setHousingRent(ObjUtil.defaultIfNull(reqVO.getHousingRent(), ZERO));
        deduction.setElderCare(ObjUtil.defaultIfNull(reqVO.getElderCare(), ZERO));
        deduction.setInfantCare(ObjUtil.defaultIfNull(reqVO.getInfantCare(), ZERO));
        deduction.setOtherDeduction(ObjUtil.defaultIfNull(reqVO.getOtherDeduction(), ZERO));
        if (deduction.getId() == null) {
            deductionMapper.insert(deduction);
        } else {
            deductionMapper.updateById(deduction);
        }
        return deduction.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteDeduction(Long accountSetId, Long id, Long userId) {
        FmsSalaryTaxDeductionDO deduction = deductionMapper.selectById(id);
        if (deduction == null || !Objects.equals(deduction.getAccountSetId(), accountSetId)) {
            throw exception(SALARY_DEDUCTION_NOT_EXISTS);
        }
        deductionMapper.deleteById(id);
    }

    // ==================== 月度工资核算 ====================

    @Override
    public FmsSalarySheetRespVO getSheet(Long accountSetId, String period, Long userId) {
        parsePeriod(period);
        FmsSalarySheetDO sheet = sheetMapper.selectByAccountSetIdAndPeriod(accountSetId, period);
        FmsSalarySheetRespVO vo = new FmsSalarySheetRespVO();
        vo.setItems(getItemList(accountSetId, userId));
        if (sheet == null) {
            vo.setPeriod(period);
            vo.setStatus(FmsSalarySheetDO.STATUS_DRAFT);
            vo.setTotalGross(ZERO);
            vo.setTotalDeduction(ZERO);
            vo.setTotalNet(ZERO);
            vo.setEmployeeItems(Collections.emptyList());
            return vo;
        }
        vo.setId(sheet.getId());
        vo.setPeriod(sheet.getPeriod());
        vo.setStatus(sheet.getStatus());
        vo.setVoucherId(sheet.getVoucherId());
        vo.setVoucherNo(getVoucherNo(accountSetId, sheet.getVoucherId(), userId));
        vo.setPayVoucherId(sheet.getPayVoucherId());
        vo.setPayVoucherNo(getVoucherNo(accountSetId, sheet.getPayVoucherId(), userId));
        vo.setTotalGross(sheet.getTotalGross());
        vo.setTotalDeduction(sheet.getTotalDeduction());
        vo.setTotalNet(sheet.getTotalNet());
        vo.setEmployeeItems(convertSheetItems(accountSetId, sheetItemMapper.selectListBySheetId(sheet.getId()), userId));
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long calcSheet(FmsSalaryCalcReqVO reqVO, Long userId) {
        YearMonth period = parsePeriod(reqVO.getPeriod());
        Long accountSetId = reqVO.getAccountSetId();
        FmsSalarySheetDO existsSheet = sheetMapper.selectByAccountSetIdAndPeriod(accountSetId, reqVO.getPeriod());
        if (existsSheet != null && Objects.equals(existsSheet.getStatus(), FmsSalarySheetDO.STATUS_VOUCHER_GENERATED)) {
            throw exception(SALARY_SHEET_VOUCHER_GENERATED, reqVO.getPeriod());
        }

        List<FmsSalaryItemDO> items = itemMapper.selectListByAccountSetId(accountSetId);
        List<FmsSalaryEmployeeDO> employees = getActiveEmployees(accountSetId, period);
        if (employees.isEmpty()) {
            throw exception(SALARY_SHEET_NO_EMPLOYEE);
        }
        Map<Long, List<FmsSalaryCalcReqVO.ItemValue>> manualValues = new HashMap<>();
        if (reqVO.getEmployeeItems() != null) {
            for (FmsSalaryCalcReqVO.EmployeeItem employeeItem : reqVO.getEmployeeItems()) {
                manualValues.put(employeeItem.getEmployeeId(),
                        ObjUtil.defaultIfNull(employeeItem.getItems(), Collections.emptyList()));
            }
        }

        // 账套里本年度、本月之前的工资表明细，用于累计预扣法滚算
        String year = reqVO.getPeriod().substring(0, 4);
        List<FmsSalarySheetDO> priorSheets = sheetMapper.selectListByAccountSetIdAndYearBefore(
                accountSetId, year, reqVO.getPeriod());
        Map<Long, List<FmsSalarySheetItemDO>> priorItemsByEmployee = groupPriorItemsByEmployee(priorSheets);
        int monthOfYear = period.getMonthValue();

        if (existsSheet == null) {
            existsSheet = new FmsSalarySheetDO();
            existsSheet.setAccountSetId(accountSetId);
            existsSheet.setPeriod(reqVO.getPeriod());
        }
        existsSheet.setStatus(FmsSalarySheetDO.STATUS_CALCULATED);
        if (existsSheet.getId() == null) {
            sheetMapper.insert(existsSheet);
        } else {
            sheetItemMapper.deleteBySheetId(existsSheet.getId());
        }
        Long sheetId = existsSheet.getId();

        BigDecimal totalGross = ZERO;
        BigDecimal totalDeduction = ZERO;
        BigDecimal totalNet = ZERO;
        for (FmsSalaryEmployeeDO employee : employees) {
            List<FmsSalaryCalcReqVO.ItemValue> values = manualValues.getOrDefault(employee.getId(), Collections.emptyList());
            Map<Long, BigDecimal> itemAmounts = new HashMap<>();
            BigDecimal gross = ZERO;
            for (FmsSalaryItemDO item : items) {
                if (!Objects.equals(item.getCalcType(), FmsSalaryItemDO.CALC_TYPE_MANUAL)
                        || !Objects.equals(item.getCategory(), FmsSalaryItemDO.CATEGORY_GROSS)) {
                    continue;
                }
                BigDecimal amount = findValue(values, item.getId());
                itemAmounts.put(item.getId(), amount);
                gross = gross.add(amount);
            }
            // 计税基数：应发项里 taxable=true 的部分（手工录入项）
            BigDecimal taxableGross = ZERO;
            for (FmsSalaryItemDO item : items) {
                if (Objects.equals(item.getCategory(), FmsSalaryItemDO.CATEGORY_GROSS)
                        && Boolean.TRUE.equals(item.getTaxable())
                        && Objects.equals(item.getCalcType(), FmsSalaryItemDO.CALC_TYPE_MANUAL)) {
                    taxableGross = taxableGross.add(itemAmounts.getOrDefault(item.getId(), ZERO));
                }
            }

            BigDecimal socialPersonal = FmsSalaryCalculator.percentOf(
                    ObjUtil.defaultIfNull(employee.getSocialBase(), ZERO), employee.getSocialPersonalRate());
            BigDecimal socialCompany = FmsSalaryCalculator.percentOf(
                    ObjUtil.defaultIfNull(employee.getSocialBase(), ZERO), employee.getSocialCompanyRate());
            BigDecimal fundPersonal = FmsSalaryCalculator.percentOf(
                    ObjUtil.defaultIfNull(employee.getFundBase(), ZERO), employee.getFundPersonalRate());
            BigDecimal fundCompany = FmsSalaryCalculator.percentOf(
                    ObjUtil.defaultIfNull(employee.getFundBase(), ZERO), employee.getFundCompanyRate());

            BigDecimal taxableIncome = taxableGross.subtract(socialPersonal).subtract(fundPersonal);

            List<FmsSalarySheetItemDO> priorItems = priorItemsByEmployee.getOrDefault(employee.getId(), Collections.emptyList());
            BigDecimal priorCumulativeIncome = ZERO;
            BigDecimal priorCumulativeTaxPaid = ZERO;
            for (FmsSalarySheetItemDO priorItem : priorItems) {
                priorCumulativeIncome = nvl(priorItem.getCumulativeIncome());
                priorCumulativeTaxPaid = nvl(priorItem.getCumulativeTaxPaid()).add(nvl(priorItem.getTaxAmount()));
            }
            BigDecimal cumulativeIncome = priorCumulativeIncome.add(taxableIncome.max(ZERO));
            BigDecimal cumulativeDeduction = FmsSalaryCalculator.MONTHLY_DEDUCTION
                    .multiply(BigDecimal.valueOf(monthOfYear));
            BigDecimal cumulativeAdditionalDeduction = getCumulativeAdditionalDeduction(
                    employee.getId(), reqVO.getPeriod(), monthOfYear);
            BigDecimal priorCumulativeSpecial = ZERO;
            for (FmsSalarySheetItemDO priorItem : priorItems) {
                priorCumulativeSpecial = nvl(priorItem.getCumulativeSpecialDeduction());
            }
            BigDecimal cumulativeSpecialDeduction = priorCumulativeSpecial.add(socialPersonal).add(fundPersonal);

            FmsSalaryCalculator.CumulativeTaxResult taxResult = FmsSalaryCalculator.calcCumulativeTax(
                    cumulativeIncome, cumulativeDeduction, cumulativeSpecialDeduction,
                    cumulativeAdditionalDeduction, ZERO, priorCumulativeTaxPaid);

            BigDecimal taxAmount = taxResult.taxAmount;

            BigDecimal deductionItemsTotal = ZERO;
            for (FmsSalaryItemDO item : items) {
                if (Objects.equals(item.getCategory(), FmsSalaryItemDO.CATEGORY_DEDUCTION)
                        && Objects.equals(item.getCalcType(), FmsSalaryItemDO.CALC_TYPE_MANUAL)) {
                    BigDecimal amount = findValue(values, item.getId());
                    itemAmounts.put(item.getId(), amount);
                    deductionItemsTotal = deductionItemsTotal.add(amount);
                }
            }
            BigDecimal deductionTotal = socialPersonal.add(fundPersonal).add(taxAmount).add(deductionItemsTotal);
            BigDecimal netSalary = gross.subtract(deductionTotal);

            FmsSalarySheetItemDO sheetItem = new FmsSalarySheetItemDO();
            sheetItem.setSheetId(sheetId);
            sheetItem.setEmployeeId(employee.getId());
            sheetItem.setGrossSalary(gross);
            sheetItem.setSocialPersonal(socialPersonal);
            sheetItem.setSocialCompany(socialCompany);
            sheetItem.setFundPersonal(fundPersonal);
            sheetItem.setFundCompany(fundCompany);
            sheetItem.setTaxableIncome(taxableIncome);
            sheetItem.setCumulativeIncome(cumulativeIncome);
            sheetItem.setCumulativeDeduction(cumulativeDeduction);
            sheetItem.setCumulativeSpecialDeduction(cumulativeSpecialDeduction);
            sheetItem.setCumulativeAdditionalDeduction(cumulativeAdditionalDeduction);
            sheetItem.setCumulativeTaxableIncome(taxResult.cumulativeTaxableIncome);
            sheetItem.setCumulativeTaxPayable(taxResult.cumulativeTaxPayable);
            sheetItem.setCumulativeTaxPaid(priorCumulativeTaxPaid);
            sheetItem.setTaxAmount(taxAmount);
            sheetItem.setDeductionTotal(deductionTotal);
            sheetItem.setNetSalary(netSalary);
            List<FmsSalarySheetItemRespVO.ItemValue> snapshot = new ArrayList<>();
            for (FmsSalaryItemDO item : items) {
                if (Objects.equals(item.getCalcType(), FmsSalaryItemDO.CALC_TYPE_MANUAL)) {
                    FmsSalarySheetItemRespVO.ItemValue v = new FmsSalarySheetItemRespVO.ItemValue();
                    v.setItemId(item.getId());
                    v.setItemCode(item.getCode());
                    v.setAmount(itemAmounts.getOrDefault(item.getId(), ZERO));
                    snapshot.add(v);
                }
            }
            sheetItem.setItemValues(JsonUtils.toJsonString(snapshot));
            sheetItemMapper.insert(sheetItem);

            totalGross = totalGross.add(gross);
            totalDeduction = totalDeduction.add(deductionTotal);
            totalNet = totalNet.add(netSalary);
        }

        existsSheet.setTotalGross(totalGross);
        existsSheet.setTotalDeduction(totalDeduction);
        existsSheet.setTotalNet(totalNet);
        sheetMapper.updateById(existsSheet);
        return sheetId;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long generateVoucher(Long accountSetId, String period, Long userId) {
        parsePeriod(period);
        FmsSalarySheetDO sheet = sheetMapper.selectByAccountSetIdAndPeriod(accountSetId, period);
        if (sheet == null || Objects.equals(sheet.getStatus(), FmsSalarySheetDO.STATUS_DRAFT)) {
            throw exception(SALARY_SHEET_NOT_CALCULATED, period);
        }
        if (Objects.equals(sheet.getStatus(), FmsSalarySheetDO.STATUS_VOUCHER_GENERATED)) {
            throw exception(SALARY_SHEET_VOUCHER_GENERATED, period);
        }

        Map<Long, FmsSalaryItemDO> itemMap = convertMap(itemMapper.selectListByAccountSetId(accountSetId), FmsSalaryItemDO::getId);
        Map<Long, FmsSalaryEmployeeDO> employeeMap = convertMap(employeeMapper.selectListByAccountSetId(accountSetId),
                FmsSalaryEmployeeDO::getId);
        Map<Long, FmsAuxiliaryItemDO> auxiliaryItemMap = convertMap(
                auxiliaryItemService.getAuxiliaryItemListByAccountSetId(accountSetId, userId), FmsAuxiliaryItemDO::getId);
        Long employeeAuxTypeId = getEmployeeAuxiliaryTypeId(accountSetId, userId);
        FmsSubjectDO payableSubject = findSubjectByCode(accountSetId, SUBJECT_CODE_SALARY_PAYABLE, userId);

        List<FmsSalarySheetItemDO> sheetItems = sheetItemMapper.selectListBySheetId(sheet.getId());
        Map<Long, BigDecimal> expenseByItem = new HashMap<>();
        BigDecimal totalPayableCredit = ZERO;
        for (FmsSalarySheetItemDO sheetItem : sheetItems) {
            // 应发项：按工资项目科目分摊（手工录入项按明细快照累加，系统项目没有应发系统计算项）
            List<FmsSalarySheetItemRespVO.ItemValue> values = JsonUtils.parseArray(
                    sheetItem.getItemValues(), FmsSalarySheetItemRespVO.ItemValue.class);
            for (FmsSalarySheetItemRespVO.ItemValue value : values) {
                FmsSalaryItemDO item = itemMap.get(value.getItemId());
                if (item == null || !Objects.equals(item.getCategory(), FmsSalaryItemDO.CATEGORY_GROSS)) {
                    continue;
                }
                if (item.getSubjectId() == null) {
                    throw exception(SALARY_EXPENSE_SUBJECT_MISSING, item.getName());
                }
                expenseByItem.merge(item.getSubjectId(), value.getAmount(), BigDecimal::add);
            }
            totalPayableCredit = totalPayableCredit.add(sheetItem.getNetSalary())
                    .add(sheetItem.getSocialPersonal())
                    .add(sheetItem.getFundPersonal())
                    .add(sheetItem.getTaxAmount());
            // 社保公积金单位部分：计入费用，同时计入应付（走“应付社保/公积金”，这里简化统一贷记应付职工薪酬）
            totalPayableCredit = totalPayableCredit.add(sheetItem.getSocialCompany()).add(sheetItem.getFundCompany());
        }
        // 单位承担的社保公积金本身也是一笔费用：按第一个有科目的应发项科目归集（简化处理，无单独配置时提示）
        BigDecimal companyBurden = ZERO;
        for (FmsSalarySheetItemDO sheetItem : sheetItems) {
            companyBurden = companyBurden.add(sheetItem.getSocialCompany()).add(sheetItem.getFundCompany());
        }
        if (companyBurden.signum() > 0) {
            Long fallbackSubjectId = CollUtil.getFirst(expenseByItem.keySet());
            if (fallbackSubjectId == null) {
                throw exception(SALARY_EXPENSE_SUBJECT_MISSING, "社保公积金单位部分");
            }
            expenseByItem.merge(fallbackSubjectId, companyBurden, BigDecimal::add);
        }

        List<FmsVoucherEntrySaveReqVO> entries = new ArrayList<>();
        for (Map.Entry<Long, BigDecimal> entry : expenseByItem.entrySet()) {
            if (entry.getValue().signum() == 0) {
                continue;
            }
            entries.add(entry("计提" + period + "工资", entry.getKey(), entry.getValue(), ZERO));
        }
        // 应付职工薪酬：按每个员工挂职员辅助核算，一人一条贷方分录
        for (FmsSalarySheetItemDO sheetItem : sheetItems) {
            BigDecimal payable = sheetItem.getNetSalary().add(sheetItem.getSocialPersonal())
                    .add(sheetItem.getFundPersonal()).add(sheetItem.getTaxAmount())
                    .add(sheetItem.getSocialCompany()).add(sheetItem.getFundCompany());
            if (payable.signum() == 0) {
                continue;
            }
            boolean payableNeedsEmployeeAux = payableSubject.getAuxiliaryTypeIds() != null
                    && employeeAuxTypeId != null && payableSubject.getAuxiliaryTypeIds().contains(employeeAuxTypeId);
            FmsSalaryEmployeeDO employee = employeeMap.get(sheetItem.getEmployeeId());
            FmsAuxiliaryItemDO auxiliaryItem = employee == null ? null : auxiliaryItemMap.get(employee.getAuxiliaryItemId());
            FmsVoucherEntrySaveReqVO creditEntry = entry("计提" + period + "工资-"
                    + (auxiliaryItem == null ? "" : auxiliaryItem.getName()), payableSubject.getId(), ZERO, payable);
            if (payableNeedsEmployeeAux && auxiliaryItem != null) {
                FmsVoucherEntrySaveReqVO.AuxiliaryItem aux = new FmsVoucherEntrySaveReqVO.AuxiliaryItem();
                aux.setTypeId(employeeAuxTypeId);
                aux.setItemId(auxiliaryItem.getId());
                creditEntry.setAuxiliaries(Collections.singletonList(aux));
            }
            entries.add(creditEntry);
        }

        Long voucherId = createVoucher(accountSetId, YearMonth.parse(period).atEndOfMonth().atStartOfDay(), entries, userId);
        sheet.setVoucherId(voucherId);
        sheet.setStatus(FmsSalarySheetDO.STATUS_VOUCHER_GENERATED);
        sheetMapper.updateById(sheet);
        return voucherId;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void revokeVoucher(Long accountSetId, String period, Long userId) {
        parsePeriod(period);
        FmsSalarySheetDO sheet = sheetMapper.selectByAccountSetIdAndPeriod(accountSetId, period);
        if (sheet == null || sheet.getVoucherId() == null) {
            throw exception(SALARY_SHEET_VOUCHER_NOT_GENERATED, period);
        }
        if (sheet.getPayVoucherId() != null) {
            throw exception(SALARY_SHEET_ALREADY_PAID, period);
        }
        deleteVoucherIfExists(accountSetId, sheet.getVoucherId(), userId);
        // 彻底物理删除本次撤销前遗留的工资表明细软删除记录（如果有），避免下次重新核算时
        // deleteBySheetId 的逻辑删除 UPDATE 撞上历史的软删除记录，触发唯一索引
        // (sheet_id, employee_id, deleted, tenant_id) 冲突报 500（真机测试发现，2026-11-30）。
        sheetItemMapper.purgeDeletedBySheetId(sheet.getId());
        sheet.setVoucherId(null);
        sheet.setStatus(FmsSalarySheetDO.STATUS_CALCULATED);
        sheetMapper.updateById(sheet);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long payVoucher(Long accountSetId, String period, Long paySubjectId, Long userId) {
        parsePeriod(period);
        FmsSalarySheetDO sheet = sheetMapper.selectByAccountSetIdAndPeriod(accountSetId, period);
        if (sheet == null || sheet.getVoucherId() == null) {
            throw exception(SALARY_SHEET_NOT_GENERATED_FOR_PAY, period);
        }
        if (sheet.getPayVoucherId() != null) {
            throw exception(SALARY_SHEET_ALREADY_PAID, period);
        }
        FmsSubjectDO payableSubject = findSubjectByCode(accountSetId, SUBJECT_CODE_SALARY_PAYABLE, userId);

        List<FmsSalarySheetItemDO> sheetItems = sheetItemMapper.selectListBySheetId(sheet.getId());
        BigDecimal totalPay = ZERO;
        for (FmsSalarySheetItemDO sheetItem : sheetItems) {
            totalPay = totalPay.add(sheetItem.getNetSalary()).add(sheetItem.getSocialPersonal())
                    .add(sheetItem.getFundPersonal()).add(sheetItem.getTaxAmount())
                    .add(sheetItem.getSocialCompany()).add(sheetItem.getFundCompany());
        }
        List<FmsVoucherEntrySaveReqVO> entries = new ArrayList<>();
        entries.add(entry("发放" + period + "工资", payableSubject.getId(), totalPay, ZERO));
        entries.add(entry("发放" + period + "工资", paySubjectId, ZERO, totalPay));

        Long voucherId = createVoucher(accountSetId, YearMonth.parse(period).atEndOfMonth().atStartOfDay(), entries, userId);
        sheet.setPayVoucherId(voucherId);
        sheetMapper.updateById(sheet);
        return voucherId;
    }

    // ==================== 工具方法 ====================

    private static BigDecimal findValue(List<FmsSalaryCalcReqVO.ItemValue> values, Long itemId) {
        for (FmsSalaryCalcReqVO.ItemValue value : values) {
            if (Objects.equals(value.getItemId(), itemId)) {
                return ObjUtil.defaultIfNull(value.getAmount(), ZERO);
            }
        }
        return ZERO;
    }

    private static BigDecimal nvl(BigDecimal value) {
        return value == null ? ZERO : value;
    }

    private List<FmsSalaryEmployeeDO> getActiveEmployees(Long accountSetId, YearMonth period) {
        List<FmsSalaryEmployeeDO> result = new ArrayList<>();
        for (FmsSalaryEmployeeDO employee : employeeMapper.selectListByAccountSetId(accountSetId)) {
            if (employee.getEntryDate() != null && YearMonth.from(employee.getEntryDate()).isAfter(period)) {
                continue;
            }
            if (employee.getLeaveDate() != null && YearMonth.from(employee.getLeaveDate()).isBefore(period)) {
                continue;
            }
            result.add(employee);
        }
        return result;
    }

    private Map<Long, List<FmsSalarySheetItemDO>> groupPriorItemsByEmployee(List<FmsSalarySheetDO> priorSheets) {
        Map<Long, List<FmsSalarySheetItemDO>> result = new HashMap<>();
        if (priorSheets.isEmpty()) {
            return result;
        }
        List<Long> sheetIds = convertList(priorSheets, FmsSalarySheetDO::getId);
        for (FmsSalarySheetItemDO item : sheetItemMapper.selectListBySheetIds(sheetIds)) {
            result.computeIfAbsent(item.getEmployeeId(), key -> new ArrayList<>()).add(item);
        }
        return result;
    }

    private BigDecimal getCumulativeAdditionalDeduction(Long employeeId, String period, int monthOfYear) {
        BigDecimal monthlyTotal = ZERO;
        for (FmsSalaryTaxDeductionDO deduction : deductionMapper.selectListByEmployeeId(employeeId)) {
            if (deduction.getStartPeriod().compareTo(period) > 0) {
                continue;
            }
            if (deduction.getEndPeriod() != null && deduction.getEndPeriod().compareTo(period) < 0) {
                continue;
            }
            monthlyTotal = monthlyTotal.add(monthlyDeductionTotal(deduction));
        }
        return monthlyTotal.multiply(BigDecimal.valueOf(monthOfYear));
    }

    private static BigDecimal monthlyDeductionTotal(FmsSalaryTaxDeductionDO deduction) {
        return nvl(deduction.getChildEducation()).add(nvl(deduction.getContinueEducation()))
                .add(nvl(deduction.getHousingLoan())).add(nvl(deduction.getHousingRent()))
                .add(nvl(deduction.getElderCare())).add(nvl(deduction.getInfantCare()))
                .add(nvl(deduction.getOtherDeduction()));
    }

    private List<FmsSalarySheetItemRespVO> convertSheetItems(Long accountSetId, List<FmsSalarySheetItemDO> sheetItems,
            Long userId) {
        Map<Long, String> employeeCodes = new HashMap<>();
        Map<Long, String> employeeNames = getEmployeeNameMap(accountSetId, userId);
        Map<Long, FmsSalaryEmployeeDO> employeeMap = convertMap(employeeMapper.selectListByAccountSetId(accountSetId),
                FmsSalaryEmployeeDO::getId);
        Map<Long, FmsAuxiliaryItemDO> auxiliaryItemMap = convertMap(
                auxiliaryItemService.getAuxiliaryItemListByAccountSetId(accountSetId, userId), FmsAuxiliaryItemDO::getId);
        for (FmsSalaryEmployeeDO employee : employeeMap.values()) {
            FmsAuxiliaryItemDO auxiliaryItem = auxiliaryItemMap.get(employee.getAuxiliaryItemId());
            employeeCodes.put(employee.getId(), auxiliaryItem == null ? null : auxiliaryItem.getCode());
        }
        return convertList(sheetItems, sheetItem -> {
            FmsSalarySheetItemRespVO vo = new FmsSalarySheetItemRespVO();
            vo.setEmployeeId(sheetItem.getEmployeeId());
            vo.setEmployeeCode(employeeCodes.get(sheetItem.getEmployeeId()));
            vo.setEmployeeName(employeeNames.get(sheetItem.getEmployeeId()));
            vo.setGrossSalary(sheetItem.getGrossSalary());
            vo.setSocialPersonal(sheetItem.getSocialPersonal());
            vo.setSocialCompany(sheetItem.getSocialCompany());
            vo.setFundPersonal(sheetItem.getFundPersonal());
            vo.setFundCompany(sheetItem.getFundCompany());
            vo.setTaxableIncome(sheetItem.getTaxableIncome());
            vo.setCumulativeIncome(sheetItem.getCumulativeIncome());
            vo.setCumulativeDeduction(sheetItem.getCumulativeDeduction());
            vo.setCumulativeSpecialDeduction(sheetItem.getCumulativeSpecialDeduction());
            vo.setCumulativeAdditionalDeduction(sheetItem.getCumulativeAdditionalDeduction());
            vo.setCumulativeTaxableIncome(sheetItem.getCumulativeTaxableIncome());
            vo.setCumulativeTaxPayable(sheetItem.getCumulativeTaxPayable());
            vo.setCumulativeTaxPaid(sheetItem.getCumulativeTaxPaid());
            vo.setTaxAmount(sheetItem.getTaxAmount());
            vo.setDeductionTotal(sheetItem.getDeductionTotal());
            vo.setNetSalary(sheetItem.getNetSalary());
            vo.setItemValues(JsonUtils.parseArray(sheetItem.getItemValues(), FmsSalarySheetItemRespVO.ItemValue.class));
            return vo;
        });
    }

    private Map<Long, String> getEmployeeNameMap(Long accountSetId, Long userId) {
        Map<Long, FmsAuxiliaryItemDO> auxiliaryItemMap = convertMap(
                auxiliaryItemService.getAuxiliaryItemListByAccountSetId(accountSetId, userId), FmsAuxiliaryItemDO::getId);
        Map<Long, String> result = new HashMap<>();
        for (FmsSalaryEmployeeDO employee : employeeMapper.selectListByAccountSetId(accountSetId)) {
            FmsAuxiliaryItemDO auxiliaryItem = auxiliaryItemMap.get(employee.getAuxiliaryItemId());
            result.put(employee.getId(), auxiliaryItem == null ? null : auxiliaryItem.getName());
        }
        return result;
    }

    @Resource
    private cn.iocoder.yudao.module.fms.service.config.FmsAuxiliaryTypeService auxiliaryTypeService;

    /**
     * 获得账套里“职员”类的辅助核算类别编号（用于往凭证分录挂辅助核算）
     */
    private Long getEmployeeAuxiliaryTypeId(Long accountSetId, Long userId) {
        for (cn.iocoder.yudao.module.fms.dal.dataobject.config.FmsAuxiliaryTypeDO type
                : auxiliaryTypeService.getAuxiliaryTypeList(accountSetId, userId)) {
            if (Objects.equals(type.getType(), FmsAuxiliaryTypeEnum.EMPLOYEE.getType())) {
                return type.getId();
            }
        }
        return null;
    }

    private Map<Long, FmsSubjectDO> getSubjectMap(Long accountSetId, Long userId) {
        return convertMap(subjectService.getSubjectList(accountSetId, null, userId), FmsSubjectDO::getId);
    }

    private FmsSubjectDO findSubjectByCode(Long accountSetId, String code, Long userId) {
        for (FmsSubjectDO subject : subjectService.getSubjectList(accountSetId, null, userId)) {
            if (code.equals(subject.getCode())) {
                return subject;
            }
        }
        throw exception(SALARY_PAYABLE_SUBJECT_MISSING);
    }

    private static String subjectLabel(FmsSubjectDO subject) {
        return subject == null ? "" : subject.getCode() + " " + subject.getName();
    }

    private static FmsVoucherEntrySaveReqVO entry(String digest, Long subjectId, BigDecimal debit, BigDecimal credit) {
        FmsVoucherEntrySaveReqVO entryVO = new FmsVoucherEntrySaveReqVO();
        entryVO.setDigest(digest);
        entryVO.setSubjectId(subjectId);
        entryVO.setDebitAmount(debit);
        entryVO.setCreditAmount(credit);
        entryVO.setAuxiliaries(new ArrayList<>());
        return entryVO;
    }

    private Long createVoucher(Long accountSetId, LocalDateTime voucherTime, List<FmsVoucherEntrySaveReqVO> entries,
            Long userId) {
        List<FmsVoucherWordDO> words = voucherWordService.getVoucherWordList(accountSetId);
        FmsVoucherWordDO word = CollUtil.findOne(words, w -> Boolean.TRUE.equals(w.getDefaultStatus()));
        Long wordId = word != null ? word.getId() : CollUtil.getFirst(words).getId();
        FmsVoucherSaveReqVO reqVO = new FmsVoucherSaveReqVO();
        reqVO.setAccountSetId(accountSetId);
        reqVO.setVoucherWordId(wordId);
        reqVO.setVoucherTime(voucherTime);
        reqVO.setVoucherNumber(voucherService.getNextVoucherNumber(accountSetId, wordId, voucherTime, userId));
        reqVO.setAttachmentCount(0);
        reqVO.setEntries(entries);
        return voucherService.createVoucher(reqVO, userId);
    }

    private void deleteVoucherIfExists(Long accountSetId, Long voucherId, Long userId) {
        if (voucherId == null) {
            return;
        }
        try {
            voucherService.deleteVoucherList(accountSetId, Collections.singletonList(voucherId), userId);
        } catch (ServiceException e) {
            if (!Objects.equals(e.getCode(), VOUCHER_NOT_EXISTS.getCode())) {
                throw e;
            }
        }
    }

    private String getVoucherNo(Long accountSetId, Long voucherId, Long userId) {
        if (voucherId == null) {
            return null;
        }
        try {
            FmsVoucherDO voucher = voucherService.getVoucher(accountSetId, voucherId, userId);
            if (voucher == null) {
                return null;
            }
            Map<Long, FmsVoucherWordDO> words = convertMap(voucherWordService.getVoucherWordList(accountSetId),
                    FmsVoucherWordDO::getId);
            FmsVoucherWordDO word = words.get(voucher.getVoucherWordId());
            return (word == null ? "" : word.getName() + "-") + voucher.getVoucherNumber();
        } catch (ServiceException e) {
            return null;
        }
    }

    private static void validateRate(BigDecimal rate) {
        if (rate != null && (rate.signum() < 0 || rate.compareTo(BigDecimal.valueOf(100)) > 0)) {
            throw exception(SALARY_EMPLOYEE_RATE_INVALID);
        }
    }

    private FmsSalaryItemDO validateItem(Long accountSetId, Long id) {
        FmsSalaryItemDO item = id == null ? null : itemMapper.selectById(id);
        if (item == null || !Objects.equals(item.getAccountSetId(), accountSetId)) {
            throw exception(SALARY_ITEM_NOT_EXISTS);
        }
        return item;
    }

    private FmsSalaryEmployeeDO validateEmployee(Long accountSetId, Long id) {
        FmsSalaryEmployeeDO employee = id == null ? null : employeeMapper.selectById(id);
        if (employee == null || !Objects.equals(employee.getAccountSetId(), accountSetId)) {
            throw exception(SALARY_EMPLOYEE_NOT_EXISTS);
        }
        return employee;
    }

    private static YearMonth parsePeriod(String period) {
        try {
            return YearMonth.parse(period);
        } catch (DateTimeParseException | NullPointerException e) {
            throw exception(SALARY_SHEET_PERIOD_INVALID);
        }
    }

}
