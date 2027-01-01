package cn.oyzh.easyshell.resp;

/**
 * RESP XADD 参数
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellRespXAddParams {

    private String id;

    public ShellRespXAddParams id(String id) {
        this.id = id;
        return this;
    }

    public ShellRespXAddParams id(ShellRespStreamEntryId id) {
        return this.id(id == null ? null : id.toString());
    }

    public String getId() {
        return id;
    }
}
