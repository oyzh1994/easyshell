package cn.oyzh.easyshell.llm;

public enum LLMMessageType {
    LLM,
    USER,
    ERROR,
    /** 模型发起的用户询问卡片：展示候选项与输入框，等待用户作答 */
    ASK_USER
}
