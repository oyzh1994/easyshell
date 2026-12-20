package cn.oyzh.easyshell.fx.llm;

import cn.oyzh.easyshell.llm.LLMMessage;
import cn.oyzh.easyshell.llm.LLMMessageType;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.fx.editor.incubator.EditorFormatType;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

/**
 * 消息内容格式测试。
 * <p>
 * 用户消息与错误消息按聊天语法显示，助手回复固定按 Markdown 格式渲染。
 *
 * @author oyzh
 * @since 2026-12-20
 */
public class LLMMessageFormatTest {

    /**
     * 助手消息固定 Markdown，用户与错误消息使用聊天语法
     */
    @Test
    public void assistantUsesMarkdownWhileUserAndErrorUseLlmChat() {
        JavaFxToolkitSupport.ensureStarted();
        assertEquals(EditorFormatType.MARKDOWN,
                LLMMessageCell.messageFormat(new LLMMessage(LLMMessageType.LLM)));
        assertEquals(EditorFormatType.LLM_CHAT,
                LLMMessageCell.messageFormat(new LLMMessage(LLMMessageType.USER)));
        assertEquals(EditorFormatType.LLM_CHAT,
                LLMMessageCell.messageFormat(new LLMMessage(LLMMessageType.ERROR)));
    }
}
