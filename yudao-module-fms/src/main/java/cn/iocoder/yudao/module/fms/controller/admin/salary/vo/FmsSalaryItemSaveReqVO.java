package cn.iocoder.yudao.module.fms.controller.admin.salary.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Schema(description = "管理后台 - FMS 工资项目保存 Request VO")
@Data
public class FmsSalaryItemSaveReqVO {

    @Schema(description = "编号，修改时必填", example = "1")
    private Long id;

    @Schema(description = "账套编号", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "账套编号不能为空")
    private Long accountSetId;

    @Schema(description = "项目编码，新增时不填则自动生成", example = "BASE_SALARY")
    @Size(max = 32, message = "项目编码不能超过 32 个字")
    private String code;

    @Schema(description = "项目名称", requiredMode = Schema.RequiredMode.REQUIRED, example = "基本工资")
    @NotBlank(message = "项目名称不能为空")
    @Size(max = 64, message = "项目名称不能超过 64 个字")
    private String name;

    @Schema(description = "类别：1 应发项 2 扣款项", requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    @NotNull(message = "类别不能为空")
    private Integer category;

    @Schema(description = "取值方式：1 手工录入 2 系统计算，新增默认手工录入", example = "1")
    private Integer calcType;

    @Schema(description = "是否计入个税计税基数，仅应发项有意义，默认 true", example = "true")
    private Boolean taxable;

    @Schema(description = "对应会计科目编号", example = "1")
    private Long subjectId;

    @Schema(description = "排序，默认 0", example = "1")
    private Integer sort;

    @Schema(description = "状态：0 启用 1 停用，默认 0", example = "0")
    private Integer status;

    @Schema(description = "备注")
    @Size(max = 255, message = "备注不能超过 255 个字")
    private String remark;

}
