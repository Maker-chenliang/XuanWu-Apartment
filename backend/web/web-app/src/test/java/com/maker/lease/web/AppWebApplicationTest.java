package com.maker.lease;

import com.maker.lease.web.app.controller.room.RoomController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(classes = AppWebApplication.class)
@ActiveProfiles("test")
public class AppWebApplicationTest {

    @Autowired
    private ApplicationContext context;

    @Test
    void testAppApplication() {

        // 验证容器是否正常加载
        assertNotNull(context);

        // 验证租客端房间控制器是否加载
        assertNotNull(context.getBean(RoomController.class));

        // 验证管理端专属组件没有加载
        assertFalse(context.containsBean("systemUserController"));

        System.out.println("租客端启动类测试通过");
    }
}