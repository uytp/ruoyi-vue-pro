package cn.iocoder.yudao.module.erp.controller.admin.finance;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.erp.controller.admin.finance.vo.integration.ErpFmsIntegrationHelperRespVO;
import cn.iocoder.yudao.module.erp.controller.admin.finance.vo.integration.ErpInventoryCostReqVO;
import cn.iocoder.yudao.module.erp.controller.admin.finance.vo.integration.ErpInventoryCostRespVO;
import cn.iocoder.yudao.module.erp.dal.dataobject.finance.integration.ErpInventoryCostDO;
import cn.iocoder.yudao.module.erp.dal.dataobject.product.ErpProductDO;
import cn.iocoder.yudao.module.erp.service.finance.integration.ErpInventoryCostService;
import cn.iocoder.yudao.module.erp.service.finance.integration.ErpFmsIntegrationService;
import cn.iocoder.yudao.module.erp.service.product.ErpProductService;
import cn.iocoder.yudao.module.fms.dal.dataobject.config.FmsSubjectDO;
import cn.iocoder.yudao.module.fms.service.config.FmsSubjectService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;
import static cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils.getLoginUserId;

/**
 * ERP-FMS \u8054\u52a8\u8f85\u52a9\u67e5\u8be2\uff1a\u4e3a ERP \u524d\u7aef\u7684\u79d1\u76ee\u6620\u5c04\u4e0b\u62c9\u6846\u7b49\u573a\u666f\u63d0\u4f9b\u8f7b\u91cf\u67e5\u8be2\uff0c
 * \u4e0e\u300cFMS ERP\u8054\u52a8\u8bbe\u7f6e\u300d\u63a7\u5236\u5668\u5206\u5f00\uff1a\u8fd9\u91cc\u53ea\u662f\u67e5\u8be2\uff0c\u4e0d\u5199\u914d\u7f6e\u3002
 *
 * @author \u828b\u9053\u6e90\u7801
 */
@Tag(name = "\u7ba1\u7406\u540e\u53f0 - ERP-FMS \u8054\u52a8\u8f85\u52a9\u67e5\u8be2")
@RestController
@RequestMapping("/erp/finance-integration")
public class ErpFmsIntegrationController {

    @Resource
    private ErpFmsIntegrationService erpFmsIntegrationService;
    @Resource
    private FmsSubjectService subjectService;
    @Resource
    private ErpInventoryCostService inventoryCostService;
    @Resource
    private ErpProductService productService;

    @GetMapping("/get-helper")
    @Operation(summary = "\u83b7\u5f97\u79d1\u76ee\u6620\u5c04\u4e0b\u62c9\u6846\u8f85\u52a9\u6570\u636e\uff08\u8d26\u5957\u7f16\u53f7 + \u672b\u7ea7\u79d1\u76ee\u5217\u8868\uff09")
    public CommonResult<ErpFmsIntegrationHelperRespVO> getHelper() {
        ErpFmsIntegrationHelperRespVO respVO = new ErpFmsIntegrationHelperRespVO();
        Long accountSetId = erpFmsIntegrationService.getBusinessAccountSetIdOrNull();
        respVO.setAccountSetId(accountSetId);
        if (accountSetId == null) {
            respVO.setSubjects(Collections.emptyList());
            return success(respVO);
        }

        // \u53ea\u8fd4\u56de\u672b\u7ea7\u79d1\u76ee\uff1a\u672a\u88ab\u4efb\u4f55\u5176\u4ed6\u79d1\u76ee\u5f53\u4f5c parentId \u5f15\u7528\u7684\u5c31\u662f\u672b\u7ea7
        List<FmsSubjectDO> allSubjects = subjectService.getSubjectList(accountSetId, null, getLoginUserId());
        java.util.Set<Long> parentIds = allSubjects.stream().map(FmsSubjectDO::getParentId)
                .filter(id -> id != null && id != 0).collect(Collectors.toSet());
        List<ErpFmsIntegrationHelperRespVO.Subject> subjects = allSubjects.stream()
                .filter(subject -> !parentIds.contains(subject.getId()))
                .map(subject -> {
                    ErpFmsIntegrationHelperRespVO.Subject vo = new ErpFmsIntegrationHelperRespVO.Subject();
                    vo.setId(subject.getId());
                    vo.setCode(subject.getCode());
                    vo.setName(subject.getName());
                    return vo;
                }).collect(Collectors.toList());
        respVO.setSubjects(subjects);
        return success(respVO);
    }

    @PostMapping("/inventory-cost/generate")
    @Operation(summary = "结转指定会计期间的存货成本（全月一次加权平均法），并生成FMS凭证")
    public CommonResult<Long> generateInventoryCostVoucher(@Valid @RequestBody ErpInventoryCostReqVO reqVO) {
        return success(inventoryCostService.calculateAndGenerateCostVoucher(reqVO.getPeriod(), getLoginUserId()));
    }

    @PostMapping("/inventory-cost/cancel")
    @Operation(summary = "反结转指定会计期间的存货成本，清理/反审核对应的FMS凭证")
    public CommonResult<Boolean> cancelInventoryCostVoucher(@Valid @RequestBody ErpInventoryCostReqVO reqVO) {
        inventoryCostService.cancelCostVoucher(reqVO.getPeriod(), getLoginUserId());
        return success(true);
    }

    @GetMapping("/inventory-cost/list")
    @Operation(summary = "查询指定会计期间的存货成本结转明细列表")
    public CommonResult<List<ErpInventoryCostRespVO>> getInventoryCostList(@RequestParam("period") String period) {
        List<ErpInventoryCostDO> list = inventoryCostService.getInventoryCostList(period);
        Map<Long, ErpProductDO> productMap = new java.util.HashMap<>();
        list.forEach(o -> productMap.computeIfAbsent(o.getProductId(), productService::getProduct));
        return success(list.stream().map(o -> {
            ErpInventoryCostRespVO vo = new ErpInventoryCostRespVO();
            vo.setProductId(o.getProductId());
            ErpProductDO product = productMap.get(o.getProductId());
            vo.setProductName(product == null ? null : product.getName());
            vo.setPeriod(o.getPeriod()).setBeginCount(o.getBeginCount()).setBeginAmount(o.getBeginAmount())
                    .setInCount(o.getInCount()).setInAmount(o.getInAmount()).setOutCount(o.getOutCount())
                    .setAvgPrice(o.getAvgPrice()).setCostAmount(o.getCostAmount())
                    .setEndCount(o.getEndCount()).setEndAmount(o.getEndAmount()).setFmsVoucherId(o.getFmsVoucherId());
            return vo;
        }).collect(Collectors.toList()));
    }

}
