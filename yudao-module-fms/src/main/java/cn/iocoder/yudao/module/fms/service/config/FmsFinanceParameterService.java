package cn.iocoder.yudao.module.fms.service.config;

import cn.iocoder.yudao.module.fms.controller.admin.config.vo.accountset.FmsAccountSetInitializeReqVO;
import cn.iocoder.yudao.module.fms.controller.admin.config.vo.financeparameter.FmsErpIntegrationSettingRespVO;
import cn.iocoder.yudao.module.fms.controller.admin.config.vo.financeparameter.FmsErpIntegrationSettingUpdateReqVO;
import cn.iocoder.yudao.module.fms.controller.admin.config.vo.financeparameter.FmsFinanceParameterUpdateReqVO;
import cn.iocoder.yudao.module.fms.dal.dataobject.config.FmsFinanceParameterDO;

/**
 * FMS 财务参数 Service 接口
 *
 * @author 芋道源码
 */
public interface FmsFinanceParameterService {

    /**
     * 初始化财务参数
     *
     * @param accountSetId 账套编号
     * @param initializeReqVO 账套初始化信息
     */
    void initializeFinanceParameter(Long accountSetId, FmsAccountSetInitializeReqVO initializeReqVO);

    /**
     * 获得财务参数
     *
     * @param accountSetId 账套编号
     * @param userId 用户编号
     * @return 财务参数
     */
    FmsFinanceParameterDO getFinanceParameter(Long accountSetId, Long userId);

    /**
     * 获得财务参数
     *
     * @param accountSetId 账套编号
     * @return 财务参数
     */
    FmsFinanceParameterDO getFinanceParameter(Long accountSetId);

    /**
     * 将标准科目编码转换为账套实际科目编码
     *
     * @param standardCode 标准科目编码
     * @param subjectCodeRule 科目编码规则
     * @return 账套实际科目编码
     */
    String convertStandardSubjectCode(String standardCode, String subjectCodeRule);

    /**
     * 更新财务参数
     *
     * @param updateReqVO 更新信息
     * @param userId 用户编号
     */
    void updateFinanceParameter(FmsFinanceParameterUpdateReqVO updateReqVO, Long userId);

    /**
     * 获得进销存默认记账账套编号（用于 ERP 没有账套概念、只有租户时，确定应归属哪个账套记账）
     *
     * 按当前租户查本表所有账套的财务参数，取配置了该字段的那一行。
     * 未配置时返回 null，调用方自行决定是否报错。
     *
     * @return 默认记账账套编号，未配置时为 null
     */
    Long getDefaultBusinessAccountSetId();

    /**
     * 获得指定账套的 ERP 联动设置（全局开关、默认账套、默认存货/收入/现金折扣科目）
     *
     * @param accountSetId 账套编号
     * @param userId 用户编号
     * @return ERP 联动设置
     */
    FmsErpIntegrationSettingRespVO getErpIntegrationSetting(Long accountSetId, Long userId);

    /**
     * 更新 ERP 联动设置：与 {@link #updateFinanceParameter} 分开，互不影响对方未维护的字段
     * （会计制度、科目层级等页面不会碰 ERP 联动字段，ERP 联动设置页面也不会碰会计制度等字段）
     *
     * @param updateReqVO 更新信息
     * @param userId 用户编号
     */
    void updateErpIntegrationSetting(FmsErpIntegrationSettingUpdateReqVO updateReqVO, Long userId);

}
