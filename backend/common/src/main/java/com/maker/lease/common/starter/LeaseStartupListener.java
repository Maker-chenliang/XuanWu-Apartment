package com.maker.lease.common.starter;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.core.env.Environment;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.connection.RedisConnectionFactory;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/** 两端共用的启动监听器，在应用就绪后报告实际端口、启动耗时和 Redis 连接状态。 */
@Slf4j
public class LeaseStartupListener implements ApplicationListener<ApplicationReadyEvent> {

    @Override
    public void onApplicationEvent(ApplicationReadyEvent event) {
        Environment environment = event.getApplicationContext().getEnvironment();
        String port = environment.getProperty("local.server.port");
        if (port == null) {
            // 非 Web 测试上下文没有监听端口，也无需探测外部服务。
            return;
        }

        String protocol = environment.getProperty("server.ssl.enabled", Boolean.class, false) ? "https" : "http";
        String contextPath = environment.getProperty("server.servlet.context-path", "");
        String docs = protocol + "://localhost:" + port + ("/".equals(contextPath) ? "" : contextPath) + "/doc.html";
        RedisConnectionFactory factory = event.getApplicationContext().getBean(RedisConnectionFactory.class);
        log.info("{} 启动成功，服务端口：{}，启动耗时：{} ms，接口文档：{}",
                environment.getProperty("spring.application.name"), port, event.getTimeTaken().toMillis(), docs);

        // 探测只发送 PING。限制等待时间，避免 Redis 不可用时拖住应用启动或改变业务连接超时。
        try {
            boolean available = CompletableFuture.supplyAsync(() -> ping(factory))
                    .orTimeout(3, TimeUnit.SECONDS)
                    .join();
            if (available) {
                log.info("Redis 连接正常");
            } else {
                log.warn("Redis 未返回 PONG");
            }
        } catch (CompletionException ex) {
            log.warn("Redis 连接检查{}，请检查服务和连接配置",
                    ex.getCause() instanceof TimeoutException ? "超时" : "失败");
        }
    }

    private boolean ping(RedisConnectionFactory factory) {
        try (RedisConnection connection = factory.getConnection()) {
            return "PONG".equalsIgnoreCase(connection.ping());
        }
    }
}
