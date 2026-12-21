package cn.oyzh.easyshell.login;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellLoginScript;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.regex.Pattern;

/**
 * 登录脚本会话引擎，监听终端输出并在特征匹配后发送对应内容。
 *
 * <p>规则彼此独立，每条启用的规则在一次会话中只执行一次：特征为空的规则在首次处理时立即发送；
 * 需要特征的规则会在持续累积的输出中等待特征出现，不因一次未匹配而被跳过，因此规则顺序不影响匹配。
 * 匹配前会去除输出中的 ANSI 控制序列，支持正则、区分大小写与全词匹配。</p>
 *
 * @author oyzh
 * @since 2026-12-21
 */
public final class ShellLoginScriptEngine {

    /**
     * 匹配缓冲上限，避免无限增长
     */
    private static final int MAX_BUFFER_LENGTH = 8192;

    /**
     * ANSI 转义序列
     */
    private static final Pattern ANSI_ESCAPE = Pattern.compile(
            "\\x1B(?:\\[[0-?]*[ -/]*[@-~]|\\][^\\x07]*(?:\\x07|\\x1B\\\\)|[@-Z\\\\-_])");

    /**
     * 规则列表
     */
    private final List<Rule> rules;

    /**
     * 发送回调
     */
    private final Consumer<String> sender;

    /**
     * 输出缓冲
     */
    private final StringBuilder buffer = new StringBuilder();

    /**
     * 构造登录脚本会话引擎
     *
     * @param scripts 登录脚本列表
     * @param sender  发送回调
     */
    public ShellLoginScriptEngine(List<ShellLoginScript> scripts, Consumer<String> sender) {
        List<Rule> list = new ArrayList<>();
        if (scripts != null) {
            for (ShellLoginScript script : scripts) {
                if (script != null) {
                    list.add(new Rule(script));
                }
            }
        }
        this.rules = list;
        this.sender = sender;
    }

    /**
     * 处理终端输出
     *
     * @param text 输出文本，可为空
     */
    public synchronized void onOutput(String text) {
        if (this.isFinished()) {
            return;
        }
        if (text != null && !text.isEmpty()) {
            this.buffer.append(stripAnsi(text));
            if (this.buffer.length() > MAX_BUFFER_LENGTH) {
                this.buffer.delete(0, this.buffer.length() - MAX_BUFFER_LENGTH);
            }
        }
        List<ShellLoginScript> ready = new ArrayList<>();
        for (Rule rule : this.rules) {
            if (rule.fired) {
                continue;
            }
            if (!rule.script.isEnabled()) {
                rule.fired = true;
                continue;
            }
            if (rule.pattern == null) {
                rule.fired = true;
                ready.add(rule.script);
                continue;
            }
            // 未命中时保持待匹配状态，等待后续输出；命中后本次会话不再重复触发
            if (rule.pattern.matcher(this.buffer).find()) {
                rule.fired = true;
                ready.add(rule.script);
            }
        }
        for (ShellLoginScript script : ready) {
            this.send(script);
        }
    }

    /**
     * 是否所有规则都已处理完成
     *
     * @return 是否完成
     */
    public synchronized boolean isFinished() {
        for (Rule rule : this.rules) {
            if (!rule.fired && rule.script.isEnabled()) {
                return false;
            }
        }
        return true;
    }

    /**
     * 发送规则内容
     *
     * @param script 登录脚本
     */
    private void send(ShellLoginScript script) {
        // 解析 \r、\n、\t 等转义写法，直接输入的多行内容保持原样
        String content = decodeContent(script.getContent());
        if (content == null) {
            content = "";
        }
        // 内容为空且不追加回车时无需发送
        if (content.isEmpty() && !script.isSendEnter()) {
            return;
        }
        // 用户内容原样发送，仅在配置了发送回车时追加一个回车符
        String text = script.isSendEnter() ? content + "\r" : content;
        try {
            this.sender.accept(text);
        } catch (Throwable ex) {
            JulLog.debug("send login script failed", ex);
        }
    }

    /**
     * 解析发送内容中的转义序列。
     *
     * <p>支持 {@code \r}、{@code \n}、{@code \t} 与 {@code \\}，用于在输入框中以可见字符
     * 指定回车、换行等控制字符；未识别的转义保持原样，真实换行符等控制字符不受影响。</p>
     *
     * @param content 原始发送内容
     * @return 解析后的发送内容
     */
    static String decodeContent(String content) {
        if (content == null || content.indexOf('\\') < 0) {
            return content;
        }
        StringBuilder builder = new StringBuilder(content.length());
        for (int i = 0; i < content.length(); i++) {
            char ch = content.charAt(i);
            if (ch != '\\' || i + 1 >= content.length()) {
                builder.append(ch);
                continue;
            }
            char next = content.charAt(i + 1);
            switch (next) {
                case 'r':
                    builder.append('\r');
                    i++;
                    break;
                case 'n':
                    builder.append('\n');
                    i++;
                    break;
                case 't':
                    builder.append('\t');
                    i++;
                    break;
                case '\\':
                    builder.append('\\');
                    i++;
                    break;
                default:
                    // 未识别的转义保持原样，避免破坏普通反斜杠内容
                    builder.append(ch);
                    break;
            }
        }
        return builder.toString();
    }

    /**
     * 去除输出中的 ANSI 控制序列
     *
     * @param text 原始输出
     * @return 去除控制序列后的文本
     */
    private static String stripAnsi(String text) {
        if (text.indexOf('\u001B') < 0) {
            return text;
        }
        return ANSI_ESCAPE.matcher(text).replaceAll("");
    }

    /**
     * 单条规则
     */
    private static final class Rule {

        /**
         * 登录脚本
         */
        private final ShellLoginScript script;

        /**
         * 编译后的特征，null 表示特征为空、立即发送
         */
        private final Pattern pattern;

        /**
         * 本次会话是否已触发
         */
        private boolean fired;

        /**
         * 构造规则
         *
         * @param script 登录脚本
         */
        private Rule(ShellLoginScript script) {
            this.script = script;
            if (StringUtil.isEmpty(script.getPattern())) {
                this.pattern = null;
                return;
            }
            int flags = script.isMatchCase() ? 0 : (Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
            Pattern compiled;
            try {
                String regex = script.isRegex() ? script.getPattern() : Pattern.quote(script.getPattern());
                if (script.isWholeWord()) {
                    regex = "(?<![\\p{L}\\p{N}_])(?:" + regex + ")(?![\\p{L}\\p{N}_])";
                }
                compiled = Pattern.compile(regex, flags);
            } catch (Exception ex) {
                // 正则非法时按普通文本处理，避免整条规则失效
                compiled = Pattern.compile(Pattern.quote(script.getPattern()), flags);
            }
            this.pattern = compiled;
        }
    }
}
