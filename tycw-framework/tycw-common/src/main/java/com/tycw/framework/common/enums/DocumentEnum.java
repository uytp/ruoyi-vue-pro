package com.tycw.framework.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 文档地址
 *
 * @author 通用财务
 */
@Getter
@AllArgsConstructor
public enum DocumentEnum {

    REDIS_INSTALL("https://gitee.com/zhijiantianya/tycw/issues/I4VCSJ", "Redis 安装文档"),
    TENANT("http://localhost", "SaaS 多租户文档");

    private final String url;
    private final String memo;

}
