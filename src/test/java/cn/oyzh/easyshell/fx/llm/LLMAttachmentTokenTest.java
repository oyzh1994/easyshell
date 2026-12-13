package cn.oyzh.easyshell.fx.llm;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * 附件文本标记工具测试。
 */
public class LLMAttachmentTokenTest {

    @Test
    public void wrapsFileNameWithoutVisibleSymbols() {
        String wrapped = LLMAttachmentToken.wrap("a.png");
        // 边界为零宽字符，GAP 是高亮块外的窄间隔（形成附件间距），用户看到的是图标 + 文件名
        assertEquals(LLMAttachmentToken.START + LLMAttachmentToken.GAP + LLMAttachmentToken.ICON
                + "a.png" + LLMAttachmentToken.GAP + LLMAttachmentToken.END, wrapped);
        assertEquals(LLMAttachmentToken.GAP + LLMAttachmentToken.ICON + "a.png" + LLMAttachmentToken.GAP, wrapped
                .replace(LLMAttachmentToken.START, "")
                .replace(LLMAttachmentToken.END, ""));
        // 解析出的文件名不含 GAP
        assertEquals("a.png", LLMAttachmentToken.parse(wrapped).getFirst().name());
    }

    @Test
    public void wrapsDuplicateNamesWithVisibleNumbers() {
        String first = LLMAttachmentToken.wrap("a.png", 1);
        String second = LLMAttachmentToken.wrap("a.png", 2);
        assertNotEquals("同名附件应具有不同的可见序号", first, second);
        // 序号插入扩展名之前，末尾有 GUARD 隔离符与隐藏 id 编码
        assertEquals(first, LLMAttachmentToken.START + LLMAttachmentToken.GAP + LLMAttachmentToken.ICON + "a-1.png"
                + LLMAttachmentToken.GUARD + LLMAttachmentToken.ID + LLMAttachmentToken.GAP + LLMAttachmentToken.END);
        assertEquals(second, LLMAttachmentToken.START + LLMAttachmentToken.GAP + LLMAttachmentToken.ICON + "a-2.png"
                + LLMAttachmentToken.GUARD + LLMAttachmentToken.ID + LLMAttachmentToken.ID
                + LLMAttachmentToken.GAP + LLMAttachmentToken.END);

        List<LLMAttachmentToken.Span> spans = LLMAttachmentToken.parse(first + second);
        assertEquals(2, spans.size());
        assertEquals("a.png", spans.get(0).name());
        assertEquals(1, spans.get(0).id());
        assertEquals("a.png", spans.get(1).name());
        assertEquals(2, spans.get(1).id());
        // 用户看到的是图标 + 带序号文件名（GAP 为高亮内边距），业务文件名保持纯净
        assertEquals(LLMAttachmentToken.GAP + LLMAttachmentToken.ICON + "a-1.png"
                + LLMAttachmentToken.GUARD + LLMAttachmentToken.ID + LLMAttachmentToken.GAP, first
                .replace(LLMAttachmentToken.START, "")
                .replace(LLMAttachmentToken.END, ""));
    }

    @Test
    public void guardStopsDigitFallbackAfterToken() {
        // 附件后紧跟数字时，GUARD 隔离符应存在，保证图标不被渲染成黑块
        String wrapped = LLMAttachmentToken.wrap("pasted-image.png", 1);
        assertTrue("token 必须含 GUARD 隔离符", wrapped.contains(LLMAttachmentToken.GUARD));
        String withFollowingDigit = wrapped + "2223";
        List<LLMAttachmentToken.Span> spans = LLMAttachmentToken.parse(withFollowingDigit);
        assertEquals(1, spans.size());
        assertEquals("pasted-image.png", spans.getFirst().name());
        assertEquals(1, spans.getFirst().id());
    }

    @Test
    public void displayNameInsertsNumberBeforeExtension() {
        assertEquals("a-1.png", LLMAttachmentToken.displayName("a.png", 1));
        assertEquals("photo.2024-12.jpg", LLMAttachmentToken.displayName("photo.2024.jpg", 12));
        assertEquals("README-3", LLMAttachmentToken.displayName("README", 3));
        assertEquals("a.png", LLMAttachmentToken.displayName("a.png", 0));
    }

    @Test
    public void parsesTokensInText() {
        String text = "看这张 " + LLMAttachmentToken.wrap("a.png")
                + " 和 " + LLMAttachmentToken.wrap("report.pdf") + " 谢谢";
        List<LLMAttachmentToken.Span> spans = LLMAttachmentToken.parse(text);
        assertEquals(2, spans.size());
        assertEquals("a.png", spans.get(0).name());
        assertEquals("report.pdf", spans.get(1).name());
        assertEquals(text.indexOf(LLMAttachmentToken.wrap("a.png")), spans.get(0).start());
    }

    @Test
    public void stripsTokensFromText() {
        String text = "看这张 " + LLMAttachmentToken.wrap("a.png")
                + " 和 " + LLMAttachmentToken.wrap("report.pdf") + " 谢谢";
        assertEquals("看这张  和  谢谢", LLMAttachmentToken.strip(text));
    }

    @Test
    public void spanAtLocatesTokenByCharIndex() {
        String text = "前缀 " + LLMAttachmentToken.wrap("photo.png") + " 后缀";
        List<LLMAttachmentToken.Span> spans = LLMAttachmentToken.parse(text);
        LLMAttachmentToken.Span span = spans.getFirst();
        assertEquals(span, LLMAttachmentToken.spanAt(spans, span.start()));
        assertEquals(span, LLMAttachmentToken.spanAt(spans, span.end() - 1));
        assertNull(LLMAttachmentToken.spanAt(spans, 0));
        assertNull(LLMAttachmentToken.spanAt(spans, span.end()));
    }

    @Test
    public void horizontalMoveCrossesWholeToken() {
        String text = "前缀 " + LLMAttachmentToken.wrap("photo.png") + " 后缀";
        List<LLMAttachmentToken.Span> spans = LLMAttachmentToken.parse(text);
        LLMAttachmentToken.Span span = spans.getFirst();

        // 从左侧向右：落在块首时一次跨到块尾
        assertEquals(span.end(), LLMAttachmentToken.caretAfterHorizontalMove(spans, span.start(), true));
        // 从内部向右同样跨到块尾
        assertEquals(span.end(), LLMAttachmentToken.caretAfterHorizontalMove(spans, span.start() + 2, true));
        // 已在块尾，交给编辑器按普通文本右移
        assertEquals(span.end(), LLMAttachmentToken.caretAfterHorizontalMove(spans, span.end(), true));

        // 从右侧向左：落在块尾时一次跨到块首
        assertEquals(span.start(), LLMAttachmentToken.caretAfterHorizontalMove(spans, span.end(), false));
        // 从内部向左同样跨到块首
        assertEquals(span.start(), LLMAttachmentToken.caretAfterHorizontalMove(spans, span.end() - 2, false));
        // 已在块首，交给编辑器按普通文本左移
        assertEquals(span.start(), LLMAttachmentToken.caretAfterHorizontalMove(spans, span.start(), false));

        // 没有附件时原样返回
        assertEquals(3, LLMAttachmentToken.caretAfterHorizontalMove(List.of(), 3, true));
    }

    @Test
    public void handlesEmptyAndUnclosed() {
        assertTrue(LLMAttachmentToken.parse(null).isEmpty());
        assertTrue(LLMAttachmentToken.parse("没有标记的文本").isEmpty());
        assertTrue(LLMAttachmentToken.parse(LLMAttachmentToken.START + "未闭合").isEmpty());
        assertEquals("", LLMAttachmentToken.strip(null));
    }

    @Test
    public void highlightPatternMatchesOnlyWrappedText() {
        String pattern = "(?<=" + java.util.regex.Pattern.quote(
                        LLMAttachmentToken.START + LLMAttachmentToken.GAP) + ").*?(?="
                + java.util.regex.Pattern.quote(
                        LLMAttachmentToken.GAP + LLMAttachmentToken.END) + ")";
        assertEquals(pattern, LLMAttachmentToken.HIGHLIGHT_PATTERN);
    }

    @Test
    public void detectsWellFormedTokenStructure() {
        assertTrue(LLMAttachmentToken.isWellFormed(null));
        assertTrue(LLMAttachmentToken.isWellFormed(""));
        assertTrue(LLMAttachmentToken.isWellFormed("普通正文没有附件"));
        assertTrue(LLMAttachmentToken.isWellFormed("看 " + LLMAttachmentToken.wrap("a.png") + " 图"));
        assertTrue(LLMAttachmentToken.isWellFormed(
                LLMAttachmentToken.wrap("a.png") + LLMAttachmentToken.wrap("b.pdf")));
    }

    @Test
    public void detectsBrokenTokenStructure() {
        String S = LLMAttachmentToken.START;
        String E = LLMAttachmentToken.END;
        // 落单的结束边界
        org.junit.Assert.assertFalse(LLMAttachmentToken.isWellFormed(S + "a.png"));
        org.junit.Assert.assertFalse(LLMAttachmentToken.isWellFormed("a.png" + E));
        // 嵌套的起始边界
        org.junit.Assert.assertFalse(LLMAttachmentToken.isWellFormed(S + "a" + S + "b" + E));
        // 空文件名（边界紧贴）
        org.junit.Assert.assertFalse(LLMAttachmentToken.isWellFormed(S + E));
        // 只有图标和间隔，没有真实文件名
        org.junit.Assert.assertFalse(LLMAttachmentToken.isWellFormed(
                S + LLMAttachmentToken.GAP + LLMAttachmentToken.ICON + LLMAttachmentToken.GAP + E));
        // 顺序颠倒
        org.junit.Assert.assertFalse(LLMAttachmentToken.isWellFormed(E + "a.png" + S));
    }

    @Test
    public void iconUsesBmpCharacter() {
        // 图标必须是 BMP 单字符，避免代码字体缺少 emoji 字形时渲染成方框乱码
        assertEquals(1, LLMAttachmentToken.ICON.length());
        assertTrue("图标不能是代理对 emoji", !Character.isSurrogate(LLMAttachmentToken.ICON.charAt(0)));
    }

    @Test
    public void parsesLegacyEmojiIconFromPersistedToken() {
        String legacy = LLMAttachmentToken.START + LLMAttachmentToken.GAP
                + LLMAttachmentToken.LEGACY_ICON + "old.png"
                + LLMAttachmentToken.GAP + LLMAttachmentToken.END;
        List<LLMAttachmentToken.Span> spans = LLMAttachmentToken.parse(legacy);
        assertEquals(1, spans.size());
        assertEquals("old.png", spans.getFirst().name());
        assertTrue(LLMAttachmentToken.isWellFormed(legacy));
    }
}
