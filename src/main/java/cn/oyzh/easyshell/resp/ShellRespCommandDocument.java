package cn.oyzh.easyshell.resp;

/**
 * RESP 命令文档（仅公共层需要的摘要）
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellRespCommandDocument {

    private final String summary;

    public ShellRespCommandDocument(String summary) {
        this.summary = summary;
    }

    public String getSummary() {
        return summary;
    }
}
