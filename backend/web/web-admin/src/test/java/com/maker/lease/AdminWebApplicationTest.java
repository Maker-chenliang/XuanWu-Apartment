package com.maker.lease;

import com.maker.lease.web.admin.controller.system.SystemUserController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(classes = AdminWebApplication.class)
@ActiveProfiles("test")
public class AdminWebApplicationTest {

    @Autowired
    private ApplicationContext context;

    @Test
    void testAdminApplication() {

        // 验证容器是否正常加载
        assertNotNull(context);

        // 验证管理端员工控制器是否加载
        assertNotNull(context.getBean(SystemUserController.class));

        // 验证租客端专属组件没有加载
        assertFalse(context.containsBean("browsingHistoryController"));

        System.out.println("管理端启动类测试通过");
    }
}