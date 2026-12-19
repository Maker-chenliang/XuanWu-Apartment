package com.maker.lease;

import com.maker.lease.common.starter.LeaseInitializer;
import com.maker.lease.common.starter.LeaseStartupListener;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/** 玄武公寓后台管理服务入口 */
@EnableAsync
@EnableCaching
// 仅扫描管理端业务组件和两端共用的配置、工具组件。
@SpringBootApplication(scanBasePackages = {
        "com.maker.lease.web.admin",
        "com.maker.lease.common"
})
@EnableScheduling
public class AdminWebApplication {

    public static void main(String[] args) {
        // 将命令行参数交给 Spring Boot，支持 --spring.profiles.active=test 等启动选项。
        new SpringApplicationBuilder(AdminWebApplication.class)
                .initializers(new LeaseInitializer())
                .listeners(new LeaseStartupListener())
                .run(args);
    }
}
