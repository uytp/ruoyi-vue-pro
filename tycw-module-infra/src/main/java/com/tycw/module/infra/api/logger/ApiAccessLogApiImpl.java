package com.tycw.module.infra.api.logger;

import com.tycw.framework.common.biz.infra.logger.ApiAccessLogCommonApi;
import com.tycw.framework.common.biz.infra.logger.dto.ApiAccessLogCreateReqDTO;
import com.tycw.module.infra.service.logger.ApiAccessLogService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

/**
 * API 访问日志的 API 实现类
 *
 * @author 通用财务
 */
@Service
@Validated
public class ApiAccessLogApiImpl implements ApiAccessLogCommonApi {

    @Resource
    private ApiAccessLogService apiAccessLogService;

    @Override
    public void createApiAccessLog(ApiAccessLogCreateReqDTO createDTO) {
        apiAccessLogService.createApiAccessLog(createDTO);
    }

}
