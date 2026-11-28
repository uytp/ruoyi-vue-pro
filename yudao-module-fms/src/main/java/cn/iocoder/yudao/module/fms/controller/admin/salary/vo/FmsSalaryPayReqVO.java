package cn.iocoder.yudao.module.fms.controller.admin.salary.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Schema(description = "管理后台 - FMS 发放工资 Request VO")
@Data
public class FmsSalaryPayReqVO {

    @Schema(description = "账套编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "账套编号不能为空")
    private Long accountSetId;

    @Schema(description = "所属月份 yyyy-MM", requiredMode = Schema.RequiredMode.REQUIRED, example = "2027-01")
    @NotBlank(message = "所属月份不能为空")
    @Pattern(regexp = "\\d{4}-\\d{2}", message = "所属月份格式应为 yyyy-MM")
    private String period;

    @Schema(description = "发放工资用的银行存款/库存现金科目编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "发放科目不能为空")
    private Long paySubjectId;

}
