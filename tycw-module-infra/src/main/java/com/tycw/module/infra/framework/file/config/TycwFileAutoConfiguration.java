package com.tycw.module.infra.framework.file.config;

import com.tycw.module.infra.framework.file.core.client.FileClientFactory;
import com.tycw.module.infra.framework.file.core.client.FileClientFactoryImpl;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 文件配置类
 *
 * @author 通用财务
 */
@Configuration(proxyBeanMethods = false)
public class TycwFileAutoConfiguration {

    @Bean
    public FileClientFactory fileClientFactory() {
        return new FileClientFactoryImpl();
    }

}
