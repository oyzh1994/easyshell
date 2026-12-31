package cn.oyzh.easyshell.llm.session;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import org.junit.Test;

import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * LLMSessionTitleGeneratorTest 测试类。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class LLMSessionTitleGeneratorTest {

    @Test
    public void generatesTitleFromFirstMessage() {
        AtomicReference<String> captured = new AtomicReference<>();
        ChatModel model = new ChatModel() {
            @Override
            public ChatResponse doChat(ChatRequest request) {
                captured.set(request.messages().getFirst().toString());
                return ChatResponse.builder()
                        .aiMessage(AiMessage.from("“排查 TDengine 慢查询”"))
                        .build();
            }
        };

        String title = LLMSessionTitleGenerator.generate(model, "帮忙看看 TDengine 查询为什么很慢");

        assertEquals("排查 TDengine 慢查询", title);
        assertTrue(captured.get().contains("TDengine"));
        assertTrue(captured.get().contains("User's first message"));
    }

    @Test
    public void normalizesTitleOutput() {
        assertEquals("修复登录失败", LLMSessionTitleGenerator.normalizeTitle("Title: **修复登录失败。**"));
        assertEquals("Debug session", LLMSessionTitleGenerator.normalizeTitle("\"Debug session\"\nExplanation"));
        assertEquals("修复登录失败", LLMSessionTitleGenerator.normalizeTitle("  ## 修复登录失败！！  "));
        assertNull(LLMSessionTitleGenerator.normalizeTitle("   "));
    }

    @Test
    public void truncatesLongGeneratedTitle() {
        String title = LLMSessionTitleGenerator.normalizeTitle("一二三四五六七八九十".repeat(5));

        assertEquals(30, title.codePointCount(0, title.length()));
    }

    @Test
    public void handlesMissingResponse() {
        ChatModel model = new ChatModel() {
            @Override
            public ChatResponse doChat(ChatRequest request) {
                return null;
            }
        };

        assertNull(LLMSessionTitleGenerator.generate(model, "hello"));
        assertNull(LLMSessionTitleGenerator.generate(model, " "));
        assertNull(LLMSessionTitleGenerator.generate(null, "hello"));
    }
}
