package net.hwyz.iov.cloud.edd.umr.service.adapter.web.controller.mpt;

import jakarta.servlet.http.HttpServletRequest;
import net.hwyz.iov.cloud.edd.umr.service.adapter.web.vo.MptMessageCategoryQueryVo;
import net.hwyz.iov.cloud.edd.umr.service.adapter.web.vo.MptMessageCategoryVo;
import net.hwyz.iov.cloud.edd.umr.service.adapter.web.vo.MptMessageQueryVo;
import net.hwyz.iov.cloud.edd.umr.service.adapter.web.vo.MptMessageRecordQueryVo;
import net.hwyz.iov.cloud.edd.umr.service.adapter.web.vo.MptMessageVo;
import net.hwyz.iov.cloud.framework.audit.annotation.Log;
import net.hwyz.iov.cloud.framework.security.annotation.RequiresPermissions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;

import java.lang.reflect.Method;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 消息中心 MPT 接口权限点、审计注解与路径映射测试。
 *
 * @author hwyz_leo
 */
class MptMessageControllerAnnotationTest {

    @Test
    @DisplayName("分类接口权限点符合设计且写操作有审计")
    void categoryPermissionsAndAudit() throws Exception {
        assertPermission(MessageCategoryController.class.getMethod("page", MptMessageCategoryQueryVo.class),
                "umr:message-category:list");
        assertPermission(MessageCategoryController.class.getMethod("getInfo", Long.class),
                "umr:message-category:list");
        Method add = MessageCategoryController.class.getMethod("add", MptMessageCategoryVo.class);
        assertPermission(add, "umr:message-category:add");
        assertNotNull(add.getAnnotation(Log.class));
        Method edit = MessageCategoryController.class.getMethod("edit", MptMessageCategoryVo.class);
        assertPermission(edit, "umr:message-category:edit");
        assertNotNull(edit.getAnnotation(Log.class));
        Method remove = MessageCategoryController.class.getMethod("remove", Long[].class);
        assertPermission(remove, "umr:message-category:remove");
        assertNotNull(remove.getAnnotation(Log.class));
    }

    @Test
    @DisplayName("消息接口权限点符合设计且写操作有审计")
    void messagePermissionsAndAudit() throws Exception {
        assertPermission(MessageMgmtController.class.getMethod("page", MptMessageQueryVo.class),
                "umr:message:list");
        assertPermission(MessageMgmtController.class.getMethod("getInfo", Long.class),
                "umr:message:list");

        Method add = MessageMgmtController.class.getMethod("add", MptMessageVo.class);
        assertPermission(add, "umr:message:add");
        Log addLog = add.getAnnotation(Log.class);
        assertNotNull(addLog);
        assertTrue(Arrays.asList(addLog.excludeParamNames()).contains("params"));
        assertTrue(Arrays.asList(addLog.excludeParamNames()).contains("bizParams"));
        Method edit = MessageMgmtController.class.getMethod("edit", MptMessageVo.class);
        assertPermission(edit, "umr:message:edit");
        Log editLog = edit.getAnnotation(Log.class);
        assertNotNull(editLog);
        assertTrue(Arrays.asList(editLog.excludeParamNames()).contains("params"));

        Method publish = MessageMgmtController.class.getMethod("publish", Long.class, Integer.class);
        assertPermission(publish, "umr:message:publish");
        assertNotNull(publish.getAnnotation(Log.class));
        assertTrue(Arrays.asList(publish.getAnnotation(PostMapping.class).value()).contains("/{id}/publish"));

        Method revoke = MessageMgmtController.class.getMethod("revoke", Long.class, Integer.class);
        assertPermission(revoke, "umr:message:publish");
        assertNotNull(revoke.getAnnotation(Log.class));
        assertTrue(Arrays.asList(revoke.getAnnotation(PostMapping.class).value()).contains("/{id}/revoke"));

        Method remove = MessageMgmtController.class.getMethod("remove", Long[].class);
        assertPermission(remove, "umr:message:remove");
        assertNotNull(remove.getAnnotation(Log.class));

        assertPermission(MessageRecordController.class.getMethod("page", MptMessageRecordQueryVo.class),
                "umr:message-record:list");
    }

    @Test
    @DisplayName("APP 接口路径与免权限注解")
    void mobileMappings() throws Exception {
        Method page = net.hwyz.iov.cloud.edd.umr.service.adapter.web.controller.mobile.MessageMobileController.class
                .getMethod("page", String.class, Integer.class, String.class, HttpServletRequest.class);
        GetMapping mapping = page.getAnnotation(GetMapping.class);
        assertNotNull(mapping);
        assertTrue(Arrays.asList(mapping.value()).contains("/page"));
        assertTrue(page.getAnnotation(RequiresPermissions.class) == null);
    }

    private void assertPermission(Method method, String permission) {
        RequiresPermissions annotation = method.getAnnotation(RequiresPermissions.class);
        assertNotNull(annotation, method.getName());
        assertTrue(Arrays.asList(annotation.value()).contains(permission), method.getName());
    }

}
