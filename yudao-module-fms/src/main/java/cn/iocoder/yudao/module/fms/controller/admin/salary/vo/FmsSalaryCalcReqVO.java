package cn.iocoder.yudao.module.fms.controller.admin.salary.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Schema(description = "管理后台 - FMS 核算工资 Request VO")
@Data
public class FmsSalaryCalcReqVO {

    @Schema(description = "账套编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "账套编号不能为空")
    private Long accountSetId;

    @Schema(description = "所属月份 yyyy-MM", requiredMode = Schema.RequiredMode.REQUIRED, example = "2027-01")
    @NotBlank(message = "所属月份不能为空")
    @Pattern(regexp = "\\d{4}-\\d{2}", message = "所属月份格式应为 yyyy-MM")
    private String period;

    @Schema(description = "每个员工每个手工录入项目的取值，system 计算项（五险一金、个税）不需要传")
    private List<EmployeeItem> employeeItems;

    @Schema(description = "员工本月手工录入项取值")
    @Data
    public static class EmployeeItem {

        @Schema(description = "员工薪酬档案编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
        @NotNull(message = "员工编号不能为空")
        private Long employeeId;

        @Schema(description = "各手工录入工资项目的取值")
        private List<ItemValue> items;

    }

    @Schema(description = "工资项目取值")
    @Data
    public static class ItemValue {

        @Schema(description = "工资项目编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
        @NotNull(message = "工资项目编号不能为空")
        private Long itemId;

        @Schema(description = "金额", requiredMode = Schema.RequiredMode.REQUIRED, example = "8000.00")
        @NotNull(message = "金额不能为空")
        private BigDecimal amount;

    }

}
