package cn.oyzh.easyshell.llm;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.output.FinishReason;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * LLMResponseUtilTest 测试类。
 *
 * @author oyzh
 * @since 2026-11-09
 */
public class LLMResponseUtilTest {

    /**
     * 执行usesComplete响应文本WhenThereWasNoPartial文本处理
     */
    @Test
    public void usesCompleteResponseTextWhenThereWasNoPartialText() {
        ChatResponse response = ChatResponse.builder()
                .aiMessage(AiMessage.from("complete final answer"))
                .finishReason(FinishReason.STOP)
                .build();

        assertEquals("complete final answer", LLMResponseUtil.finalText(response));
        assertFalse(LLMResponseUtil.outputTruncated(response));
    }

    /**
     * 执行ignoresBlankFinal文本处理
     */
    @Test
    public void ignoresBlankFinalText() {
        ChatResponse response = ChatResponse.builder()
                .aiMessage(AiMessage.from(" "))
                .build();

        assertNull(LLMResponseUtil.finalText(response));
    }

    /**
     * 执行detects长度Truncation处理
     */
    @Test
    public void detectsLengthTruncation() {
        ChatResponse response = ChatResponse.builder()
                .aiMessage(AiMessage.from("partial"))
                .finishReason(FinishReason.LENGTH)
                .build();

        assertTrue(LLMResponseUtil.outputTruncated(response));
    }

    /**
     * 执行mergesStreamedThinkingWithoutDuplicatingFinalRound处理
     */
    @Test
    public void mergesStreamedThinkingWithoutDuplicatingFinalRound() {
        assertEquals("first\n\nsecond",
                LLMResponseUtil.mergeThinking("first", "second"));
        assertEquals("first\n\nsecond",
                LLMResponseUtil.mergeThinking("first\n\nsecond", "second"));
        assertEquals("final", LLMResponseUtil.mergeThinking("", "final"));
        assertEquals("streamed", LLMResponseUtil.mergeThinking("streamed", null));
    }
}
