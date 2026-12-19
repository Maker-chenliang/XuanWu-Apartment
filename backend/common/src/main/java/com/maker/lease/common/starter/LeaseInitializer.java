package com.maker.lease.common.starter;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.ConfigurableEnvironment;

/**
 * 在容器刷新前读取 Spring Boot 已合并的配置，此阶段还不能使用业务 Bean。
 * 启动前读取配置并打印出来
 */
@Slf4j
public class LeaseInitializer implements ApplicationContextInitializer<ConfigurableApplicationContext> {

    @Override
    public void initialize(ConfigurableApplicationContext context) {
        ConfigurableEnvironment environment = context.getEnvironment();
        String[] profiles = environment.getActiveProfiles();
        if (profiles.length == 0) {
            profiles = environment.getDefaultProfiles();
        }


        log.info("正在初始化 {}，运行环境：{}，配置端口：{}，Redis 数据库：{}",
                environment.getProperty("spring.application.name"),
                String.join(", ", profiles),
                environment.getProperty("server.port", "8080"),
                environment.getProperty("spring.data.redis.database", "0"));
    }
}
