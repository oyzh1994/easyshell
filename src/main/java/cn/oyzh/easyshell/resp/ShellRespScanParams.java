package cn.oyzh.easyshell.resp;

/**
 * RESP SCAN 参数（屏蔽驱动差异）
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellRespScanParams {

    public static final String SCAN_POINTER_START = "0";

    private String match;
    private int count = 10;

    public ShellRespScanParams match(String match) {
        this.match = match;
        return this;
    }

    public ShellRespScanParams count(int count) {
        this.count = count;
        return this;
    }

    public String getMatch() {
        return match;
    }

    public int getCount() {
        return count;
    }
}
