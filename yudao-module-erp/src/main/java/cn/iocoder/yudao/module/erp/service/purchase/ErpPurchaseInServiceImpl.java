package cn.iocoder.yudao.module.erp.service.purchase;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.number.MoneyUtils;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.module.erp.controller.admin.purchase.vo.in.ErpPurchaseInPageReqVO;
import cn.iocoder.yudao.module.erp.controller.admin.purchase.vo.in.ErpPurchaseInSaveReqVO;
import cn.iocoder.yudao.module.erp.dal.dataobject.product.ErpProductDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.product.ErpProductCategoryDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.purchase.ErpSupplierDO;
import cn.iocoder.yudao.module.erp.service.finance.integration.ErpFmsIntegrationService;
import cn.iocoder.yudao.module.fms.dal.dataobject.config.FmsFinanceParameterDO;
import cn.iocoder.yudao.module.fms.dal.dataobject.config.FmsSubjectDO;
import cn.iocoder.yudao.module.fms.enums.config.FmsAuxiliaryTypeEnum;
import static cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils.getLoginUserId;
import cn.iocoder.yudao.module.erp.dal.dataobject.purchase.ErpPurchaseInDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.purchase.ErpPurchaseInItemDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.purchase.ErpPurchaseOrderDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.purchase.ErpPurchaseOrderItemDO;
import cn.iocoder.yudao.module.erp.dal.mysql.purchase.ErpPurchaseInItemMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.purchase.ErpPurchaseInMapper;
import cn.iocoder.yudao.module.erp.dal.redis.no.ErpNoRedisDAO;
import cn.iocoder.yudao.module.erp.enums.ErpAuditStatus;
import cn.iocoder.yudao.module.erp.enums.stock.ErpStockRecordBizTypeEnum;
import cn.iocoder.yudao.module.erp.service.finance.ErpAccountService;
import cn.iocoder.yudao.module.erp.service.product.ErpProductService;
import cn.iocoder.yudao.module.erp.service.stock.ErpStockRecordService;
import cn.iocoder.yudao.module.erp.service.stock.bo.ErpStockRecordCreateReqBO;
import cn.iocoder.yudao.module.system.api.user.AdminUserApi;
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

// TODO 芋艿：记录操作日志

/**
 * ERP 采购入库 Service 实现类
 *
 * @author 芋道源码
 */
@Service
@Validated
public class ErpPurchaseInServiceImpl implements ErpPurchaseInService {

    @Resource
    private ErpPurchaseInMapper purchaseInMapper;
    @Resource
    private ErpPurchaseInItemMapper purchaseInItemMapper;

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
    private AdminUserApi adminUserApi;

    @Resource
    private cn.iocoder.yudao.module.erp.service.finance.integration.ErpFmsIntegrationService erpFmsIntegrationService;
    @Resource
    private cn.iocoder.yudao.module.erp.service.product.ErpProductCategoryService productCategoryService;
    @Resource
    private ErpSupplierService supplierService;
    @Resource
    private cn.iocoder.yudao.module.fms.service.config.FmsFinanceParameterService financeParameterService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createPurchaseIn(ErpPurchaseInSaveReqVO createReqVO) {
        // 1.1 校验采购订单已审核
        ErpPurchaseOrderDO purchaseOrder = purchaseOrderService.validatePurchaseOrder(createReqVO.getOrderId());
        // 1.2 校验入库项的有效性
        List<ErpPurchaseInItemDO> purchaseInItems = validatePurchaseInItems(createReqVO.getItems());
        // 1.3 校验结算账户
        accountService.validateAccount(createReqVO.getAccountId());
        // 1.4 生成入库单号，并校验唯一性
        String no = noRedisDAO.generate(ErpNoRedisDAO.PURCHASE_IN_NO_PREFIX);
        if (purchaseInMapper.selectByNo(no) != null) {
            throw exception(PURCHASE_IN_NO_EXISTS);
        }

        // 2.1 插入入库
        ErpPurchaseInDO purchaseIn = BeanUtils.toBean(createReqVO, ErpPurchaseInDO.class, in -> in
                .setNo(no).setStatus(ErpAuditStatus.PROCESS.getStatus()))
                .setOrderNo(purchaseOrder.getNo()).setSupplierId(purchaseOrder.getSupplierId());
        calculateTotalPrice(purchaseIn, purchaseInItems);
        purchaseInMapper.insert(purchaseIn);
        // 2.2 插入入库项
        purchaseInItems.forEach(o -> o.setInId(purchaseIn.getId()));
        purchaseInItemMapper.insertBatch(purchaseInItems);

        // 3. 更新采购订单的入库数量
        updatePurchaseOrderInCount(createReqVO.getOrderId());
        return purchaseIn.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updatePurchaseIn(ErpPurchaseInSaveReqVO updateReqVO) {
        // 1.1 校验存在
        ErpPurchaseInDO purchaseIn = validatePurchaseInExists(updateReqVO.getId());
        if (ErpAuditStatus.APPROVE.getStatus().equals(purchaseIn.getStatus())) {
            throw exception(PURCHASE_IN_UPDATE_FAIL_APPROVE, purchaseIn.getNo());
        }
        // 1.2 校验采购订单已审核
        ErpPurchaseOrderDO purchaseOrder = purchaseOrderService.validatePurchaseOrder(updateReqVO.getOrderId());
        // 1.3 校验结算账户
        accountService.validateAccount(updateReqVO.getAccountId());
        // 1.4 校验订单项的有效性
        List<ErpPurchaseInItemDO> purchaseInItems = validatePurchaseInItems(updateReqVO.getItems());

        // 2.1 更新入库
        ErpPurchaseInDO updateObj = BeanUtils.toBean(updateReqVO, ErpPurchaseInDO.class)
                .setOrderNo(purchaseOrder.getNo()).setSupplierId(purchaseOrder.getSupplierId());
        calculateTotalPrice(updateObj, purchaseInItems);
        purchaseInMapper.updateById(updateObj);
        // 2.2 更新入库项
        updatePurchaseInItemList(updateReqVO.getId(), purchaseInItems);

        // 3.1 更新采购订单的入库数量
        updatePurchaseOrderInCount(updateObj.getOrderId());
        // 3.2 注意：如果采购订单编号变更了，需要更新“老”采购订单的入库数量
        if (ObjectUtil.notEqual(purchaseIn.getOrderId(), updateObj.getOrderId())) {
            updatePurchaseOrderInCount(purchaseIn.getOrderId());
        }
    }

    private void calculateTotalPrice(ErpPurchaseInDO purchaseIn, List<ErpPurchaseInItemDO> purchaseInItems) {
        purchaseIn.setTotalCount(getSumValue(purchaseInItems, ErpPurchaseInItemDO::getCount, BigDecimal::add));
        purchaseIn.setTotalProductPrice(getSumValue(purchaseInItems, ErpPurchaseInItemDO::getTotalPrice, BigDecimal::add, BigDecimal.ZERO));
        purchaseIn.setTotalTaxPrice(getSumValue(purchaseInItems, ErpPurchaseInItemDO::getTaxPrice, BigDecimal::add, BigDecimal.ZERO));
        purchaseIn.setTotalPrice(purchaseIn.getTotalProductPrice().add(purchaseIn.getTotalTaxPrice()));
        // 计算优惠价格
        if (purchaseIn.getDiscountPercent() == null) {
            purchaseIn.setDiscountPercent(BigDecimal.ZERO);
        }
        purchaseIn.setDiscountPrice(MoneyUtils.priceMultiplyPercent(purchaseIn.getTotalPrice(), purchaseIn.getDiscountPercent()));
        purchaseIn.setTotalPrice(purchaseIn.getTotalPrice().subtract(purchaseIn.getDiscountPrice()).add(purchaseIn.getOtherPrice()));
    }

    private void updatePurchaseOrderInCount(Long orderId) {
        // 1.1 查询已审核入库单，计算入库进度
        List<ErpPurchaseInDO> approvedIns = purchaseInMapper.selectListByOrderIdAndStatus(
                orderId, ErpAuditStatus.APPROVE.getStatus());
        Map<Long, BigDecimal> inCountMap = purchaseInItemMapper.selectOrderItemCountSumMapByInIds(
                convertList(approvedIns, ErpPurchaseInDO::getId));
        // 1.2 查询全部入库单，计算占用数量
        List<ErpPurchaseInDO> allIns = purchaseInMapper.selectListByOrderId(orderId);
        Map<Long, BigDecimal> allCountMap = purchaseInItemMapper.selectOrderItemCountSumMapByInIds(
                convertList(allIns, ErpPurchaseInDO::getId));
        // 1.3 校验全部入库数量未超过采购订单项数量
        List<ErpPurchaseOrderItemDO> orderItems = purchaseOrderService.getPurchaseOrderItemListByOrderId(orderId);
        for (ErpPurchaseOrderItemDO item : orderItems) {
            BigDecimal allCount = allCountMap.getOrDefault(item.getId(), BigDecimal.ZERO);
            if (allCount.compareTo(item.getCount()) > 0) {
                throw exception(PURCHASE_ORDER_ITEM_IN_FAIL_PRODUCT_EXCEED,
                        productService.getProduct(item.getProductId()).getName(), item.getCount());
            }
        }

        // 2. 更新采购订单的入库数量
        purchaseOrderService.updatePurchaseOrderInCount(orderId, inCountMap);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updatePurchaseInStatus(Long id, Integer status) {
        boolean approve = ErpAuditStatus.APPROVE.getStatus().equals(status);
        // 1.1 校验存在
        ErpPurchaseInDO purchaseIn = validatePurchaseInExists(id);
        // 1.2 校验状态
        if (purchaseIn.getStatus().equals(status)) {
            throw exception(approve ? PURCHASE_IN_APPROVE_FAIL : PURCHASE_IN_PROCESS_FAIL);
        }
        // 1.3 校验已付款
        if (!approve && purchaseIn.getPaymentPrice().compareTo(BigDecimal.ZERO) > 0) {
            throw exception(PURCHASE_IN_PROCESS_FAIL_EXISTS_PAYMENT);
        }
        // 1.4 反审核前校验关联的 FMS 凭证是否已过账（已过账则拒绝反审核，未过账则自动清除草稿凭证）
        boolean shouldClearVoucherId = false;
        if (!approve && Boolean.TRUE.equals(erpFmsIntegrationService.isAutoVoucherEnabled())
                && purchaseIn.getFmsVoucherId() != null) {
            erpFmsIntegrationService.validateAndCleanupVoucherBeforeUnapprove(
                    erpFmsIntegrationService.getBusinessAccountSetId(), purchaseIn.getFmsVoucherId(), getLoginUserId());
            shouldClearVoucherId = true;
        }

        // 2. 更新状态（反审核且草稿凭证已被清理时，同步清空关联凭证编号，避免指向已删除的凭证）
        int updateCount = shouldClearVoucherId
                ? purchaseInMapper.updateByIdAndStatusAndClearVoucherId(id, purchaseIn.getStatus(), status)
                : purchaseInMapper.updateByIdAndStatus(id, purchaseIn.getStatus(), new ErpPurchaseInDO().setStatus(status));
        if (updateCount == 0) {
            throw exception(approve ? PURCHASE_IN_APPROVE_FAIL : PURCHASE_IN_PROCESS_FAIL);
        }

        // 3. 变更库存
        List<ErpPurchaseInItemDO> purchaseInItems = purchaseInItemMapper.selectListByInId(id);
        Integer bizType = approve ? ErpStockRecordBizTypeEnum.PURCHASE_IN.getType()
                : ErpStockRecordBizTypeEnum.PURCHASE_IN_CANCEL.getType();
        purchaseInItems.forEach(purchaseInItem -> {
            BigDecimal count = approve ? purchaseInItem.getCount() : purchaseInItem.getCount().negate();
            stockRecordService.createStockRecord(new ErpStockRecordCreateReqBO(
                    purchaseInItem.getProductId(), purchaseInItem.getWarehouseId(), count,
                    bizType, purchaseInItem.getInId(), purchaseInItem.getId(), purchaseIn.getNo()));
        });

        // 4. 更新采购订单的入库数量
        updatePurchaseOrderInCount(purchaseIn.getOrderId());

        // 5. ERP-FMS 联动：审核时自动生成凭证（全局开关开启时才执行）
        if (approve && Boolean.TRUE.equals(erpFmsIntegrationService.isAutoVoucherEnabled())) {
            Long voucherId = generatePurchaseInVoucher(purchaseIn, purchaseInItems);
            purchaseInMapper.updateById(new ErpPurchaseInDO().setId(id).setFmsVoucherId(voucherId));
        }
    }

    /**
     * 采购入库审核通过后自动生成 FMS 记账凭证：借：存货科目（按产品分类汇集） 贷：应付账款（供应商辅助核算）
     */
    private Long generatePurchaseInVoucher(ErpPurchaseInDO purchaseIn, List<ErpPurchaseInItemDO> purchaseInItems) {
        Long accountSetId = erpFmsIntegrationService.getBusinessAccountSetId();
        Long loginUserId = getLoginUserId();

        // 1. 按"存货科目+产品"组合汇集借方金额：产品 -> 分类 -> 存货科目（未配置则回退到财务参数里的全局默认存货科目）
        // 按产品而不是简单按科目汇集，是因为存货科目如果启用了"存货"辅助核算，必须挂具体产品，不能合并
        record InventoryKey(Long subjectId, Long productId) {}
        Map<InventoryKey, BigDecimal> inventoryAmountMap = new java.util.LinkedHashMap<>();
        Map<Long, ErpProductDO> productCache = new java.util.HashMap<>();
        FmsFinanceParameterDO financeParameter = financeParameterService.getFinanceParameter(accountSetId);
        Long defaultInventorySubjectId = financeParameter == null
                ? null : financeParameter.getErpDefaultInventorySubjectId();
        for (ErpPurchaseInItemDO item : purchaseInItems) {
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

        // 1.5 优惠金额冲减存货成本、其他金额计入存货成本：按各存货明细金额占比分摊到 inventoryAmountMap 上，
        // 最后一条用减法得出尾差，保证分摊后合计与 (totalProductPrice - discountPrice + otherPrice) 分毫不差，
        // 从而保证整张凭证借贷平衡（贷方 = purchaseIn.getTotalPrice() = totalProductPrice + totalTaxPrice - discountPrice + otherPrice）。
        // 进项税额不受优惠/其他金额影响，因为优惠通常针对货款本身，进项税额按发票金额确定，单独在下面第 2.5 步处理。
        BigDecimal discountPrice = purchaseIn.getDiscountPrice() == null ? BigDecimal.ZERO : purchaseIn.getDiscountPrice();
        BigDecimal otherPrice = purchaseIn.getOtherPrice() == null ? BigDecimal.ZERO : purchaseIn.getOtherPrice();
        BigDecimal inventoryAdjustment = otherPrice.subtract(discountPrice); // 正数=加到存货成本，负数=冲减存货成本
        allocateInventoryAdjustment(inventoryAmountMap, inventoryAdjustment);

        // 2. 组装借方分录（存货）：科目若启用了"存货"辅助核算，就按产品自动同步并挂上对应辅助核算项目
        // 分摊优惠/其他金额后，某个存货明细金额可能变为负数（优惠过大时），此时不能把借方记负数，要改记贷方（金额取绝对值）
        List<ErpFmsIntegrationService.EntryBO> entries = new java.util.ArrayList<>();
        inventoryAmountMap.forEach((key, amount) -> {
            if (amount.signum() == 0) {
                return;
            }
            entries.add(buildInventoryEntry(accountSetId, key.subjectId(), key.productId(),
                    amount, purchaseIn.getNo(), loginUserId, productCache));
        });

        // 2.5 进项增值税额单独成一笔借方分录（不计入存货成本，也不受优惠/其他金额影响）
        BigDecimal totalTaxPrice = purchaseIn.getTotalTaxPrice() == null ? BigDecimal.ZERO : purchaseIn.getTotalTaxPrice();
        if (totalTaxPrice.signum() != 0) {
            FmsSubjectDO inputTaxSubject = erpFmsIntegrationService.getSubjectByCode(
                    accountSetId, "22210101", "进项税额");
            entries.add(ErpFmsIntegrationService.EntryBO.of(
                    "采购入库" + purchaseIn.getNo() + "-进项税额",
                    inputTaxSubject.getId(), totalTaxPrice, BigDecimal.ZERO));
        }

        // 3. 组装贷方分录（应付账款，挂供应商辅助核算）
        FmsSubjectDO payableSubject = erpFmsIntegrationService.getSubjectByCode(
                accountSetId, "2202", "应付账款");
        ErpSupplierDO supplier = supplierService.getSupplier(purchaseIn.getSupplierId());
        Long supplierAuxItemId = erpFmsIntegrationService.getOrCreateSupplierAuxiliaryItemId(
                accountSetId, supplier.getId(), supplier.getName(), loginUserId);
        Long supplierAuxTypeId = getAuxiliaryTypeIdBySubject(payableSubject);
        ErpFmsIntegrationService.EntryBO creditEntry = ErpFmsIntegrationService.EntryBO.of(
                "采购入库" + purchaseIn.getNo() + "-" + supplier.getName(),
                payableSubject.getId(), BigDecimal.ZERO, purchaseIn.getTotalPrice());
        if (supplierAuxTypeId != null) {
            creditEntry.withAuxiliary(supplierAuxTypeId, supplierAuxItemId);
        }
        entries.add(creditEntry);

        // 4. 生成凭证
        return erpFmsIntegrationService.createVoucher(accountSetId, purchaseIn.getInTime(), entries, loginUserId);
    }

    /**
     * 将优惠/其他金额的调整净额，按各存货明细原金额占比分摊进 inventoryAmountMap（原地修改）。
     * 最后一条用减法得出尾差，避免四舍五入导致分摊总额与调整额分毫不差。
     * 若所有存货明细金额均为 0（理论上不会出现，仅兜底），改为平均分摊。
     */
    private void allocateInventoryAdjustment(Map<?, BigDecimal> inventoryAmountMap, BigDecimal adjustment) {
        if (adjustment.signum() == 0 || inventoryAmountMap.isEmpty()) {
            return;
        }
        @SuppressWarnings({"unchecked", "rawtypes"})
        Map<Object, BigDecimal> map = (Map<Object, BigDecimal>) (Map) inventoryAmountMap;
        List<Object> keys = new java.util.ArrayList<>(map.keySet());
        BigDecimal totalAmount = map.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal allocated = BigDecimal.ZERO;
        for (int i = 0; i < keys.size(); i++) {
            Object key = keys.get(i);
            BigDecimal part;
            if (i == keys.size() - 1) {
                part = adjustment.subtract(allocated); // 最后一条用减法汇平尾差
            } else if (totalAmount.signum() == 0) {
                part = adjustment.divide(BigDecimal.valueOf(keys.size()), 2, java.math.RoundingMode.HALF_UP); // 兜底：平均分摊
                allocated = allocated.add(part);
            } else {
                BigDecimal ratio = map.get(key).divide(totalAmount, 10, java.math.RoundingMode.HALF_UP);
                part = adjustment.multiply(ratio).setScale(2, java.math.RoundingMode.HALF_UP);
                allocated = allocated.add(part);
            }
            map.merge(key, part, BigDecimal::add);
        }
    }

    /**
     * 构造存货分录：若存货科目启用了"存货"辅助核算，则自动同步创建/关联该产品对应的 FMS 存货辅助核算项目并挂上。
     * amount 为分摊优惠/其他金额后的净额，可能为负数（优惠超过该产品原进货金额时）——此时不能把借方记负数，
     * 改为记贷方（金额取绝对值），摘要里注明"冲减"以便阅读凭证时理解。
     */
    private ErpFmsIntegrationService.EntryBO buildInventoryEntry(Long accountSetId, Long inventorySubjectId,
            Long productId, BigDecimal amount, String purchaseInNo, Long userId, Map<Long, ErpProductDO> productCache) {
        ErpProductDO product = productCache.computeIfAbsent(productId, productService::getProduct);
        boolean negative = amount.signum() < 0;
        String digest = "采购入库" + purchaseInNo + (product == null ? "" : "-" + product.getName())
                + (negative ? "-冲减" : "");
        ErpFmsIntegrationService.EntryBO entry = negative
                ? ErpFmsIntegrationService.EntryBO.of(digest, inventorySubjectId, BigDecimal.ZERO, amount.abs())
                : ErpFmsIntegrationService.EntryBO.of(digest, inventorySubjectId, amount, BigDecimal.ZERO);
        FmsSubjectDO inventorySubject = erpFmsIntegrationService.getSubjectById(accountSetId, inventorySubjectId);
        Long inventoryAuxTypeId = getAuxiliaryTypeIdForInventory(inventorySubject);
        if (inventoryAuxTypeId != null && product != null) {
            Long inventoryAuxItemId = erpFmsIntegrationService.getOrCreateProductAuxiliaryItemId(
                    accountSetId, product.getId(), product.getName(), userId);
            entry.withAuxiliary(inventoryAuxTypeId, inventoryAuxItemId);
        }
        return entry;
    }

    /**
     * 若科目已启用"存货"辅助核算，返回对应的辅助核算类别编号；未启用则返回 null
     */
    private Long getAuxiliaryTypeIdForInventory(FmsSubjectDO subject) {
        if (subject == null) {
            return null;
        }
        return erpFmsIntegrationService.getAuxiliaryTypeIdIfSubjectEnabled(subject.getAccountSetId(),
                subject.getAuxiliaryTypeIds(), cn.iocoder.yudao.module.fms.enums.config.FmsAuxiliaryTypeEnum.INVENTORY.getType());
    }

    /**
     * 若科目已启用"供应商"辅助核算，返回对应的辅助核算类别编号；未启用则返回 null（分录不挂辅助核算）
     */
    private Long getAuxiliaryTypeIdBySubject(FmsSubjectDO subject) {
        return erpFmsIntegrationService.getAuxiliaryTypeIdIfSubjectEnabled(subject.getAccountSetId(),
                subject.getAuxiliaryTypeIds(), FmsAuxiliaryTypeEnum.SUPPLIER.getType());
    }

    @Override
    public void updatePurchaseInPaymentPrice(Long id, BigDecimal paymentPrice) {
        ErpPurchaseInDO purchaseIn = purchaseInMapper.selectById(id);
        if (purchaseIn.getPaymentPrice().equals(paymentPrice)) {
            return;
        }
        if (paymentPrice.compareTo(purchaseIn.getTotalPrice()) > 0) {
            throw exception(PURCHASE_IN_FAIL_PAYMENT_PRICE_EXCEED, paymentPrice, purchaseIn.getTotalPrice());
        }
        purchaseInMapper.updateById(new ErpPurchaseInDO().setId(id).setPaymentPrice(paymentPrice));
    }

    private List<ErpPurchaseInItemDO> validatePurchaseInItems(List<ErpPurchaseInSaveReqVO.Item> list) {
        // 1. 校验产品存在
        List<ErpProductDO> productList = productService.validProductList(
                convertSet(list, ErpPurchaseInSaveReqVO.Item::getProductId));
        Map<Long, ErpProductDO> productMap = convertMap(productList, ErpProductDO::getId);
        // 2. 转化为 ErpPurchaseInItemDO 列表
        return convertList(list, o -> BeanUtils.toBean(o, ErpPurchaseInItemDO.class, item -> {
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

    private void updatePurchaseInItemList(Long id, List<ErpPurchaseInItemDO> newList) {
        // 第一步，对比新老数据，获得添加、修改、删除的列表
        List<ErpPurchaseInItemDO> oldList = purchaseInItemMapper.selectListByInId(id);
        List<List<ErpPurchaseInItemDO>> diffList = diffList(oldList, newList, // id 不同，就认为是不同的记录
                (oldVal, newVal) -> oldVal.getId().equals(newVal.getId()));

        // 第二步，批量添加、修改、删除
        if (CollUtil.isNotEmpty(diffList.get(0))) {
            diffList.get(0).forEach(o -> o.setInId(id));
            purchaseInItemMapper.insertBatch(diffList.get(0));
        }
        if (CollUtil.isNotEmpty(diffList.get(1))) {
            purchaseInItemMapper.updateBatch(diffList.get(1));
        }
        if (CollUtil.isNotEmpty(diffList.get(2))) {
            purchaseInItemMapper.deleteByIds(convertList(diffList.get(2), ErpPurchaseInItemDO::getId));
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deletePurchaseIn(List<Long> ids) {
        // 1. 校验不处于已审批
        List<ErpPurchaseInDO> purchaseIns = purchaseInMapper.selectByIds(ids);
        if (CollUtil.isEmpty(purchaseIns)) {
            return;
        }
        purchaseIns.forEach(purchaseIn -> {
            if (ErpAuditStatus.APPROVE.getStatus().equals(purchaseIn.getStatus())) {
                throw exception(PURCHASE_IN_DELETE_FAIL_APPROVE, purchaseIn.getNo());
            }
        });

        // 2. 遍历删除，并记录操作日志
        purchaseIns.forEach(purchaseIn -> {
            // 2.1 删除订单
            purchaseInMapper.deleteById(purchaseIn.getId());
            // 2.2 删除订单项
            purchaseInItemMapper.deleteByInId(purchaseIn.getId());

            // 2.3 更新采购订单的入库数量
            updatePurchaseOrderInCount(purchaseIn.getOrderId());
        });

    }

    private ErpPurchaseInDO validatePurchaseInExists(Long id) {
        ErpPurchaseInDO purchaseIn = purchaseInMapper.selectById(id);
        if (purchaseIn == null) {
            throw exception(PURCHASE_IN_NOT_EXISTS);
        }
        return purchaseIn;
    }

    @Override
    public ErpPurchaseInDO getPurchaseIn(Long id) {
        return purchaseInMapper.selectById(id);
    }

    @Override
    public ErpPurchaseInDO validatePurchaseIn(Long id) {
        ErpPurchaseInDO purchaseIn = validatePurchaseInExists(id);
        if (ObjectUtil.notEqual(purchaseIn.getStatus(), ErpAuditStatus.APPROVE.getStatus())) {
            throw exception(PURCHASE_IN_NOT_APPROVE);
        }
        return purchaseIn;
    }

    @Override
    public PageResult<ErpPurchaseInDO> getPurchaseInPage(ErpPurchaseInPageReqVO pageReqVO) {
        return purchaseInMapper.selectPage(pageReqVO);
    }

    // ==================== 采购入库项 ====================

    @Override
    public List<ErpPurchaseInItemDO> getPurchaseInItemListByInId(Long inId) {
        return purchaseInItemMapper.selectListByInId(inId);
    }

    @Override
    public List<ErpPurchaseInItemDO> getPurchaseInItemListByInIds(Collection<Long> inIds) {
        if (CollUtil.isEmpty(inIds)) {
            return Collections.emptyList();
        }
        return purchaseInItemMapper.selectListByInIds(inIds);
    }

    @Override
    public Long getPurchaseInItemCountByProductId(Long productId) {
        return purchaseInItemMapper.selectCount(ErpPurchaseInItemDO::getProductId, productId);
    }

}
