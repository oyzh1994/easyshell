package cn.oyzh.easyshell.fx.llm;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 聊天输入框中的附件文本标记。
 *
 * <p>附件不作为独立控件存在，而是以一段"纯文件名"文本插入编辑器，与用户正文自然混排。
 * 为可靠区分正文与附件，在文件名两端各放一个零宽字符作为不可见边界：用户看不到任何符号，
 * 发送时按边界解析出附件文件，并从正文中移除标记文本。</p>
 *
 * <p>同名附件用可见的数字序号区分，序号插入文件名的扩展名之前（如 {@code a.png} →
 * {@code a-1.png}、{@code a-2.png}），用户可直接看到。文件名末尾与结束边界之间放一个零宽
 * 连接符（U+200D）作为防回落隔离：富文本引擎中图标后紧跟数字会把图标渲染异常，
 * 隔离符可阻断该行为，保证在附件后继续输入数字时图标不变。文件末尾的 U+2060 重复次数
 * 作为权威 id 编码，用于定位附件文件；解析后还原出不含序号的纯文件名。</p>
 *
 * @author oyzh
 * @since 1.2.7
 */
public final class LLMAttachmentToken {

    /** 不可见起始边界（U+200B 零宽空格） */
    public static final String START = "\u200B";

    /** 不可见结束边界（U+200C 零宽不连字） */
    public static final String END = "\u200C";

    /** 不可见序号字符（U+2060 字连接符）：末尾重复 id 次，作为定位附件的权威 id 编码 */
    public static final String ID = "\u2060";

    /**
     * 附件图标：用 BMP 内的线框文档符号，避免代码字体缺少 emoji 字形时渲染成方框乱码。
     * 作为 token 文本的一部分，输入框与消息气泡天然一致。
     */
    public static final String ICON = "\u25A4"; // ▤

    /** 旧版图标（📄 emoji），仅用于兼容历史会话里已持久化的 token。 */
    public static final String LEGACY_ICON = "\uD83D\uDCC4";

    /**
     * 防回落隔离符（U+200D 零宽连接符）：放在文件名与结束边界之间。
     * 富文本引擎中图标后紧跟数字会把图标渲染异常，此隔离符可阻断该行为。
     */
    public static final String GUARD = "\u200D";

    /**
     * 附件块左右的高亮间隔空格（THIN SPACE，约 1/5 em 宽度）。
     *
     * <p>富文本高亮是字符级背景，无法用 CSS padding。该空格放在 START 之后与 END 之前，
     * 但由 {@link #HIGHLIGHT_PATTERN} 用环视把它排除在高亮区之外，于是视觉上成为附件块的
     * 左右留白，使相邻附件不再紧贴；同时它属于 token 整体，删除附件时一并移除、发送时随
     * strip 去除，不会进入正文，也不影响文件名解析。</p>
     */
    public static final String GAP = "\u2009";

    /** 匹配附件文本的高亮正则（零宽边界之间的内容） */
    // 高亮用环视只覆盖两个 GAP 之间的正文，GAP 与边界都不在高亮区内，
    // 形成附件块左右的留白间隔。富文本高亮是连续字符背景，无法用 CSS padding。
    public static final String HIGHLIGHT_PATTERN =
            "(?<=" + Pattern.quote(START + GAP) + ").*?(?=" + Pattern.quote(GAP + END) + ")";

    private LLMAttachmentToken() {
    }

    /**
     * 将文件名包装为附件文本（含不可见边界）。
     *
     * @param name 文件名
     * @return 附件文本
     */
    public static String wrap(String name) {
        return wrap(name, 0);
    }

    /**
     * 将文件名包装为带序号的附件文本。序号以可见的 "-n" 形式插入文件名（扩展名之前），
     * 例如 pasted-image.png 配序号 1 显示为 ▤pasted-image-1.png，贴近真实文件名、观感自然。
     * 文件名末尾追加 GUARD 隔离符防止富文本引擎把图标渲染异常，随后以 U+2060 重复
     * id 次作为权威 id 编码。id 为 0 时不加序号与 id 编码（用于无序号的单附件）。
     *
     * @param name 文件名
     * @param id   附件序号，大于 0 时写入文件名并显示
     * @return 附件文本
     */
    public static String wrap(String name, int id) {
        // START 后、END 前各放一个 GAP：作为高亮块的内边距，让相邻附件之间留出间隔
        StringBuilder builder = new StringBuilder(START).append(GAP).append(ICON).append(displayName(name, id));
        if (id > 0) {
            builder.append(GUARD);
            for (int i = 0; i < id; i++) {
                builder.append(ID);
            }
        }
        return builder.append(GAP).append(END).toString();
    }

    /**
     * 生成带可见序号的文件名：把 "-n" 插入扩展名之前。
     * 无扩展名或扩展名为空时直接追加 "-n"。
     *
     * @param name 原始文件名
     * @param id   序号，小于等于 0 时原样返回
     * @return 带序号的文件名
     */
    public static String displayName(String name, int id) {
        if (name == null || id <= 0) {
            return name;
        }
        int dot = name.lastIndexOf('.');
        if (dot <= 0) {
            return name + "-" + id;
        }
        return name.substring(0, dot) + "-" + id + name.substring(dot);
    }

    /**
     * 扫描文本中的所有附件区间。
     *
     * @param text 编辑器文本，可为空
     * @return 附件区间列表，按出现顺序
     */
    public static List<Span> parse(String text) {
        List<Span> spans = new ArrayList<>();
        if (text == null || text.isEmpty()) {
            return spans;
        }
        int cursor = 0;
        while (cursor < text.length()) {
            int start = text.indexOf(START, cursor);
            if (start < 0) {
                break;
            }
            int end = text.indexOf(END, start + START.length());
            if (end < 0) {
                break;
            }
            String raw = text.substring(start + START.length(), end);
            // END 前有一个间隔空格，先剥离；再解析 id 编码
            int tail = raw.length();
            if (tail > 0 && raw.charAt(tail - 1) == GAP.charAt(0)) {
                tail--;
            }
            // 权威 id：末尾连续的 U+2060 字符数量，从后往前剥离 GUARD 与 ID
            int id = 0;
            while (tail > 0 && raw.charAt(tail - 1) == ID.charAt(0)) {
                id++;
                tail--;
            }
            if (id > 0 && tail > 0 && raw.charAt(tail - 1) == GUARD.charAt(0)) {
                tail--; // 剥离 GUARD 隔离符
            }
            raw = raw.substring(0, tail);
            // START 后的间隔空格同样剥离
            if (raw.startsWith(GAP)) {
                raw = raw.substring(GAP.length());
            }
            // 剥离图标前缀（仅用于展示），业务文件名保持纯净；兼容历史会话里的旧 emoji 图标
            int nameStart;
            if (raw.startsWith(ICON)) {
                nameStart = ICON.length();
            } else if (raw.startsWith(LEGACY_ICON)) {
                nameStart = LEGACY_ICON.length();
            } else {
                nameStart = 0;
            }
            String body = raw.substring(nameStart);
            // 从显示名 "name-id.ext" 里去掉 "-id" 还原纯文件名
            if (id > 0) {
                String suffix = "-" + id;
                int dot = body.lastIndexOf('.');
                int nameEnd = dot > 0 ? dot : body.length();
                if (nameEnd >= suffix.length() && body.substring(nameEnd - suffix.length(), nameEnd).equals(suffix)) {
                    body = body.substring(0, nameEnd - suffix.length()) + body.substring(nameEnd);
                }
            }
            if (!body.isEmpty()) {
                spans.add(new Span(start, end + END.length(), body, id));
            }
            cursor = end + END.length();
        }
        return spans;
    }

    /**
     * 移除文本中的所有附件标记，仅保留正文。
     *
     * @param text 编辑器文本，可为空
     * @return 去除附件标记后的正文
     */
    public static String strip(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        List<Span> spans = parse(text);
        if (spans.isEmpty()) {
            return text;
        }
        StringBuilder builder = new StringBuilder(text);
        for (int i = spans.size() - 1; i >= 0; i--) {
            Span span = spans.get(i);
            builder.delete(span.start(), span.end());
        }
        return builder.toString();
    }

    /**
     * 查找字符索引所在的附件区间。
     *
     * @param spans     附件区间
     * @param charIndex 字符索引
     * @return 命中的区间，未命中返回 null
     */
    public static Span spanAt(List<Span> spans, int charIndex) {
        for (Span span : spans) {
            if (charIndex >= span.start() && charIndex < span.end()) {
                return span;
            }
        }
        return null;
    }

    /**
     * 计算左右方向键跨越附件后的光标位置。
     *
     * <p>附件视为一个原子块：从右侧向左按一次键直接落到块首，从左侧向右按一次键直接落到块尾。
     * 若光标不在块内（含可停留的边界外侧），返回原位置，交由编辑器按普通文本处理。</p>
     *
     * @param spans 附件区间
     * @param caret 当前光标索引
     * @param right true 表示右键，false 表示左键
     * @return 跨越后的光标索引；无需跨越时返回原值
     */
    public static int caretAfterHorizontalMove(List<Span> spans, int caret, boolean right) {
        if (spans == null || spans.isEmpty() || caret < 0) {
            return caret;
        }
        for (Span span : spans) {
            if (right) {
                // 光标在块首或块内部时，下一步跨到块尾
                if (caret >= span.start() && caret < span.end()) {
                    return span.end();
                }
            } else {
                // 光标在块尾或块内部时，下一步跨到块首
                if (caret > span.start() && caret <= span.end()) {
                    return span.start();
                }
            }
        }
        return caret;
    }

    /**
     * 校验文本中的附件标记结构是否完整：START/END 必须成对、顺序正确、不嵌套、文件名非空。
     * 用于在正文被误编辑破坏边界时回滚，保证附件始终是原子的。
     *
     * @param text 编辑器文本，可为空
     * @return 结构完整返回 true，否则 false
     */
    public static boolean isWellFormed(String text) {
        if (text == null || text.isEmpty()) {
            return true;
        }
        int cursor = 0;
        while (cursor < text.length()) {
            int start = text.indexOf(START, cursor);
            if (start < 0) {
                // 残留的结束边界说明结构被破坏
                return text.indexOf(END, cursor) < 0;
            }
            int end = text.indexOf(END, start + START.length());
            if (end < 0) {
                return false;
            }
            // START 与 END 之间不能再次出现 START（嵌套即结构损坏）
            int nested = text.indexOf(START, start + START.length());
            if (nested >= 0 && nested < end) {
                return false;
            }
            if (end == start + START.length()) {
                return false;
            }
            // 只有图标或序号而没有文件名也属于损坏结构。用 parse 检验：
            // parse 会剥离图标、GUARD、隐藏 id 与序号后缀，得到的纯文件名为空即损坏。
            String raw = text.substring(start + START.length(), end);
            String candidate = START + raw + END;
            if (parse(candidate).isEmpty()) {
                return false;
            }
            cursor = end + END.length();
        }
        return true;
    }

    /**
     * 附件文本区间。
     *
     * @param start 起始索引（含）
     * @param end   结束索引（不含）
     * @param name  文件名（不含图标与可见序号）
     * @param id    附件序号，用于区分同名附件的多次粘贴
     */
    public record Span(int start, int end, String name, int id) {
    }
}
