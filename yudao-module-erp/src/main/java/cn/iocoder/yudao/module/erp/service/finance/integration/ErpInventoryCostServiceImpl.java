package cn.iocoder.yudao.module.erp.service.finance.integration;

import cn.iocoder.yudao.module.erp.dal.dataobject.finance.integration.ErpInventoryCostDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.product.ErpProductDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.purchase.ErpPurchaseInDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.purchase.ErpPurchaseInItemDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.purchase.ErpPurchaseReturnDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.purchase.ErpPurchaseReturnItemDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.sale.ErpSaleOutDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.sale.ErpSaleOutItemDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.sale.ErpSaleReturnDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.sale.ErpSaleReturnItemDO;
import cn.iocoder.yudao.module.erp.dal.mysql.finance.integration.ErpInventoryCostMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.purchase.ErpPurchaseInItemMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.purchase.ErpPurchaseInMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.purchase.ErpPurchaseReturnItemMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.purchase.ErpPurchaseReturnMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.sale.ErpSaleOutItemMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.sale.ErpSaleOutMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.sale.ErpSaleReturnItemMapper;
import cn.iocoder.yudao.module.erp.dal.mysql.sale.ErpSaleReturnMapper;
import cn.iocoder.yudao.module.erp.enums.ErpAuditStatus;
import cn.iocoder.yudao.module.erp.service.product.ErpProductService;
import cn.iocoder.yudao.module.fms.dal.dataobject.config.FmsFinanceParameterDO;
import cn.iocoder.yudao.module.fms.dal.dataobject.config.FmsSubjectDO;
import cn.iocoder.yudao.module.fms.enums.config.FmsAuxiliaryTypeEnum;
import cn.iocoder.yudao.module.fms.service.config.FmsFinanceParameterService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils.getLoginUserId;
import static cn.iocoder.yudao.module.erp.enums.ErrorCodeConstants.*;

/**
 * ERP 存货成本结转 Service 实现类（全月一次加权平均法）
 *
 * 核心公式：
 * 月末加权平均单价 = (月初结存金额 + 本月入库金额) / (月初结存数量 + 本月入库数量)
 * 本月销售成本 = 本月出库数量 * 月末加权平均单价
 *
 * 本月入库数量/金额 = 采购入库(已审核) - 采购退货(已审核)；本月出库数量 = 销售出库(已审核) - 销售退货(已审核)。
 * 月初结存 = 上一个有记录的期间的月末结存（首次结转时为 0）。
 *
 * @author 芋道源码
 */
@Service
public class ErpInventoryCostServiceImpl implements ErpInventoryCostService {

    @Resource
    private ErpInventoryCostMapper inventoryCostMapper;

    @Resource
    private ErpPurchaseInMapper purchaseInMapper;
    @Resource
    private ErpPurchaseInItemMapper purchaseInItemMapper;
    @Resource
    private ErpPurchaseReturnMapper purchaseReturnMapper;
    @Resource
    private ErpPurchaseReturnItemMapper purchaseReturnItemMapper;
    @Resource
    private ErpSaleOutMapper saleOutMapper;
    @Resource
    private ErpSaleOutItemMapper saleOutItemMapper;
    @Resource
    private ErpSaleReturnMapper saleReturnMapper;
    @Resource
    private ErpSaleReturnItemMapper saleReturnItemMapper;

    @Resource
    private ErpProductService productService;
    @Resource
    private cn.iocoder.yudao.module.erp.service.product.ErpProductCategoryService productCategoryService;
    @Resource
    private ErpFmsIntegrationService erpFmsIntegrationService;
    @Resource
    private FmsFinanceParameterService financeParameterService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long calculateAndGenerateCostVoucher(String period, Long userId) {
        Long accountSetId = erpFmsIntegrationService.getBusinessAccountSetId();

        // 1. 校验该期间尚未结转过
        List<ErpInventoryCostDO> existing = inventoryCostMapper.selectListByAccountSetIdAndPeriod(accountSetId, period);
        if (existing.stream().anyMatch(o -> o.getFmsVoucherId() != null)) {
            throw exception(ERP_FMS_COST_ALREADY_GENERATED);
        }

        // 2. 汇总本期间各产品的入库数量/金额、出库数量（按"产品编号"汇总，覆盖所有曾经有过出入库记录的产品）
        YearMonth yearMonth = YearMonth.parse(period);
        LocalDateTime startTime = yearMonth.atDay(1).atStartOfDay();
        LocalDateTime endTime = yearMonth.plusMonths(1).atDay(1).atStartOfDay();

        Map<Long, BigDecimal> inCountMap = new HashMap<>();
        Map<Long, BigDecimal> inAmountMap = new HashMap<>();
        Map<Long, BigDecimal> outCountMap = new HashMap<>();

        // 2.1 采购入库（加）：入库成本需要按单据分摊优惠/其他金额（与生成凭证时的存货成本口径保持一致，税额不计入成本）
        List<ErpPurchaseInDO> purchaseIns = purchaseInMapper.selectListByStatusAndInTimeBetween(
                ErpAuditStatus.APPROVE.getStatus(), startTime, endTime);
        List<ErpPurchaseInItemDO> purchaseInItems = purchaseInItemMapper.selectListByInIds(
                cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertList(purchaseIns, ErpPurchaseInDO::getId));
        Map<Long, List<ErpPurchaseInItemDO>> purchaseInItemsByInId = new HashMap<>();
        purchaseInItems.forEach(item -> purchaseInItemsByInId.computeIfAbsent(item.getInId(), k -> new ArrayList<>()).add(item));
        purchaseIns.forEach(in -> {
            List<ErpPurchaseInItemDO> items = purchaseInItemsByInId.getOrDefault(in.getId(), java.util.Collections.emptyList());
            Map<Long, BigDecimal> itemAmountMap = new LinkedHashMap<>();
            items.forEach(item -> itemAmountMap.merge(item.getProductId(),
                    item.getTotalPrice() == null ? BigDecimal.ZERO : item.getTotalPrice(), BigDecimal::add));
            BigDecimal discountPrice = in.getDiscountPrice() == null ? BigDecimal.ZERO : in.getDiscountPrice();
            BigDecimal otherPrice = in.getOtherPrice() == null ? BigDecimal.ZERO : in.getOtherPrice();
            erpFmsIntegrationService.allocateAdjustment(itemAmountMap, otherPrice.subtract(discountPrice));
            items.forEach(item -> inCountMap.merge(item.getProductId(), item.getCount(), BigDecimal::add));
            itemAmountMap.forEach((productId, amount) -> inAmountMap.merge(productId, amount, BigDecimal::add));
        });

        // 2.2 采购退货（减）：同样按单据分摊优惠/其他金额
        List<ErpPurchaseReturnDO> purchaseReturns = purchaseReturnMapper.selectListByStatusAndReturnTimeBetween(
                ErpAuditStatus.APPROVE.getStatus(), startTime, endTime);
        List<ErpPurchaseReturnItemDO> purchaseReturnItems = purchaseReturnItemMapper.selectListByReturnIds(
                cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertList(purchaseReturns, ErpPurchaseReturnDO::getId));
        Map<Long, List<ErpPurchaseReturnItemDO>> purchaseReturnItemsByReturnId = new HashMap<>();
        purchaseReturnItems.forEach(item -> purchaseReturnItemsByReturnId.computeIfAbsent(item.getReturnId(), k -> new ArrayList<>()).add(item));
        purchaseReturns.forEach(ret -> {
            List<ErpPurchaseReturnItemDO> items = purchaseReturnItemsByReturnId.getOrDefault(ret.getId(), java.util.Collections.emptyList());
            Map<Long, BigDecimal> itemAmountMap = new LinkedHashMap<>();
            items.forEach(item -> itemAmountMap.merge(item.getProductId(),
                    item.getTotalPrice() == null ? BigDecimal.ZERO : item.getTotalPrice(), BigDecimal::add));
            BigDecimal discountPrice = ret.getDiscountPrice() == null ? BigDecimal.ZERO : ret.getDiscountPrice();
            BigDecimal otherPrice = ret.getOtherPrice() == null ? BigDecimal.ZERO : ret.getOtherPrice();
            erpFmsIntegrationService.allocateAdjustment(itemAmountMap, otherPrice.subtract(discountPrice));
            items.forEach(item -> inCountMap.merge(item.getProductId(), item.getCount().negate(), BigDecimal::add));
            itemAmountMap.forEach((productId, amount) -> inAmountMap.merge(productId, amount.negate(), BigDecimal::add));
        });

        // 2.3 销售出库（加，只要数量，成本按加权平均单价算，不用销售单价）
        List<ErpSaleOutDO> saleOuts = saleOutMapper.selectListByStatusAndOutTimeBetween(
                ErpAuditStatus.APPROVE.getStatus(), startTime, endTime);
        List<ErpSaleOutItemDO> saleOutItems = saleOutItemMapper.selectListByOutIds(
                cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertList(saleOuts, ErpSaleOutDO::getId));
        saleOutItems.forEach(item -> outCountMap.merge(item.getProductId(), item.getCount(), BigDecimal::add));

        // 2.4 销售退货（减）
        List<ErpSaleReturnDO> saleReturns = saleReturnMapper.selectListByStatusAndReturnTimeBetween(
                ErpAuditStatus.APPROVE.getStatus(), startTime, endTime);
        List<ErpSaleReturnItemDO> saleReturnItems = saleReturnItemMapper.selectListByReturnIds(
                cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertList(saleReturns, ErpSaleReturnDO::getId));
        saleReturnItems.forEach(item -> outCountMap.merge(item.getProductId(), item.getCount().negate(), BigDecimal::add));

        // 3. 汇总涉及到的全部产品编号（入库、出库任一侧出现过的都要算，哪怕本月只有出库没有入库）
        java.util.Set<Long> productIds = new java.util.LinkedHashSet<>();
        productIds.addAll(inCountMap.keySet());
        productIds.addAll(outCountMap.keySet());
        if (productIds.isEmpty()) {
            return null; // 本月完全没有出入库记录，无需结转
        }

        // 4. 逐个产品计算月初结存、月末加权平均单价、本月成本，并落库
        Map<Long, ErpProductDO> productCache = new HashMap<>();
        List<ErpInventoryCostDO> costRecords = new ArrayList<>();
        // 账套下产品 -> 存货科目 的分组金额（用于生成凭证的贷方分录）
        record InventoryKey(Long subjectId, Long productId) {}
        Map<InventoryKey, BigDecimal> costBySubjectProduct = new LinkedHashMap<>();
        FmsFinanceParameterDO financeParameter = financeParameterService.getFinanceParameter(accountSetId);
        Long defaultInventorySubjectId = financeParameter == null ? null : financeParameter.getErpDefaultInventorySubjectId();

        for (Long productId : productIds) {
            ErpProductDO product = productCache.computeIfAbsent(productId, productService::getProduct);
            BigDecimal inCount = inCountMap.getOrDefault(productId, BigDecimal.ZERO);
            BigDecimal inAmount = inAmountMap.getOrDefault(productId, BigDecimal.ZERO);
            BigDecimal outCount = outCountMap.getOrDefault(productId, BigDecimal.ZERO);

            // 4.1 月初结存 = 上一个有记录期间的月末结存（首次结转为 0）
            ErpInventoryCostDO previous = inventoryCostMapper.selectLatestBeforePeriod(accountSetId, productId, period);
            BigDecimal beginCount = previous == null ? BigDecimal.ZERO : previous.getEndCount();
            BigDecimal beginAmount = previous == null ? BigDecimal.ZERO : previous.getEndAmount();

            // 4.2 月末加权平均单价 = (月初结存金额+本月入库金额) / (月初结存数量+本月入库数量)；分母为0时单价为0（无存货可出）
            BigDecimal totalCount = beginCount.add(inCount);
            BigDecimal totalAmount = beginAmount.add(inAmount);
            BigDecimal avgPrice = totalCount.signum() == 0 ? BigDecimal.ZERO
                    : totalAmount.divide(totalCount, 6, RoundingMode.HALF_UP);

            // 4.3 本月销售成本 = 本月出库数量 * 月末加权平均单价
            BigDecimal costAmount = outCount.multiply(avgPrice).setScale(2, RoundingMode.HALF_UP);
            BigDecimal endCount = totalCount.subtract(outCount);
            BigDecimal endAmount = totalAmount.subtract(costAmount);

            ErpInventoryCostDO record = new ErpInventoryCostDO()
                    .setAccountSetId(accountSetId).setProductId(productId).setPeriod(period)
                    .setBeginCount(beginCount).setBeginAmount(beginAmount)
                    .setInCount(inCount).setInAmount(inAmount).setOutCount(outCount)
                    .setAvgPrice(avgPrice).setCostAmount(costAmount)
                    .setEndCount(endCount).setEndAmount(endAmount);
            costRecords.add(record);

            if (costAmount.signum() != 0) {
                cn.iocoder.yudao.module.erp.dal.dataobject.product.ErpProductCategoryDO category = product == null
                        ? null : productCategoryService.getProductCategory(product.getCategoryId());
                Long inventorySubjectId = category == null ? null : category.getFmsInventorySubjectId();
                if (inventorySubjectId == null) {
                    inventorySubjectId = defaultInventorySubjectId;
                }
                if (inventorySubjectId == null) {
                    throw exception(ERP_FMS_INVENTORY_SUBJECT_MISSING);
                }
                costBySubjectProduct.merge(new InventoryKey(inventorySubjectId, productId), costAmount, BigDecimal::add);
            }
        }

        // 5. 若本期所有产品成本结转金额合计为0（比如本月没有任何实际出库），不生成凭证
        BigDecimal totalCost = costBySubjectProduct.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        if (totalCost.signum() == 0) {
            inventoryCostMapper.insertBatch(costRecords); // 仍然落库结存数据，只是不生成凭证
            return null;
        }

        // 6. 组装凭证：贷存货科目（按产品挂辅助核算），借主营业务成本
        Long loginUserId = userId != null ? userId : getLoginUserId();
        List<ErpFmsIntegrationService.EntryBO> entries = new ArrayList<>();
        costBySubjectProduct.forEach((key, amount) -> {
            ErpProductDO product = productCache.get(key.productId());
            String digest = "存货成本结转" + period + (product == null ? "" : "-" + product.getName());
            ErpFmsIntegrationService.EntryBO entry = ErpFmsIntegrationService.EntryBO.of(
                    digest, key.subjectId(), BigDecimal.ZERO, amount);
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

        Long costSubjectId = financeParameter == null ? null : financeParameter.getErpDefaultCostSubjectId();
        if (costSubjectId == null) {
            throw exception(ERP_FMS_COST_SUBJECT_MISSING);
        }
        // 成本科目若启用了存货类辅助核算，必须按产品拆分录（与贷方存货科目一一对应），不能合并成一条汇急分录
        FmsSubjectDO costSubject = erpFmsIntegrationService.getSubjectById(accountSetId, costSubjectId);
        Long costAuxTypeId = erpFmsIntegrationService.getAuxiliaryTypeIdIfSubjectEnabled(
                accountSetId, costSubject == null ? null : costSubject.getAuxiliaryTypeIds(),
                FmsAuxiliaryTypeEnum.INVENTORY.getType());
        if (costAuxTypeId != null) {
            costBySubjectProduct.forEach((key, amount) -> {
                ErpProductDO product = productCache.get(key.productId());
                String digest = "存货成本结转" + period + (product == null ? "" : "-" + product.getName());
                ErpFmsIntegrationService.EntryBO costEntry = ErpFmsIntegrationService.EntryBO.of(
                        digest, costSubjectId, amount, BigDecimal.ZERO);
                if (product != null) {
                    Long costAuxItemId = erpFmsIntegrationService.getOrCreateProductAuxiliaryItemId(
                            accountSetId, product.getId(), product.getName(), loginUserId);
                    costEntry.withAuxiliary(costAuxTypeId, costAuxItemId);
                }
                entries.add(costEntry);
            });
        } else {
            entries.add(ErpFmsIntegrationService.EntryBO.of(
                    "存货成本结转" + period, costSubjectId, totalCost, BigDecimal.ZERO));
        }

        // 7. 生成凭证（凭证日期取该期间最后一天）
        LocalDateTime voucherTime = yearMonth.atEndOfMonth().atTime(23, 59, 59);
        Long voucherId = erpFmsIntegrationService.createVoucher(accountSetId, voucherTime, entries, loginUserId);

        // 8. 落库成本记录（全部打上凭证编号），一次性批量写入
        costRecords.forEach(o -> o.setFmsVoucherId(voucherId));
        inventoryCostMapper.insertBatch(costRecords);
        return voucherId;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelCostVoucher(String period, Long userId) {
        Long accountSetId = erpFmsIntegrationService.getBusinessAccountSetId();
        List<ErpInventoryCostDO> records = inventoryCostMapper.selectListByAccountSetIdAndPeriod(accountSetId, period);
        if (records.isEmpty() || records.stream().noneMatch(o -> o.getFmsVoucherId() != null)) {
            throw exception(ERP_FMS_COST_NOT_GENERATED);
        }
        Long loginUserId = userId != null ? userId : getLoginUserId();
        Long voucherId = records.stream().map(ErpInventoryCostDO::getFmsVoucherId)
                .filter(java.util.Objects::nonNull).findFirst().orElse(null);
        if (voucherId != null) {
            erpFmsIntegrationService.validateAndCleanupVoucherBeforeUnapprove(accountSetId, voucherId, loginUserId);
        }
        // 删除本期间全部成本记录（反结转后若要重新结转，会重新计算）
        inventoryCostMapper.deleteByIds(cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertList(
                records, ErpInventoryCostDO::getId));
    }

    @Override
    public List<ErpInventoryCostDO> getInventoryCostList(String period) {
        Long accountSetId = erpFmsIntegrationService.getBusinessAccountSetId();
        return inventoryCostMapper.selectListByAccountSetIdAndPeriod(accountSetId, period);
    }


}
