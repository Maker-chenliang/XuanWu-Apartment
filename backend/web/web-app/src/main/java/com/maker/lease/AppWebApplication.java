package com.maker.lease;

import com.maker.lease.common.starter.LeaseInitializer;
import com.maker.lease.common.starter.LeaseStartupListener;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.scheduling.annotation.EnableAsync;

/** 玄武公寓租客业务服务入口。 */
@EnableCaching
@EnableAsync
// 仅扫描租客端业务组件和两端共用的配置、工具组件。
@SpringBootApplication(scanBasePackages = {
        "com.maker.lease.web.app",
        "com.maker.lease.common"
})
public class AppWebApplication {

    public static void main(String[] args) {
        new SpringApplicationBuilder(AppWebApplication.class) // 1. 创建Spring Boot启动构建器
                .initializers(new LeaseInitializer()) // 2. 注册上下文初始化器
                .listeners(new LeaseStartupListener()) // 3. 注册启动监听器
                .run(args); // 4. 启动项目
    }
}
