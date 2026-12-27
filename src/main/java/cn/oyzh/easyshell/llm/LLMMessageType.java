package cn.oyzh.easyshell.llm;

/**
 * LLMMessageType 枚举。
 *
 * @author oyzh
 * @since 2026-10-30
 */
public enum LLMMessageType {
    LLM,
    USER,
    ERROR,
    /** 模型发起的用户询问卡片：展示候选项与输入框，等待用户作答 */
    ASK_USER,
    /** 系统提示：居中展示的会话事件，如上下文压缩进行中/已完成，不参与模型对话 */
    SYSTEM
}
