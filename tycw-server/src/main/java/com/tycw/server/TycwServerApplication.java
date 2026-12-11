package com.tycw.server;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 项目的启动类
 *
 * 如果你碰到启动的问题，请认真阅读  文章
 * 如果你碰到启动的问题，请认真阅读  文章
 * 如果你碰到启动的问题，请认真阅读  文章
 *
 * @author 通用财务
 */
@SuppressWarnings("SpringComponentScan") // 忽略 IDEA 无法识别 ${tycw.info.base-package}
@SpringBootApplication(scanBasePackages = {"${tycw.info.base-package}.server", "${tycw.info.base-package}.module"})
public class TycwServerApplication {

    public static void main(String[] args) {
        // 如果你碰到启动的问题，请认真阅读  文章
        // 如果你碰到启动的问题，请认真阅读  文章
        // 如果你碰到启动的问题，请认真阅读  文章

        SpringApplication.run(TycwServerApplication.class, args);
//        new SpringApplicationBuilder(TycwServerApplication.class)
//                .applicationStartup(new BufferingApplicationStartup(20480))
//                .run(args);

        // 如果你碰到启动的问题，请认真阅读  文章
        // 如果你碰到启动的问题，请认真阅读  文章
        // 如果你碰到启动的问题，请认真阅读  文章
    }

}
