package cn.iocoder.yudao.module.fms.controller.admin.config.vo.financeparameter;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Schema(description = "管理后台 - FMS ERP联动设置更新 Request VO")
@Data
public class FmsErpIntegrationSettingUpdateReqVO {

    @Schema(description = "账套编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "1024")
    @NotNull(message = "账套编号不能为空")
    private Long accountSetId;

    @Schema(description = "ERP单据审核后是否自动生成FMS凭证的全局开关", requiredMode = Schema.RequiredMode.REQUIRED, example = "true")
    @NotNull(message = "全局开关不能为空")
    private Boolean erpAutoVoucherEnabled;

    @Schema(description = "进销存默认记账账套编号；ERP没有账套概念，按租户确定归属哪个账套记账时使用", example = "1")
    private Long defaultBusinessAccountSetId;

    @Schema(description = "默认存货科目编号；产品分类未配置存货科目映射时回退使用", example = "15")
    private Long erpDefaultInventorySubjectId;

    @Schema(description = "默认主营业务收入科目编号；销售出库生成凭证的收入分录使用", example = "75")
    private Long erpDefaultIncomeSubjectId;

    @Schema(description = "现金折扣默认科目编号；付款单/收款单存在优惠金额时使用", example = "111")
    private Long erpDefaultCashDiscountSubjectId;

    @Schema(description = "默认主营业务成本科目编号；存货成本结转时使用", example = "79")
    private Long erpDefaultCostSubjectId;

}
