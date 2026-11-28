package cn.iocoder.yudao.module.erp.service.finance.integration;

import cn.iocoder.yudao.module.fms.dal.dataobject.config.FmsSubjectDO;
import java.util.Map;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * ERP-FMS 财务联动 公共方法
 *
 * ERP 单据（采购入库、销售出库、付款单、收款单）审核后，通过本服务自动生成 FMS 记账凭证；
 * 反审核前，通过本服务校验凭证是否已过账。
 *
 * 背景：ERP 没有"账套"概念，只有租户；FMS 的科目/凭证/辅助核算都挂在账套下。
 * 因此所有方法内部都先通过 {@link #getBusinessAccountSetId()} 确定当前租户应归属的记账账套。
 *
 * @author 芋道源码
 */
public interface ErpFmsIntegrationService {

    /**
     * 全局开关是否开启：ERP 单据审核后是否自动生成 FMS 凭证
     *
     * 开关存放在 FMS 财务参数（当前租户的默认记账账套那一行）里，默认关闭。
     *
     * @return 是否开启
     */
    boolean isAutoVoucherEnabled();

    /**
     * 获得当前租户应归属的 FMS 记账账套编号
     *
     * 取自 FMS 财务参数里配置的"进销存默认记账账套"。未配置时抛出业务异常
     * {@code ERP_INTEGRATION_DEFAULT_ACCOUNT_SET_NOT_CONFIGURED}。
     *
     * @return 账套编号
     */
    Long getBusinessAccountSetId();

    /**
     * 获得当前租户应归属的 FMS 记账账套编号，未配置时返回 null（不抛异常）。
     *
     * 供前端下拉选择科目等查询场景使用：这类场景不该因为还没配置好联动就直接报错阻断页面，
     * 应该让前端自行判断 null 并提示"请先配置默认记账账套"。
     *
     * @return 账套编号，未配置时为 null
     */
    Long getBusinessAccountSetIdOrNull();

    /**
     * 按编码查找账套下的会计科目，查不到直接抛出业务异常（异常信息包含编码和科目名称）
     *
     * @param accountSetId 账套编号
     * @param code 科目编码，如 "1122"（应收账款）、"2202"（应付账款）
     * @param nameForError 找不到时异常信息里展示的科目名称
     * @return 会计科目
     */
    FmsSubjectDO getSubjectByCode(Long accountSetId, String code, String nameForError);

    /**
     * 按编号查找账套下的会计科目，查不到返回 null（不报错，用于已知 id 再次获取完整信息的场景，比如取 auxiliaryTypeIds）
     *
     * @param accountSetId 账套编号
     * @param subjectId 科目编号
     * @return 会计科目，查不到为 null
     */
    FmsSubjectDO getSubjectById(Long accountSetId, Long subjectId);

    /**
     * 若科目已启用指定类别（客户/供应商等）的辅助核算，返回该类别在账套中的辅助核算类别编号；
     * 未启用返回 null（调用方据此决定该分录是否要挂辅助核算）
     *
     * @param accountSetId 账套编号
     * @param subjectAuxiliaryTypeIds 科目已启用的辅助核算类别编号数组（取自 FmsSubjectDO#getAuxiliaryTypeIds()）
     * @param auxiliaryTypeEnumType 要判断的辅助核算类别枚举值，如 FmsAuxiliaryTypeEnum.SUPPLIER.getType()
     * @return 该类别在账套中的辅助核算类别编号，未启用则为 null
     */
    Long getAuxiliaryTypeIdIfSubjectEnabled(Long accountSetId, java.util.List<Long> subjectAuxiliaryTypeIds,
            Integer auxiliaryTypeEnumType);

    /**
     * 获得或创建"供应商"在 FMS 辅助核算里对应的辅助核算项目编号（透明无感，自动同步）
     *
     * 使用确定性编码 "ERP_S" + 供应商编号 保证同一个供应商只会关联同一条辅助核算项目，
     * 并发场景下依赖 fms_auxiliary_item 的唯一索引兜底防重：若插入时命中唯一约束冲突，
     * 转为查询已存在的那条记录直接复用，不会产生两条同编码记录。
     *
     * 若供应商已关联过辅助核算项目，且名称发生变化、且 FMS 侧名称未被手动改动过（与上次同步时的名称一致），
     * 则同步更新辅助核算项目的名称。
     *
     * @param accountSetId 账套编号
     * @param supplierId 供应商编号
     * @param supplierName 供应商名称
     * @return FMS 辅助核算项目编号
     */
    Long getOrCreateSupplierAuxiliaryItemId(Long accountSetId, Long supplierId, String supplierName, Long userId);

    /**
     * 获得或创建"客户"在 FMS 辅助核算里对应的辅助核算项目编号，逻辑同
     * {@link #getOrCreateSupplierAuxiliaryItemId(Long, Long, String)}
     *
     * @param accountSetId 账套编号
     * @param customerId 客户编号
     * @param customerName 客户名称
     * @return FMS 辅助核算项目编号
     */
    Long getOrCreateCustomerAuxiliaryItemId(Long accountSetId, Long customerId, String customerName, Long userId);

    /**
     * 获得或创建"产品"在 FMS 辅助核算里对应的"存货"类辅助核算项目编号，逻辑同
     * {@link #getOrCreateSupplierAuxiliaryItemId(Long, Long, String, Long)}
     *
     * @param accountSetId 账套编号
     * @param productId 产品编号
     * @param productName 产品名称
     * @param userId 用户编号
     * @return FMS 辅助核算项目编号
     */
    Long getOrCreateProductAuxiliaryItemId(Long accountSetId, Long productId, String productName, Long userId);

    /**
     * 生成凭证（封装凭证字选择、凭证号获取、凭证创建的公共流程）
     *
     * @param accountSetId 账套编号
     * @param voucherTime 凭证日期
     * @param entries 凭证分录列表（调用方自行保证借贷平衡）
     * @param userId 操作人用户编号
     * @return 生成的凭证编号
     */
    Long createVoucher(Long accountSetId, LocalDateTime voucherTime, List<EntryBO> entries, Long userId);

    /**
     * 若存在关联凭证，校验其是否已过账；已过账则抛出业务异常，阻止反审核。
     * 若凭证存在但未过账（仍是草稿），则删除该凭证。
     * 若不存在关联凭证（voucherId 为空），什么都不做。
     *
     * @param accountSetId 账套编号
     * @param voucherId 关联的 FMS 凭证编号，可能为空
     * @param userId 操作人用户编号
     */
    void validateAndCleanupVoucherBeforeUnapprove(Long accountSetId, Long voucherId, Long userId);

    /**
     * 将优惠/其他金额之类的"调整净额"，按 amounts 里各条目原金额占比分摊进去（原地修改 amounts 的值）。
     * 最后一条用减法得出尾差，保证分摊后合计与 adjustment 分毫不差，从而保证整张凭证借贷平衡。
     * 若所有条目金额均为 0（理论上不会出现，仅兜底），改为平均分摊。
     * 分摊后某个条目金额可能变为负数（调整金额过大时），调用方据此决定改记对方方向（如原本记借方，负数时改记贷方，金额取绝对值）。
     *
     * @param amounts 待分摊的原始金额表（key 由调用方自定义，如"科目+产品"组合），会被原地修改
     * @param adjustment 调整净额，正数表示增加，负数表示冲减
     * @param <K> key 类型
     */
    <K> void allocateAdjustment(Map<K, BigDecimal> amounts, BigDecimal adjustment);

    /**
     * 凭证分录业务对象，供 ERP 各单据组装分录时使用，避免直接依赖 FMS 的 Request VO
     */
    class EntryBO {

        /** 摘要 */
        private String digest;
        /** 科目编号 */
        private Long subjectId;
        /** 借方金额，不借方记录则传 0 */
        private BigDecimal debitAmount;
        /** 贷方金额，不贷方记录则传 0 */
        private BigDecimal creditAmount;
        /** 辅助核算类别编号，可为空 */
        private Long auxiliaryTypeId;
        /** 辅助核算项目编号，可为空 */
        private Long auxiliaryItemId;

        public static EntryBO of(String digest, Long subjectId, BigDecimal debitAmount, BigDecimal creditAmount) {
            EntryBO bo = new EntryBO();
            bo.digest = digest;
            bo.subjectId = subjectId;
            bo.debitAmount = debitAmount;
            bo.creditAmount = creditAmount;
            return bo;
        }

        public EntryBO withAuxiliary(Long auxiliaryTypeId, Long auxiliaryItemId) {
            this.auxiliaryTypeId = auxiliaryTypeId;
            this.auxiliaryItemId = auxiliaryItemId;
            return this;
        }

        public String getDigest() {
            return digest;
        }

        public Long getSubjectId() {
            return subjectId;
        }

        public BigDecimal getDebitAmount() {
            return debitAmount;
        }

        public BigDecimal getCreditAmount() {
            return creditAmount;
        }

        public Long getAuxiliaryTypeId() {
            return auxiliaryTypeId;
        }

        public Long getAuxiliaryItemId() {
            return auxiliaryItemId;
        }

    }

}
