package cn.oyzh.easyshell.login;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellLoginScript;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 登录脚本扩展字段存取测试。
 *
 * @author oyzh
 * @since 2026-12-21
 */
public class ShellLoginScriptOptionsTest {

    /**
     * 登录脚本可在连接扩展字段中完整往返
     */
    @Test
    public void scriptsRoundTripThroughExtras() {
        ShellConnect connect = new ShellConnect();
        assertTrue(ShellLoginScriptOptions.getScripts(connect).isEmpty());

        ShellLoginScript first = new ShellLoginScript();
        first.setPattern("login:");
        first.setContent("root");
        first.setRegex(true);
        first.setMatchCase(true);
        first.setWholeWord(true);
        first.setEnabled(false);
        first.setSendEnter(false);

        ShellLoginScript second = new ShellLoginScript();
        second.setContent("admin");
        ShellLoginScriptOptions.setScripts(connect, List.of(first, second));

        assertTrue(connect.containsExtra(ShellLoginScriptOptions.EXTRA_KEY));
        List<ShellLoginScript> loaded = ShellLoginScriptOptions.getScripts(connect);
        assertEquals(2, loaded.size());
        ShellLoginScript a = loaded.get(0);
        assertEquals("login:", a.getPattern());
        assertEquals("root", a.getContent());
        assertTrue(a.isRegex());
        assertTrue(a.isMatchCase());
        assertTrue(a.isWholeWord());
        assertFalse(a.isEnabled());
        assertFalse(a.isSendEnter());

        ShellLoginScript b = loaded.get(1);
        assertEquals("", b.getPattern());
        assertEquals("admin", b.getContent());
        assertTrue(b.isEnabled());
        assertTrue(b.isSendEnter());
    }


    /**
     * 多行发送内容可原样保存与读取，表格展示时换行符可见
     */
    @Test
    public void multiLineContentIsPreserved() {
        ShellConnect connect = new ShellConnect();
        ShellLoginScript script = new ShellLoginScript();
        script.setContent("line1\nline2\r\n\nline3");
        ShellLoginScriptOptions.setScripts(connect, List.of(script));
        List<ShellLoginScript> scripts = ShellLoginScriptOptions.getScripts(connect);
        assertEquals(1, scripts.size());
        assertEquals("line1\nline2\r\n\nline3", scripts.get(0).getContent());
        assertEquals("line1\\nline2\\n\\nline3", scripts.get(0).getContentDisplay());
    }

    /**
     * 空列表会覆盖旧值，复制列表互不影响
     */
    @Test
    public void emptyListClearsAndCloneIsIndependent() {
        ShellConnect connect = new ShellConnect();
        ShellLoginScript script = new ShellLoginScript();
        script.setPattern("p");
        script.setContent("c");
        ShellLoginScriptOptions.setScripts(connect, List.of(script));

        List<ShellLoginScript> cloned = ShellLoginScriptOptions.cloneScripts(ShellLoginScriptOptions.getScripts(connect));
        assertEquals(1, cloned.size());
        cloned.get(0).setContent("changed");
        assertEquals("c", ShellLoginScriptOptions.getScripts(connect).get(0).getContent());

        ShellLoginScriptOptions.setScripts(connect, List.of());
        assertTrue(ShellLoginScriptOptions.getScripts(connect).isEmpty());
    }

    /**
     * 兼容历史或异常扩展值，缺省配置按默认值解析
     */
    @Test
    public void invalidExtraIsIgnoredAndDefaultsApplied() {
        assertTrue(ShellLoginScriptOptions.getScripts(null).isEmpty());

        ShellConnect connect = new ShellConnect();
        connect.putExtra(ShellLoginScriptOptions.EXTRA_KEY, "not-json");
        assertTrue(ShellLoginScriptOptions.getScripts(connect).isEmpty());

        ShellConnect legacy = new ShellConnect();
        legacy.setExtras("{\"" + ShellLoginScriptOptions.EXTRA_KEY + "\":[{\"pattern\":\"ok\",\"content\":\"yes\"}]}");
        List<ShellLoginScript> scripts = ShellLoginScriptOptions.getScripts(legacy);
        assertEquals(1, scripts.size());
        assertEquals("ok", scripts.get(0).getPattern());
        assertTrue(scripts.get(0).isEnabled());
        assertFalse(scripts.get(0).isRegex());
        // 旧配置缺少字段时默认追加回车
        assertTrue(scripts.get(0).isSendEnter());
    }
}
