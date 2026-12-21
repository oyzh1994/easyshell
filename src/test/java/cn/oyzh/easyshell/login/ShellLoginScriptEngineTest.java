package cn.oyzh.easyshell.login;

import cn.oyzh.easyshell.domain.ShellLoginScript;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 登录脚本引擎单元测试：验证特征匹配、顺序发送、正则/大小写/全词匹配与 ANSI 处理。
 *
 * @author oyzh
 * @since 2026-12-21
 */
public class ShellLoginScriptEngineTest {

    /**
     * 创建一条规则
     */
    private static ShellLoginScript script(String pattern, String content) {
        ShellLoginScript script = new ShellLoginScript();
        script.setPattern(pattern);
        script.setContent(content);
        // 匹配类用例不启用追加回车，避免影响发送内容断言
        script.setSendEnter(false);
        return script;
    }

    /**
     * 空特征规则在轮到它时立即发送
     */
    @Test
    public void emptyPatternSendsImmediately() {
        List<String> sent = new ArrayList<>();
        ShellLoginScriptEngine engine = new ShellLoginScriptEngine(
                List.of(script("", "root")), sent::add);
        assertFalse(engine.isFinished());
        engine.onOutput("");
        assertEquals(List.of("root"), sent);
        assertTrue(engine.isFinished());
        // 已完成后不再重复发送
        engine.onOutput("login:");
        assertEquals(List.of("root"), sent);
    }

    /**
     * 规则彼此独立，未命中时保持等待，规则顺序不影响匹配，每条只发送一次
     */
    @Test
    public void rulesMatchIndependentlyRegardlessOfOrder() {
        // password 规则排在 login 规则前面
        List<String> sent = new ArrayList<>();
        ShellLoginScriptEngine engine = new ShellLoginScriptEngine(
                List.of(script("Password:", "secret"), script("login:", "root")), sent::add);

        // 首轮空输出不应跳过未命中的规则
        engine.onOutput("");
        assertTrue(sent.isEmpty());
        assertFalse(engine.isFinished());

        // login 提示命中后面的 login 规则
        engine.onOutput("f09e1470ff08 login: ");
        assertEquals(List.of("root"), sent);
        assertFalse(engine.isFinished());

        // Password 提示再命中前面的 password 规则
        engine.onOutput("Password: ");
        assertEquals(List.of("root", "secret"), sent);
        assertTrue(engine.isFinished());

        // 已触发的规则不再重复发送
        engine.onOutput("login: Password:");
        assertEquals(2, sent.size());
    }

    /**
     * 同一批输出中先后出现多个特征时按顺序全部发送
     */
    @Test
    public void multiplePatternsInOneChunk() {
        List<String> sent = new ArrayList<>();
        ShellLoginScriptEngine engine = new ShellLoginScriptEngine(
                List.of(script("login:", "root"), script("Password:", "secret")), sent::add);
        engine.onOutput("welcome\r\nlogin: Password: ");
        assertEquals(List.of("root", "secret"), sent);
        assertTrue(engine.isFinished());
    }

    /**
     * 特征跨多次输出仍可匹配，ANSI 控制序列不参与匹配
     */
    @Test
    public void matchesAcrossOutputChunksAndStripsAnsi() {
        List<String> sent = new ArrayList<>();
        ShellLoginScriptEngine engine = new ShellLoginScriptEngine(
                List.of(script("login:", "root")), sent::add);
        engine.onOutput("\u001B[1;32mlo");
        assertTrue(sent.isEmpty());
        engine.onOutput("gin\u001B[0m: ");
        assertEquals(List.of("root"), sent);
    }

    /**
     * 多行内容按原样发送，不额外追加或改写换行符
     */
    @Test
    public void multiLineContentSentAsIs() {
        List<String> sent = new ArrayList<>();
        String content = "first line\nsecond line\r\n\n";
        ShellLoginScriptEngine engine = new ShellLoginScriptEngine(
                List.of(script("ready", content)), sent::add);
        engine.onOutput("ready");
        assertEquals(List.of(content), sent);
    }

    /**
     * 内容中的转义序列会被解析为对应控制字符后发送，未识别的转义保持原样
     */
    @Test
    public void escapedContentIsDecodedBeforeSending() {
        List<String> sent = new ArrayList<>();
        ShellLoginScriptEngine engine = new ShellLoginScriptEngine(
                List.of(script("login", "root\\r\\n"),
                        script("password", "mal\\tware\\r\\n"),
                        script("path", "C:\\\\temp\\\\x\\q\\r\\n")),
                sent::add);
        engine.onOutput("login:");
        engine.onOutput("password:");
        engine.onOutput("path:");
        assertEquals(List.of("root\r\n", "mal\tware\r\n", "C:\\temp\\x\\q\r\n"), sent);
        assertEquals("root\r\n", ShellLoginScriptEngine.decodeContent("root\\r\\n"));
        assertEquals("a\r\n\r\nb\r\n", ShellLoginScriptEngine.decodeContent("a\\r\\n\\r\\nb\\r\\n"));
        // 真实换行符与末尾单个反斜杠不受影响
        assertEquals("a\nb\\", ShellLoginScriptEngine.decodeContent("a\nb\\"));
    }

    /**
     * 发送回车默认开启，发送时追加回车符且不修改用户原始内容
     */
    @Test
    public void sendEnterAppendsCarriageReturnWithoutChangingContent() {
        ShellLoginScript script = new ShellLoginScript();
        assertTrue(script.isSendEnter());
        script.setPattern("login");
        script.setContent("root\\r\\n");

        List<String> sent = new ArrayList<>();
        ShellLoginScriptEngine engine = new ShellLoginScriptEngine(List.of(script), sent::add);
        engine.onOutput("login:");
        // 用户自己的换行保留，追加回车作为补充
        assertEquals(List.of("root\r\n\r"), sent);
        assertEquals("root\\r\\n", script.getContent());

        // 关闭发送回车后仅发送用户内容
        sent.clear();
        ShellLoginScript plain = script("login", "root\\r\\n");
        new ShellLoginScriptEngine(List.of(plain), sent::add).onOutput("login:");
        assertEquals(List.of("root\r\n"), sent);

        // 空内容 + 发送回车时仅发送回车
        sent.clear();
        ShellLoginScript enterOnly = script("press", "");
        enterOnly.setSendEnter(true);
        new ShellLoginScriptEngine(List.of(enterOnly), sent::add).onOutput("press");
        assertEquals(List.of("\r"), sent);
    }

    /**
     * 未开启正则时按普通文本匹配，开启正则后按表达式匹配
     */
    @Test
    public void regexOptionControlsPatternSyntax() {
        List<String> literal = new ArrayList<>();
        new ShellLoginScriptEngine(List.of(script("a+b", "literal")), literal::add)
                .onOutput("aaaab");
        assertTrue(literal.isEmpty());

        List<String> regex = new ArrayList<>();
        ShellLoginScript rule = script("a+b", "regex");
        rule.setRegex(true);
        new ShellLoginScriptEngine(List.of(rule), regex::add)
                .onOutput("aaaab");
        assertEquals(List.of("regex"), regex);

        // 非正则模式下的特殊字符按字面量匹配
        List<String> special = new ArrayList<>();
        new ShellLoginScriptEngine(List.of(script("user.name", "ok")), special::add)
                .onOutput("userXname");
        assertTrue(special.isEmpty());
        new ShellLoginScriptEngine(List.of(script("user.name", "ok")), special::add)
                .onOutput("user.name");
        assertEquals(List.of("ok"), special);
    }

    /**
     * 区分大小写可选，默认忽略大小写
     */
    @Test
    public void matchCaseOption() {
        List<String> ignoreCase = new ArrayList<>();
        new ShellLoginScriptEngine(List.of(script("LOGIN:", "root")), ignoreCase::add)
                .onOutput("login:");
        assertEquals(List.of("root"), ignoreCase);

        List<String> matchCase = new ArrayList<>();
        ShellLoginScript rule = script("LOGIN:", "root");
        rule.setMatchCase(true);
        ShellLoginScriptEngine engine = new ShellLoginScriptEngine(List.of(rule), matchCase::add);
        engine.onOutput("login:");
        assertTrue(matchCase.isEmpty());
        engine.onOutput("LOGIN:");
        assertEquals(List.of("root"), matchCase);
    }

    /**
     * 全词匹配时不匹配单词的一部分
     */
    @Test
    public void wholeWordOption() {
        List<String> sent = new ArrayList<>();
        ShellLoginScript rule = script("log", "root");
        rule.setWholeWord(true);
        ShellLoginScriptEngine engine = new ShellLoginScriptEngine(List.of(rule), sent::add);
        engine.onOutput("login:");
        assertTrue(sent.isEmpty());
        engine.onOutput("log in:");
        assertEquals(List.of("root"), sent);
    }

    /**
     * 禁用规则被跳过，空内容不发送
     */
    @Test
    public void disabledRuleSkippedAndEmptyContentIgnored() {
        List<String> sent = new ArrayList<>();
        ShellLoginScript disabled = script("", "root");
        disabled.setEnabled(false);
        ShellLoginScript empty = script("ok", "");
        ShellLoginScriptEngine engine = new ShellLoginScriptEngine(List.of(disabled, empty, script("", "done")), sent::add);
        engine.onOutput("ok");
        assertEquals(List.of("done"), sent);
        assertTrue(engine.isFinished());
    }

    /**
     * 非法正则回退为普通文本匹配，不会让规则失效
     */
    @Test
    public void invalidRegexFallsBackToLiteral() {
        List<String> sent = new ArrayList<>();
        ShellLoginScript rule = script("[unclosed", "root");
        rule.setRegex(true);
        new ShellLoginScriptEngine(List.of(rule), sent::add).onOutput("[unclosed");
        assertEquals(List.of("root"), sent);
    }
}
