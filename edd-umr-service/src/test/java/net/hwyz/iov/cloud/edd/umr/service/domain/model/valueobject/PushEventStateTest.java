package net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class PushEventStateTest {

    @Test
    @DisplayName("四个终态映射事件类型与模板代码一致")
    void terminalMapping() {
        assertEquals("REMOTE_OPERATION_SUCCEEDED", PushEventState.ofTerminal("SUCCEEDED").getEventType());
        assertEquals("REMOTE_OPERATION_PARTIAL", PushEventState.ofTerminal("PARTIAL").getEventType());
        assertEquals("REMOTE_OPERATION_FAILED", PushEventState.ofTerminal("FAILED").getEventType());
        assertEquals("REMOTE_OPERATION_TIMED_OUT", PushEventState.ofTerminal("TIMED_OUT").getEventType());
        assertEquals("REMOTE_OPERATION_SUCCEEDED", PushEventState.SUCCEEDED.templateCode());
    }

    @Test
    @DisplayName("非终态与未知状态拒绝")
    void nonTerminalRejected() {
        assertNull(PushEventState.ofTerminal("PENDING"));
        assertNull(PushEventState.ofTerminal("ACCEPTED"));
        assertNull(PushEventState.ofTerminal("QUEUED"));
        assertNull(PushEventState.ofTerminal("EXECUTING"));
        assertNull(PushEventState.ofTerminal("IN_PROGRESS"));
        assertNull(PushEventState.ofTerminal("UNKNOWN"));
        assertNull(PushEventState.ofTerminal(null));
    }

    @Test
    @DisplayName("投递状态解析")
    void pushStateParsing() {
        assertEquals(PushState.PENDING, PushState.of("PENDING"));
        assertEquals(PushState.SENT, PushState.of("SENT"));
        assertEquals(PushState.FAILED, PushState.of("FAILED"));
        assertNull(PushState.of("OTHER"));
    }

}
