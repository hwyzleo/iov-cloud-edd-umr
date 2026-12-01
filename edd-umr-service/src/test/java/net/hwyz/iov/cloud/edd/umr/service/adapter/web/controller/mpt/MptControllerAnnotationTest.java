package net.hwyz.iov.cloud.edd.umr.service.adapter.web.controller.mpt;

import net.hwyz.iov.cloud.edd.umr.service.adapter.web.vo.MptTemplateVo;
import net.hwyz.iov.cloud.framework.audit.annotation.Log;
import net.hwyz.iov.cloud.framework.security.annotation.RequiresPermissions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.GetMapping;

import java.lang.reflect.Method;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MptControllerAnnotationTest {

    @Test
    @DisplayName("模板写操作具备审计注解且排除 msgConfig 原文")
    void templateWriteAudited() throws Exception {
        Method add = MptTemplateController.class.getMethod("add", MptTemplateVo.class);
        Log addLog = add.getAnnotation(Log.class);
        assertNotNull(addLog);
        assertTrue(Arrays.asList(addLog.excludeParamNames()).contains("msgConfig"));

        Method edit = MptTemplateController.class.getMethod("edit", MptTemplateVo.class);
        Log editLog = edit.getAnnotation(Log.class);
        assertNotNull(editLog);
        assertTrue(Arrays.asList(editLog.excludeParamNames()).contains("msgConfig"));

        Method remove = MptTemplateController.class.getMethod("remove", Long[].class);
        assertNotNull(remove.getAnnotation(Log.class));
    }

    @Test
    @DisplayName("模板管理权限点符合设计")
    void templatePermissions() throws Exception {
        assertPermission(MptTemplateController.class.getMethod("page",
                net.hwyz.iov.cloud.edd.umr.service.adapter.web.vo.MptTemplateQueryVo.class), "umr:template:list");
        assertPermission(MptTemplateController.class.getMethod("getInfo", Long.class), "umr:template:list");
        assertPermission(MptTemplateController.class.getMethod("add", MptTemplateVo.class), "umr:template:add");
        assertPermission(MptTemplateController.class.getMethod("edit", MptTemplateVo.class), "umr:template:edit");
        assertPermission(MptTemplateController.class.getMethod("remove", Long[].class), "umr:template:remove");
        assertPermission(MptTemplateController.class.getMethod("testPush", Long.class,
                net.hwyz.iov.cloud.edd.umr.service.adapter.web.vo.MptTestPushVo.class), "umr:template:test");
        assertPermission(MptPushRecordController.class.getMethod("page",
                net.hwyz.iov.cloud.edd.umr.service.adapter.web.vo.MptPushRecordQueryVo.class),
                "umr:push-record:list");
        assertPermission(MptPushRecordController.class.getMethod("getInfo", Long.class),
                "umr:push-record:list");
    }

    @Test
    @DisplayName("投递记录详情映射 GET /{id}")
    void pushRecordDetailMapping() throws Exception {
        Method getInfo = MptPushRecordController.class.getMethod("getInfo", Long.class);
        GetMapping mapping = getInfo.getAnnotation(GetMapping.class);
        assertNotNull(mapping);
        assertTrue(Arrays.asList(mapping.value()).contains("/{id}"));
    }

    private void assertPermission(Method method, String permission) {
        RequiresPermissions annotation = method.getAnnotation(RequiresPermissions.class);
        assertNotNull(annotation);
        assertTrue(Arrays.asList(annotation.value()).contains(permission));
    }

}
