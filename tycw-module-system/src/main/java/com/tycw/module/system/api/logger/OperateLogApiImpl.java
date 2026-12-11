package com.tycw.module.system.api.logger;

import com.tycw.framework.common.pojo.PageResult;
import com.tycw.framework.common.util.object.BeanUtils;
import com.tycw.framework.common.biz.system.logger.dto.OperateLogCreateReqDTO;
import com.tycw.module.system.api.logger.dto.OperateLogPageReqDTO;
import com.tycw.module.system.api.logger.dto.OperateLogRespDTO;
import com.tycw.module.system.dal.dataobject.logger.OperateLogDO;
import com.tycw.module.system.service.logger.OperateLogService;
import org.dromara.core.trans.anno.TransMethodResult;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

/**
 * 操作日志 API 实现类
 *
 * @author 通用财务
 */
@Service
@Validated
public class OperateLogApiImpl implements OperateLogApi {

    @Resource
    private OperateLogService operateLogService;

    @Override
    public void createOperateLog(OperateLogCreateReqDTO createReqDTO) {
        operateLogService.createOperateLog(createReqDTO);
    }

    @Override
    @TransMethodResult
    public PageResult<OperateLogRespDTO> getOperateLogPage(OperateLogPageReqDTO pageReqDTO) {
        PageResult<OperateLogDO> operateLogPage = operateLogService.getOperateLogPage(pageReqDTO);
        return BeanUtils.toBean(operateLogPage, OperateLogRespDTO.class);
    }

}
