package cn.iocoder.yudao.module.erp.controller.admin.finance.vo.integration;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Schema(description = "管理后台 - ERP-FMS 联动辅助查询 Response VO")
@Data
public class ErpFmsIntegrationHelperRespVO {

    @Schema(description = "进销存默认记账账套编号；未配置时为空，此时无法选择科目，需要先去 FMS 财务参数里配置", example = "1")
    private Long accountSetId;

    @Schema(description = "该账套下的末级会计科目精简列表，供科目映射下拉选择使用")
    private List<Subject> subjects;

    @Data
    public static class Subject {

        @Schema(description = "科目编号", example = "15")
        private Long id;

        @Schema(description = "科目编码", example = "140501")
        private String code;

        @Schema(description = "科目名称", example = "库存商品")
        private String name;

    }

}
