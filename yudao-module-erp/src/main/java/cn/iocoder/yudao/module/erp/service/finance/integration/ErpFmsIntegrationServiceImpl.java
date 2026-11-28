package cn.iocoder.yudao.module.erp.service.finance.integration;

import java.math.BigDecimal;
import cn.iocoder.yudao.module.fms.controller.admin.config.vo.auxiliaryitem.FmsAuxiliaryItemSaveReqVO;
import cn.iocoder.yudao.module.fms.controller.admin.voucher.vo.FmsVoucherSaveReqVO;
import cn.iocoder.yudao.module.fms.controller.admin.voucher.vo.FmsVoucherEntrySaveReqVO;
import cn.iocoder.yudao.module.fms.dal.dataobject.config.FmsAuxiliaryItemDO;
import cn.iocoder.yudao.module.fms.dal.dataobject.config.FmsSubjectDO;
import cn.iocoder.yudao.module.fms.dal.dataobject.config.FmsVoucherWordDO;
import cn.iocoder.yudao.module.fms.dal.dataobject.voucher.FmsVoucherDO;
import cn.iocoder.yudao.module.fms.dal.mysql.config.FmsAuxiliaryItemMapper;
import cn.iocoder.yudao.module.fms.dal.mysql.config.FmsSubjectMapper;
import cn.iocoder.yudao.module.fms.enums.config.FmsAuxiliaryTypeEnum;
import cn.iocoder.yudao.module.fms.service.config.FmsAuxiliaryItemService;
import cn.iocoder.yudao.module.fms.service.config.FmsFinanceParameterService;
import cn.iocoder.yudao.module.fms.service.config.FmsVoucherWordService;
import cn.iocoder.yudao.module.fms.service.voucher.FmsVoucherService;
import jakarta.annotation.Resource;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import java.util.Map;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.fms.enums.ErrorCodeConstants.ERP_INTEGRATION_DEFAULT_ACCOUNT_SET_NOT_CONFIGURED;
import static cn.iocoder.yudao.module.fms.enums.ErrorCodeConstants.ERP_INTEGRATION_SUBJECT_CODE_MISSING;
import static cn.iocoder.yudao.module.fms.enums.ErrorCodeConstants.ERP_INTEGRATION_VOUCHER_WORD_MISSING;

/**
 * ERP-FMS 财务联动 公共方法 实现类
 *
 * @author 芋道源码
 */
@Service
public class ErpFmsIntegrationServiceImpl implements ErpFmsIntegrationService {

    /**
     * 供应商类辅助核算项目编码前缀：ERP_S + 供应商编号，保证确定性、天然防重
     */
    private static final String SUPPLIER_AUX_CODE_PREFIX = "ERP_S";
    /**
     * 客户类辅助核算项目编码前缀：ERP_C + 客户编号
     */
    private static final String CUSTOMER_AUX_CODE_PREFIX = "ERP_C";
    /**
     * 产品（存货）类辅助核算项目编码前缀：ERP_P + 产品编号
     */
    private static final String PRODUCT_AUX_CODE_PREFIX = "ERP_P";

    @Resource
    private FmsFinanceParameterService financeParameterService;
    @Resource
    private FmsSubjectMapper subjectMapper;
    @Resource
    private FmsAuxiliaryItemMapper auxiliaryItemMapper;
    @Resource
    private FmsAuxiliaryItemService auxiliaryItemService;
    @Resource
    private FmsVoucherWordService voucherWordService;
    @Resource
    private FmsVoucherService voucherService;

    @Override
    public boolean isAutoVoucherEnabled() {
        Long accountSetId = financeParameterService.getDefaultBusinessAccountSetId();
        if (accountSetId == null) {
            return false;
        }
        var financeParameter = financeParameterService.getFinanceParameter(accountSetId);
        return financeParameter != null && Boolean.TRUE.equals(financeParameter.getErpAutoVoucherEnabled());
    }

    @Override
    public Long getBusinessAccountSetId() {
        Long accountSetId = financeParameterService.getDefaultBusinessAccountSetId();
        if (accountSetId == null) {
            throw exception(ERP_INTEGRATION_DEFAULT_ACCOUNT_SET_NOT_CONFIGURED);
        }
        return accountSetId;
    }

    @Override
    public Long getBusinessAccountSetIdOrNull() {
        return financeParameterService.getDefaultBusinessAccountSetId();
    }

    @Override
    public FmsSubjectDO getSubjectByCode(Long accountSetId, String code, String nameForError) {
        FmsSubjectDO subject = subjectMapper.selectByAccountSetIdAndCode(accountSetId, code);
        if (subject == null) {
            throw exception(ERP_INTEGRATION_SUBJECT_CODE_MISSING, code, nameForError);
        }
        return subject;
    }

    @Override
    public FmsSubjectDO getSubjectById(Long accountSetId, Long subjectId) {
        return subjectMapper.selectByIdAndAccountSetId(subjectId, accountSetId);
    }

    @Override
    public Long getAuxiliaryTypeIdIfSubjectEnabled(Long accountSetId, List<Long> subjectAuxiliaryTypeIds,
            Integer auxiliaryTypeEnumType) {
        if (subjectAuxiliaryTypeIds == null || subjectAuxiliaryTypeIds.isEmpty()) {
            return null;
        }
        Long typeId = getAuxiliaryTypeId(accountSetId, auxiliaryTypeEnumType);
        return (typeId != null && subjectAuxiliaryTypeIds.contains(typeId)) ? typeId : null;
    }

    @Override
    public Long getOrCreateSupplierAuxiliaryItemId(Long accountSetId, Long supplierId, String supplierName, Long userId) {
        return getOrCreateAuxiliaryItemId(accountSetId, FmsAuxiliaryTypeEnum.SUPPLIER.getType(),
                SUPPLIER_AUX_CODE_PREFIX + supplierId, supplierName, userId);
    }

    @Override
    public Long getOrCreateCustomerAuxiliaryItemId(Long accountSetId, Long customerId, String customerName, Long userId) {
        return getOrCreateAuxiliaryItemId(accountSetId, FmsAuxiliaryTypeEnum.CUSTOMER.getType(),
                CUSTOMER_AUX_CODE_PREFIX + customerId, customerName, userId);
    }

    @Override
    public Long getOrCreateProductAuxiliaryItemId(Long accountSetId, Long productId, String productName, Long userId) {
        return getOrCreateAuxiliaryItemId(accountSetId, FmsAuxiliaryTypeEnum.INVENTORY.getType(),
                PRODUCT_AUX_CODE_PREFIX + productId, productName, userId);
    }

    /**
     * 获得或创建辅助核算项目：先查，查不到则插入；插入时若命中唯一索引冲突（并发下另一个线程抢先插入成功），
     * 转为查询已存在的记录直接复用。名称变化时同步更新（仅当 FMS 侧名称与上次同步的名称一致，即未被手动改动过）。
     */
    @Transactional(rollbackFor = Exception.class)
    protected Long getOrCreateAuxiliaryItemId(Long accountSetId, Integer auxiliaryType, String code, String name, Long userId) {
        FmsAuxiliaryItemDO existing = auxiliaryItemMapper.selectByTypeIdAndCode(accountSetId,
                getAuxiliaryTypeId(accountSetId, auxiliaryType), code);
        if (existing != null) {
            syncAuxiliaryItemNameIfUnchanged(existing, name);
            return existing.getId();
        }
        try {
            FmsAuxiliaryItemSaveReqVO createReqVO = new FmsAuxiliaryItemSaveReqVO();
            createReqVO.setAccountSetId(accountSetId);
            createReqVO.setAuxiliaryTypeId(getAuxiliaryTypeId(accountSetId, auxiliaryType));
            createReqVO.setCode(code);
            createReqVO.setName(name);
            createReqVO.setRemark("ERP 自动同步创建，请勿在此手动修改编码");
            return auxiliaryItemService.createAuxiliaryItem(createReqVO, userId);
        } catch (DuplicateKeyException e) {
            // 并发下另一个请求抢先创建成功，直接查出来复用，不产生重复记录
            FmsAuxiliaryItemDO winner = auxiliaryItemMapper.selectByTypeIdAndCode(accountSetId,
                    getAuxiliaryTypeId(accountSetId, auxiliaryType), code);
            if (winner == null) {
                throw e;
            }
            return winner.getId();
        }
    }

    /**
     * 名称同步：仅当 FMS 侧当前名称仍与上次 ERP 同步时写入的名称一致（即未被手动改动过）时，才同步覆盖为最新名称。
     *
     * 简化判断：由于 remark 固定写了同步标识，这里认为凡是 remark 仍保持同步标识的记录就是"未被手动改动过"
     * （用户若手动编辑过，大概率会顺手改掉这个说明文字或整条记录都已大改，不强求完全精确识别，
     * 优先避免覆盖用户手动维护的数据）。
     */
    private void syncAuxiliaryItemNameIfUnchanged(FmsAuxiliaryItemDO existing, String latestName) {
        if (java.util.Objects.equals(existing.getName(), latestName)) {
            return;
        }
        boolean looksUntouched = existing.getRemark() != null && existing.getRemark().contains("ERP 自动同步创建");
        if (!looksUntouched) {
            return;
        }
        FmsAuxiliaryItemSaveReqVO updateReqVO = new FmsAuxiliaryItemSaveReqVO();
        updateReqVO.setId(existing.getId());
        updateReqVO.setAccountSetId(existing.getAccountSetId());
        updateReqVO.setAuxiliaryTypeId(existing.getAuxiliaryTypeId());
        updateReqVO.setCode(existing.getCode());
        updateReqVO.setName(latestName);
        updateReqVO.setRemark(existing.getRemark());
        updateReqVO.setSpecification(existing.getSpecification());
        updateReqVO.setUnit(existing.getUnit());
        auxiliaryItemService.updateAuxiliaryItem(updateReqVO, cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils.getLoginUserId());
    }

    /**
     * 获得账套下"客户"或"供应商"辅助核算类别的编号
     *
     * FMS 账套初始化时会自动创建客户/供应商/职员等系统预置类别，正常情况下必定存在；
     * 这里按类型枚举值在账套的辅助核算类别列表里查找。
     */
    private Long getAuxiliaryTypeId(Long accountSetId, Integer auxiliaryType) {
        // 复用 FmsAuxiliaryItemService 已有的查询能力：先取该账套全部辅助核算项目，从中拿第一条即可得到 typeId，
        // 但更直接的方式是查 fms_auxiliary_type 表；此处通过辅助核算类别 Mapper 查询，避免引入新依赖。
        return auxiliaryTypeIdCache.computeIfAbsent(accountSetId + "_" + auxiliaryType,
                key -> resolveAuxiliaryTypeId(accountSetId, auxiliaryType));
    }

    private final java.util.Map<String, Long> auxiliaryTypeIdCache = new java.util.concurrent.ConcurrentHashMap<>();

    @Resource
    private cn.iocoder.yudao.module.fms.dal.mysql.config.FmsAuxiliaryTypeMapper auxiliaryTypeMapper;

    private Long resolveAuxiliaryTypeId(Long accountSetId, Integer auxiliaryType) {
        List<cn.iocoder.yudao.module.fms.dal.dataobject.config.FmsAuxiliaryTypeDO> types =
                auxiliaryTypeMapper.selectListByAccountSetId(accountSetId);
        return types.stream()
                .filter(type -> java.util.Objects.equals(type.getType(), auxiliaryType))
                .map(cn.iocoder.yudao.module.fms.dal.dataobject.config.FmsAuxiliaryTypeDO::getId)
                .findFirst()
                .orElse(null);
    }

    @Override
    public Long createVoucher(Long accountSetId, LocalDateTime voucherTime, List<EntryBO> entries, Long userId) {
        List<FmsVoucherWordDO> words = voucherWordService.getVoucherWordList(accountSetId);
        if (CollectionUtils.isEmpty(words)) {
            throw exception(ERP_INTEGRATION_VOUCHER_WORD_MISSING);
        }
        FmsVoucherWordDO word = words.stream().filter(w -> Boolean.TRUE.equals(w.getDefaultStatus()))
                .findFirst().orElse(words.get(0));

        List<FmsVoucherEntrySaveReqVO> voucherEntries = entries.stream().map(entry -> {
            FmsVoucherEntrySaveReqVO entryVO = new FmsVoucherEntrySaveReqVO();
            entryVO.setDigest(entry.getDigest());
            entryVO.setSubjectId(entry.getSubjectId());
            entryVO.setDebitAmount(entry.getDebitAmount());
            entryVO.setCreditAmount(entry.getCreditAmount());
            if (entry.getAuxiliaryTypeId() != null && entry.getAuxiliaryItemId() != null) {
                FmsVoucherEntrySaveReqVO.AuxiliaryItem aux = new FmsVoucherEntrySaveReqVO.AuxiliaryItem();
                aux.setTypeId(entry.getAuxiliaryTypeId());
                aux.setItemId(entry.getAuxiliaryItemId());
                entryVO.setAuxiliaries(List.of(aux));
            }
            return entryVO;
        }).collect(Collectors.toList());

        FmsVoucherSaveReqVO reqVO = new FmsVoucherSaveReqVO();
        reqVO.setAccountSetId(accountSetId);
        reqVO.setVoucherWordId(word.getId());
        reqVO.setVoucherTime(voucherTime);
        reqVO.setVoucherNumber(voucherService.getNextVoucherNumber(accountSetId, word.getId(), voucherTime, userId));
        reqVO.setAttachmentCount(0);
        reqVO.setEntries(voucherEntries);
        return voucherService.createVoucher(reqVO, userId);
    }

    @Override
    public void validateAndCleanupVoucherBeforeUnapprove(Long accountSetId, Long voucherId, Long userId) {
        if (voucherId == null) {
            return;
        }
        FmsVoucherDO voucher = voucherService.getVoucher(accountSetId, voucherId, userId);
        if (voucher == null) {
            return;
        }
        if (Boolean.TRUE.equals(voucher.getPosted())) {
            throw exception(cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.ERP_FMS_VOUCHER_POSTED_CANNOT_UNAPPROVE);
        }
        // 凭证若已审核（但未过账），FMS 要求先反审核回"待审核"才能删除
        if (cn.iocoder.yudao.module.fms.enums.voucher.FmsVoucherStatusEnum.APPROVED.getStatus().equals(voucher.getStatus())) {
            voucherService.updateVoucherReviewStatus(accountSetId, List.of(voucherId),
                    cn.iocoder.yudao.module.fms.enums.voucher.FmsVoucherStatusEnum.PENDING_REVIEW.getStatus(), userId);
        }
        voucherService.deleteVoucherList(accountSetId, List.of(voucherId), userId);
    }

    @Override
    public <K> void allocateAdjustment(Map<K, BigDecimal> amounts, BigDecimal adjustment) {
        if (adjustment == null || adjustment.signum() == 0 || amounts.isEmpty()) {
            return;
        }
        List<K> keys = new java.util.ArrayList<>(amounts.keySet());
        BigDecimal totalAmount = amounts.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal allocated = BigDecimal.ZERO;
        for (int i = 0; i < keys.size(); i++) {
            K key = keys.get(i);
            BigDecimal part;
            if (i == keys.size() - 1) {
                part = adjustment.subtract(allocated); // 最后一条用减法汇平尾差
            } else if (totalAmount.signum() == 0) {
                part = adjustment.divide(BigDecimal.valueOf(keys.size()), 2, java.math.RoundingMode.HALF_UP); // 兜底：平均分摊
                allocated = allocated.add(part);
            } else {
                BigDecimal ratio = amounts.get(key).divide(totalAmount, 10, java.math.RoundingMode.HALF_UP);
                part = adjustment.multiply(ratio).setScale(2, java.math.RoundingMode.HALF_UP);
                allocated = allocated.add(part);
            }
            amounts.merge(key, part, BigDecimal::add);
        }
    }

}
