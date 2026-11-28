package cn.iocoder.yudao.module.fms.controller.admin.salary.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "管理后台 - FMS 工资项目 Response VO")
@Data
public class FmsSalaryItemRespVO {

    @Schema(description = "编号", example = "1")
    private Long id;

    @Schema(description = "项目编码", example = "BASE_SALARY")
    private String code;

    @Schema(description = "项目名称", example = "基本工资")
    private String name;

    @Schema(description = "类别：1 应发项 2 扣款项", example = "1")
    private Integer category;

    @Schema(description = "取值方式：1 手工录入 2 系统计算", example = "1")
    private Integer calcType;

    @Schema(description = "是否计入个税计税基数", example = "true")
    private Boolean taxable;

    @Schema(description = "对应会计科目编号", example = "1")
    private Long subjectId;

    @Schema(description = "对应会计科目名称", example = "管理费用-工资")
    private String subjectName;

    @Schema(description = "排序", example = "1")
    private Integer sort;

    @Schema(description = "状态：0 启用 1 停用", example = "0")
    private Integer status;

    @Schema(description = "备注")
    private String remark;

}
