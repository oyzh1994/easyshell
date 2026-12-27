package cn.oyzh.easyshell.llm.session;
import java.util.Locale;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * LLMSessionContextTest 测试类。
 *
 * @author oyzh
 * @since 2026-11-21
 */
public class LLMSessionContextTest {

    /**
     * 执行buildsAuthoritative上下文From会话Tab处理
     */
    @Test
    public void buildsAuthoritativeContextFromSessionTab() {
        LLMSessionTab tab = new LLMSessionTab("tab-1", "server-a");
        tab.setType("ssh");
        tab.setHost("10.0.0.12");
        tab.setPort(22);
        tab.setUser("root");

        LLMSessionContext context = LLMSessionContext.from(tab);
        String prompt = context.promptText();

        assertTrue(context.available());
        assertTrue(prompt.contains("name: server-a"));
        assertTrue(prompt.contains("host: 10.0.0.12"));
        assertTrue(prompt.contains("port: 22"));
        assertTrue(prompt.contains("user: root"));
        assertTrue(prompt.contains("defaultTarget: the currently bound ssh session"));
        assertTrue(prompt.contains("Do not infer the target from timezone"));
        assertFalse(prompt.toLowerCase(Locale.ROOT).contains("password"));
    }

    /**
     * 执行local会话TargetsLocalMachine处理
     */
    @Test
    public void localSessionTargetsTheLocalMachine() {
        LLMSessionContext context = new LLMSessionContext(
                "local-1", "Local", "local", "", null, "developer");

        assertEquals("local", context.type());
        assertTrue(context.promptText().contains(
                "defaultTarget: the local machine running EasyShell"));
    }
}
