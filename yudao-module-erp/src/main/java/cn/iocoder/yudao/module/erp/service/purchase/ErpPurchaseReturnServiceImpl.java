package cn.iocoder.yudao.module.erp.service.purchase;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.number.MoneyUtils;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.module.erp.controller.admin.purchase.vo.returns.ErpPurchaseReturnPageReqVO;
import cn.iocoder.yudao.module.erp.controller.admin.purchase.vo.returns.ErpPurchaseReturnSaveReqVO;
import cn.iocoder.yudao.module.erp.dal.dataobject.product.ErpProductDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.product.ErpProductCategoryDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.purchase.ErpSupplierDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.purchase.ErpPurchaseOrderDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.purchase.ErpPurchaseReturnDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.purchase.ErpPurchaseReturnItemDO;
import cn.iocoder.yudao.module.erp.dal.mysql.purchase.ErpPurchaseReturnItemMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.purchase.ErpPurchaseReturnMapper;
import cn.iocoder.yudao.module.erp.dal.redis.no.ErpNoRedisDAO;
import cn.iocoder.yudao.module.erp.enums.ErpAuditStatus;
import cn.iocoder.yudao.module.erp.enums.stock.ErpStockRecordBizTypeEnum;
import cn.iocoder.yudao.module.erp.service.finance.ErpAccountService;
import cn.iocoder.yudao.module.erp.service.finance.integration.ErpFmsIntegrationService;
import cn.iocoder.yudao.module.erp.service.product.ErpProductService;
import cn.iocoder.yudao.module.erp.service.stock.ErpStockRecordService;
import cn.iocoder.yudao.module.erp.service.stock.bo.ErpStockRecordCreateReqBO;
import cn.iocoder.yudao.module.fms.dal.dataobject.config.FmsFinanceParameterDO;
import cn.iocoder.yudao.module.fms.dal.dataobject.config.FmsSubjectDO;
import cn.iocoder.yudao.module.fms.enums.config.FmsAuxiliaryTypeEnum;
import cn.iocoder.yudao.module.fms.service.config.FmsFinanceParameterService;
import jakarta.annotation.Resource;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.*;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.*;
import static cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils.getLoginUserId;

// TODO 芋艿：记录操作日志

/**
 * ERP 采购退货 Service 实现类
 *
 * @author 芋道源码
 */
@Service
@Validated
public class ErpPurchaseReturnServiceImpl implements ErpPurchaseReturnService {

    @Resource
    private ErpPurchaseReturnMapper purchaseReturnMapper;
    @Resource
    private ErpPurchaseReturnItemMapper purchaseReturnItemMapper;

    @Resource
    private ErpNoRedisDAO noRedisDAO;

    @Resource
    private ErpProductService productService;
    @Resource
    @Lazy // 延迟加载，避免循环依赖
    private ErpPurchaseOrderService purchaseOrderService;
    @Resource
    private ErpAccountService accountService;
    @Resource
    private ErpStockRecordService stockRecordService;

    @Resource
    private ErpFmsIntegrationService erpFmsIntegrationService;
    @Resource
    private cn.iocoder.yudao.module.erp.service.product.ErpProductCategoryService productCategoryService;
    @Resource
    private ErpSupplierService supplierService;
    @Resource
    private FmsFinanceParameterService financeParameterService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createPurchaseReturn(ErpPurchaseReturnSaveReqVO createReqVO) {
        // 1.1 校验采购订单已审核
        ErpPurchaseOrderDO purchaseOrder = purchaseOrderService.validatePurchaseOrder(createReqVO.getOrderId());
        // 1.2 校验退货项的有效性
        List<ErpPurchaseReturnItemDO> purchaseReturnItems = validatePurchaseReturnItems(createReqVO.getItems());
        // 1.3 校验结算账户
        accountService.validateAccount(createReqVO.getAccountId());
        // 1.4 生成退货单号，并校验唯一性
        String no = noRedisDAO.generate(ErpNoRedisDAO.PURCHASE_RETURN_NO_PREFIX);
        if (purchaseReturnMapper.selectByNo(no) != null) {
            throw exception(PURCHASE_RETURN_NO_EXISTS);
        }

        // 2.1 插入退货
        ErpPurchaseReturnDO purchaseReturn = BeanUtils.toBean(createReqVO, ErpPurchaseReturnDO.class, in -> in
                .setNo(no).setStatus(ErpAuditStatus.PROCESS.getStatus()))
                .setOrderNo(purchaseOrder.getNo()).setSupplierId(purchaseOrder.getSupplierId());
        calculateTotalPrice(purchaseReturn, purchaseReturnItems);
        purchaseReturnMapper.insert(purchaseReturn);
        // 2.2 插入退货项
        purchaseReturnItems.forEach(o -> o.setReturnId(purchaseReturn.getId()));
        purchaseReturnItemMapper.insertBatch(purchaseReturnItems);

        // 3. 更新采购订单的退货数量
        updatePurchaseOrderReturnCount(createReqVO.getOrderId());
        return purchaseReturn.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updatePurchaseReturn(ErpPurchaseReturnSaveReqVO updateReqVO) {
        // 1.1 校验存在
        ErpPurchaseReturnDO purchaseReturn = validatePurchaseReturnExists(updateReqVO.getId());
        if (ErpAuditStatus.APPROVE.getStatus().equals(purchaseReturn.getStatus())) {
            throw exception(PURCHASE_RETURN_UPDATE_FAIL_APPROVE, purchaseReturn.getNo());
        }
        // 1.2 校验采购订单已审核
        ErpPurchaseOrderDO purchaseOrder = purchaseOrderService.validatePurchaseOrder(updateReqVO.getOrderId());
        // 1.3 校验结算账户
        accountService.validateAccount(updateReqVO.getAccountId());
        // 1.4 校验订单项的有效性
        List<ErpPurchaseReturnItemDO> purchaseReturnItems = validatePurchaseReturnItems(updateReqVO.getItems());

        // 2.1 更新退货
        ErpPurchaseReturnDO updateObj = BeanUtils.toBean(updateReqVO, ErpPurchaseReturnDO.class)
                .setOrderNo(purchaseOrder.getNo()).setSupplierId(purchaseOrder.getSupplierId());
        calculateTotalPrice(updateObj, purchaseReturnItems);
        purchaseReturnMapper.updateById(updateObj);
        // 2.2 更新退货项
        updatePurchaseReturnItemList(updateReqVO.getId(), purchaseReturnItems);

        // 3.1 更新采购订单的出库数量
        updatePurchaseOrderReturnCount(updateObj.getOrderId());
        // 3.2 注意：如果采购订单编号变更了，需要更新“老”采购订单的出库数量
        if (ObjectUtil.notEqual(purchaseReturn.getOrderId(), updateObj.getOrderId())) {
            updatePurchaseOrderReturnCount(purchaseReturn.getOrderId());
        }
    }

    private void calculateTotalPrice(ErpPurchaseReturnDO purchaseReturn, List<ErpPurchaseReturnItemDO> purchaseReturnItems) {
        purchaseReturn.setTotalCount(getSumValue(purchaseReturnItems, ErpPurchaseReturnItemDO::getCount, BigDecimal::add));
        purchaseReturn.setTotalProductPrice(getSumValue(purchaseReturnItems, ErpPurchaseReturnItemDO::getTotalPrice, BigDecimal::add, BigDecimal.ZERO));
        purchaseReturn.setTotalTaxPrice(getSumValue(purchaseReturnItems, ErpPurchaseReturnItemDO::getTaxPrice, BigDecimal::add, BigDecimal.ZERO));
        purchaseReturn.setTotalPrice(purchaseReturn.getTotalProductPrice().add(purchaseReturn.getTotalTaxPrice()));
        // 计算优惠价格
        if (purchaseReturn.getDiscountPercent() == null) {
            purchaseReturn.setDiscountPercent(BigDecimal.ZERO);
        }
        purchaseReturn.setDiscountPrice(MoneyUtils.priceMultiplyPercent(purchaseReturn.getTotalPrice(), purchaseReturn.getDiscountPercent()));
        purchaseReturn.setTotalPrice(purchaseReturn.getTotalPrice().subtract(purchaseReturn.getDiscountPrice()).add(purchaseReturn.getOtherPrice()));
    }

    private void updatePurchaseOrderReturnCount(Long orderId) {
        // 1.1 查询采购订单对应的采购出库单列表
        List<ErpPurchaseReturnDO> purchaseReturns = purchaseReturnMapper.selectListByOrderId(orderId);
        // 1.2 查询对应的采购订单项的退货数量
        Map<Long, BigDecimal> returnCountMap = purchaseReturnItemMapper.selectOrderItemCountSumMapByReturnIds(
                convertList(purchaseReturns, ErpPurchaseReturnDO::getId));
        // 2. 更新采购订单的出库数量
        purchaseOrderService.updatePurchaseOrderReturnCount(orderId, returnCountMap);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updatePurchaseReturnStatus(Long id, Integer status) {
        boolean approve = ErpAuditStatus.APPROVE.getStatus().equals(status);
        // 1.1 校验存在
        ErpPurchaseReturnDO purchaseReturn = validatePurchaseReturnExists(id);
        // 1.2 校验状态
        if (purchaseReturn.getStatus().equals(status)) {
            throw exception(approve ? PURCHASE_RETURN_APPROVE_FAIL : PURCHASE_RETURN_PROCESS_FAIL);
        }
        // 1.3 校验已退款
        if (!approve && purchaseReturn.getRefundPrice().compareTo(BigDecimal.ZERO) > 0) {
            throw exception(PURCHASE_RETURN_PROCESS_FAIL_EXISTS_REFUND);
        }
        // 1.4 反审核前校验关联的 FMS 凭证是否已过账（已过账则拒绝反审核，未过账则自动清除草稿凭证）
        boolean shouldClearVoucherId = false;
        if (!approve && Boolean.TRUE.equals(erpFmsIntegrationService.isAutoVoucherEnabled())
                && purchaseReturn.getFmsVoucherId() != null) {
            erpFmsIntegrationService.validateAndCleanupVoucherBeforeUnapprove(
                    erpFmsIntegrationService.getBusinessAccountSetId(), purchaseReturn.getFmsVoucherId(), getLoginUserId());
            shouldClearVoucherId = true;
        }

        // 2. 更新状态
        int updateCount = shouldClearVoucherId
                ? purchaseReturnMapper.updateByIdAndStatusAndClearVoucherId(id, purchaseReturn.getStatus(), status)
                : purchaseReturnMapper.updateByIdAndStatus(id, purchaseReturn.getStatus(), new ErpPurchaseReturnDO().setStatus(status));
        if (updateCount == 0) {
            throw exception(approve ? PURCHASE_RETURN_APPROVE_FAIL : PURCHASE_RETURN_PROCESS_FAIL);
        }

        // 3. 变更库存
        List<ErpPurchaseReturnItemDO> purchaseReturnItems = purchaseReturnItemMapper.selectListByReturnId(id);
        Integer bizType = approve ? ErpStockRecordBizTypeEnum.PURCHASE_RETURN.getType()
                : ErpStockRecordBizTypeEnum.PURCHASE_RETURN_CANCEL.getType();
        purchaseReturnItems.forEach(purchaseReturnItem -> {
            BigDecimal count = approve ? purchaseReturnItem.getCount().negate() : purchaseReturnItem.getCount();
            stockRecordService.createStockRecord(new ErpStockRecordCreateReqBO(
                    purchaseReturnItem.getProductId(), purchaseReturnItem.getWarehouseId(), count,
                    bizType, purchaseReturnItem.getReturnId(), purchaseReturnItem.getId(), purchaseReturn.getNo()));
        });

        // 4. ERP-FMS 联动：审核时自动生成红字冲销凭证（全局开关开启时才执行）
        if (approve && Boolean.TRUE.equals(erpFmsIntegrationService.isAutoVoucherEnabled())) {
            Long voucherId = generatePurchaseReturnVoucher(purchaseReturn, purchaseReturnItems);
            purchaseReturnMapper.updateById(new ErpPurchaseReturnDO().setId(id).setFmsVoucherId(voucherId));
        }
    }

    /**
     * 采购退货审核通过后自动生成 FMS 红字冲销凭证：方向与采购入库完全相同（借存货+借进项税额，贷应付账款），
     * 只是金额全部取负——这是红字冲销的标准做法：方向不变、数值为负，汇总后刚好抵消原采购入库凭证的金额。
     */
    private Long generatePurchaseReturnVoucher(ErpPurchaseReturnDO purchaseReturn, List<ErpPurchaseReturnItemDO> purchaseReturnItems) {
        Long accountSetId = erpFmsIntegrationService.getBusinessAccountSetId();
        Long loginUserId = getLoginUserId();

        // 1. 按"存货科目+产品"组合汇集借方金额（红字，取负）：产品 -> 分类 -> 存货科目
        record InventoryKey(Long subjectId, Long productId) {}
        Map<InventoryKey, BigDecimal> inventoryAmountMap = new java.util.LinkedHashMap<>();
        Map<Long, ErpProductDO> productCache = new java.util.HashMap<>();
        FmsFinanceParameterDO financeParameter = financeParameterService.getFinanceParameter(accountSetId);
        Long defaultInventorySubjectId = financeParameter == null
                ? null : financeParameter.getErpDefaultInventorySubjectId();
        for (ErpPurchaseReturnItemDO item : purchaseReturnItems) {
            ErpProductDO product = productCache.computeIfAbsent(item.getProductId(), productService::getProduct);
            ErpProductCategoryDO category = product == null ? null
                    : productCategoryService.getProductCategory(product.getCategoryId());
            Long inventorySubjectId = category == null ? null : category.getFmsInventorySubjectId();
            if (inventorySubjectId == null) {
                inventorySubjectId = defaultInventorySubjectId;
            }
            if (inventorySubjectId == null) {
                throw exception(ERP_FMS_INVENTORY_SUBJECT_MISSING);
            }
            BigDecimal amount = item.getTotalPrice() == null ? BigDecimal.ZERO : item.getTotalPrice();
            inventoryAmountMap.merge(new InventoryKey(inventorySubjectId, item.getProductId()), amount, BigDecimal::add);
        }

        // 1.5 优惠金额冲减存货成本、其他金额计入存货成本：和采购入库同样的分摊逻辑（红字场景下调整额本身也会被分摊到各产品）
        BigDecimal discountPrice = purchaseReturn.getDiscountPrice() == null ? BigDecimal.ZERO : purchaseReturn.getDiscountPrice();
        BigDecimal otherPrice = purchaseReturn.getOtherPrice() == null ? BigDecimal.ZERO : purchaseReturn.getOtherPrice();
        BigDecimal inventoryAdjustment = otherPrice.subtract(discountPrice);
        erpFmsIntegrationService.allocateAdjustment(inventoryAmountMap, inventoryAdjustment);

        // 2. 组装借方分录（存货，红字取负）：分摊后金额可能为负，红字冲销下"负数的负数"要变回正数记借方，
        // 即 amount 本身取负后再按正负号判断方向——和正常采购入库的"负数转贷方"逻辑互补
        List<ErpFmsIntegrationService.EntryBO> entries = new java.util.ArrayList<>();
        inventoryAmountMap.forEach((key, amount) -> {
            BigDecimal redAmount = amount.negate(); // 红字：整体取负
            if (redAmount.signum() == 0) {
                return;
            }
            ErpProductDO product = productCache.get(key.productId());
            boolean negative = redAmount.signum() < 0;
            String digest = "采购退货" + purchaseReturn.getNo() + (product == null ? "" : "-" + product.getName())
                    + "-红字冲销" + (negative ? "" : "(冲减)");
            ErpFmsIntegrationService.EntryBO entry = negative
                    ? ErpFmsIntegrationService.EntryBO.of(digest, key.subjectId(), redAmount, BigDecimal.ZERO)
                    : ErpFmsIntegrationService.EntryBO.of(digest, key.subjectId(), BigDecimal.ZERO, redAmount);
            FmsSubjectDO inventorySubject = erpFmsIntegrationService.getSubjectById(accountSetId, key.subjectId());
            Long inventoryAuxTypeId = erpFmsIntegrationService.getAuxiliaryTypeIdIfSubjectEnabled(
                    accountSetId, inventorySubject == null ? null : inventorySubject.getAuxiliaryTypeIds(),
                    FmsAuxiliaryTypeEnum.INVENTORY.getType());
            if (inventoryAuxTypeId != null && product != null) {
                Long inventoryAuxItemId = erpFmsIntegrationService.getOrCreateProductAuxiliaryItemId(
                        accountSetId, product.getId(), product.getName(), loginUserId);
                entry.withAuxiliary(inventoryAuxTypeId, inventoryAuxItemId);
            }
            entries.add(entry);
        });

        // 2.5 进项税额红字冲销（同样取负，借方记负数）
        BigDecimal totalTaxPrice = purchaseReturn.getTotalTaxPrice() == null ? BigDecimal.ZERO : purchaseReturn.getTotalTaxPrice();
        if (totalTaxPrice.signum() != 0) {
            FmsSubjectDO inputTaxSubject = erpFmsIntegrationService.getSubjectByCode(
                    accountSetId, "22210101", "进项税额");
            entries.add(ErpFmsIntegrationService.EntryBO.of(
                    "采购退货" + purchaseReturn.getNo() + "-进项税额-红字冲销",
                    inputTaxSubject.getId(), totalTaxPrice.negate(), BigDecimal.ZERO));
        }

        // 3. 组装贷方分录（应付账款，红字取负，挂供应商辅助核算）
        FmsSubjectDO payableSubject = erpFmsIntegrationService.getSubjectByCode(
                accountSetId, "2202", "应付账款");
        ErpSupplierDO supplier = supplierService.getSupplier(purchaseReturn.getSupplierId());
        Long supplierAuxItemId = erpFmsIntegrationService.getOrCreateSupplierAuxiliaryItemId(
                accountSetId, supplier.getId(), supplier.getName(), loginUserId);
        Long supplierAuxTypeId = erpFmsIntegrationService.getAuxiliaryTypeIdIfSubjectEnabled(
                accountSetId, payableSubject.getAuxiliaryTypeIds(), FmsAuxiliaryTypeEnum.SUPPLIER.getType());
        ErpFmsIntegrationService.EntryBO creditEntry = ErpFmsIntegrationService.EntryBO.of(
                "采购退货" + purchaseReturn.getNo() + "-" + supplier.getName() + "-红字冲销",
                payableSubject.getId(), BigDecimal.ZERO, purchaseReturn.getTotalPrice().negate());
        if (supplierAuxTypeId != null) {
            creditEntry.withAuxiliary(supplierAuxTypeId, supplierAuxItemId);
        }
        entries.add(creditEntry);

        // 4. 生成凭证
        return erpFmsIntegrationService.createVoucher(accountSetId, purchaseReturn.getReturnTime(), entries, loginUserId);
    }

    @Override
    public void updatePurchaseReturnRefundPrice(Long id, BigDecimal refundPrice) {
        ErpPurchaseReturnDO purchaseReturn = purchaseReturnMapper.selectById(id);
        if (purchaseReturn.getRefundPrice().compareTo(refundPrice) == 0) {
            return;
        }
        if (refundPrice.compareTo(purchaseReturn.getTotalPrice()) > 0) {
            throw exception(PURCHASE_RETURN_FAIL_REFUND_PRICE_EXCEED, refundPrice, purchaseReturn.getTotalPrice());
        }
        purchaseReturnMapper.updateById(new ErpPurchaseReturnDO().setId(id).setRefundPrice(refundPrice));
    }

    private List<ErpPurchaseReturnItemDO> validatePurchaseReturnItems(List<ErpPurchaseReturnSaveReqVO.Item> list) {
        // 1. 校验产品存在
        List<ErpProductDO> productList = productService.validProductList(
                convertSet(list, ErpPurchaseReturnSaveReqVO.Item::getProductId));
        Map<Long, ErpProductDO> productMap = convertMap(productList, ErpProductDO::getId);
        // 2. 转化为 ErpPurchaseReturnItemDO 列表
        return convertList(list, o -> BeanUtils.toBean(o, ErpPurchaseReturnItemDO.class, item -> {
            item.setProductUnitId(productMap.get(item.getProductId()).getUnitId());
            item.setTotalPrice(MoneyUtils.priceMultiply(item.getProductPrice(), item.getCount()));
            if (item.getTotalPrice() == null) {
                return;
            }
            if (item.getTaxPercent() != null) {
                item.setTaxPrice(MoneyUtils.priceMultiplyPercent(item.getTotalPrice(), item.getTaxPercent()));
            }
        }));
    }

    private void updatePurchaseReturnItemList(Long id, List<ErpPurchaseReturnItemDO> newList) {
        // 第一步，对比新老数据，获得添加、修改、删除的列表
        List<ErpPurchaseReturnItemDO> oldList = purchaseReturnItemMapper.selectListByReturnId(id);
        List<List<ErpPurchaseReturnItemDO>> diffList = diffList(oldList, newList, // id 不同，就认为是不同的记录
                (oldVal, newVal) -> oldVal.getId().equals(newVal.getId()));

        // 第二步，批量添加、修改、删除
        if (CollUtil.isNotEmpty(diffList.get(0))) {
            diffList.get(0).forEach(o -> o.setReturnId(id));
            purchaseReturnItemMapper.insertBatch(diffList.get(0));
        }
        if (CollUtil.isNotEmpty(diffList.get(1))) {
            purchaseReturnItemMapper.updateBatch(diffList.get(1));
        }
        if (CollUtil.isNotEmpty(diffList.get(2))) {
            purchaseReturnItemMapper.deleteByIds(convertList(diffList.get(2), ErpPurchaseReturnItemDO::getId));
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deletePurchaseReturn(List<Long> ids) {
        // 1. 校验不处于已审批
        List<ErpPurchaseReturnDO> purchaseReturns = purchaseReturnMapper.selectByIds(ids);
        if (CollUtil.isEmpty(purchaseReturns)) {
            return;
        }
        purchaseReturns.forEach(purchaseReturn -> {
            if (ErpAuditStatus.APPROVE.getStatus().equals(purchaseReturn.getStatus())) {
                throw exception(PURCHASE_RETURN_DELETE_FAIL_APPROVE, purchaseReturn.getNo());
            }
        });

        // 2. 遍历删除，并记录操作日志
        purchaseReturns.forEach(purchaseReturn -> {
            // 2.1 删除订单
            purchaseReturnMapper.deleteById(purchaseReturn.getId());
            // 2.2 删除订单项
            purchaseReturnItemMapper.deleteByReturnId(purchaseReturn.getId());

            // 2.3 更新采购订单的出库数量
            updatePurchaseOrderReturnCount(purchaseReturn.getOrderId());
        });

    }

    private ErpPurchaseReturnDO validatePurchaseReturnExists(Long id) {
        ErpPurchaseReturnDO purchaseReturn = purchaseReturnMapper.selectById(id);
        if (purchaseReturn == null) {
            throw exception(PURCHASE_RETURN_NOT_EXISTS);
        }
        return purchaseReturn;
    }

    @Override
    public ErpPurchaseReturnDO getPurchaseReturn(Long id) {
        return purchaseReturnMapper.selectById(id);
    }

    @Override
    public ErpPurchaseReturnDO validatePurchaseReturn(Long id) {
        ErpPurchaseReturnDO purchaseReturn = getPurchaseReturn(id);
        if (ObjectUtil.notEqual(purchaseReturn.getStatus(), ErpAuditStatus.APPROVE.getStatus())) {
            throw exception(PURCHASE_RETURN_NOT_APPROVE);
        }
        return purchaseReturn;
    }

    @Override
    public PageResult<ErpPurchaseReturnDO> getPurchaseReturnPage(ErpPurchaseReturnPageReqVO pageReqVO) {
        return purchaseReturnMapper.selectPage(pageReqVO);
    }

    // ==================== 采购退货项 ====================

    @Override
    public List<ErpPurchaseReturnItemDO> getPurchaseReturnItemListByReturnId(Long returnId) {
        return purchaseReturnItemMapper.selectListByReturnId(returnId);
    }

    @Override
    public List<ErpPurchaseReturnItemDO> getPurchaseReturnItemListByReturnIds(Collection<Long> returnIds) {
        if (CollUtil.isEmpty(returnIds)) {
            return Collections.emptyList();
        }
        return purchaseReturnItemMapper.selectListByReturnIds(returnIds);
    }

    @Override
    public Long getPurchaseReturnItemCountByProductId(Long productId) {
        return purchaseReturnItemMapper.selectCount(ErpPurchaseReturnItemDO::getProductId, productId);
    }

}
