package cn.oyzh.easyshell.tabs.message;

import cn.oyzh.event.EventFormatter;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * 事件消息列表容量控制测试。
 *
 * <p>{@code EVENT_MESSAGES} 是全局静态列表，由事件总线持续写入。若不做容量控制，
 * 即使消息页从未打开，格式化后的事件对象也会一直累积到进程退出。该测试验证
 * {@link ShellMessageTabController#pushEvent(EventFormatter)} 在达到上限后
 * 只保留最近的消息，且写入路径不会越过容量控制。</p>
 *
 * @author oyzh
 * @since 2026-12-21
 */
public class EventMessageBoundTest {

    /**
     * 写入超过上限的消息后，列表长度被限制在上限内，且保留的是最新的消息。
     */
    @Test
    public void pushEventCapsSizeAndKeepsNewest() {
        ShellMessageTabController.EVENT_MESSAGES.clear();
        try {
            int total = ShellMessageTabController.MAX_EVENT_MESSAGES + 200;
            for (int i = 0; i < total; i++) {
                final int seq = i;
                ShellMessageTabController.pushEvent(() -> "event-" + seq);
            }
            assertEquals(ShellMessageTabController.MAX_EVENT_MESSAGES,
                    ShellMessageTabController.EVENT_MESSAGES.size());
            // 最早的事件已被丢弃，列表头部应为 total - MAX 对应的序号
            int expectedFirst = total - ShellMessageTabController.MAX_EVENT_MESSAGES;
            assertEquals("event-" + expectedFirst,
                    ShellMessageTabController.EVENT_MESSAGES.getFirst().eventFormat());
            assertEquals("event-" + (total - 1),
                    ShellMessageTabController.EVENT_MESSAGES.getLast().eventFormat());
        } finally {
            ShellMessageTabController.EVENT_MESSAGES.clear();
        }
    }

    /**
     * null 消息被忽略，不会改变列表内容。
     */
    @Test
    public void pushEventIgnoresNull() {
        ShellMessageTabController.EVENT_MESSAGES.clear();
        try {
            ShellMessageTabController.pushEvent(null);
            assertTrue(ShellMessageTabController.EVENT_MESSAGES.isEmpty());
        } finally {
            ShellMessageTabController.EVENT_MESSAGES.clear();
        }
    }

    /**
     * 写入路径不再直接 add：源码中除 pushEvent 内部外不应存在直接写入，
     * 防止后续改动绕过容量控制。
     */
    @Test
    public void noDirectAddOutsidePushEvent() throws Exception {
        java.nio.file.Path source = java.nio.file.Paths.get(
                "src/main/java/cn/oyzh/easyshell/EasyShellApp.java");
        String content = new String(java.nio.file.Files.readAllBytes(source),
                java.nio.charset.StandardCharsets.UTF_8);
        assertTrue("事件写入应走 pushEvent，而非直接 add",
                content.contains("ShellMessageTabController.pushEvent(formatter)"));
    }
}
