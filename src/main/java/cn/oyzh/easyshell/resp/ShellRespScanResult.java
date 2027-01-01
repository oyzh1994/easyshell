package cn.oyzh.easyshell.resp;

import java.util.List;

/**
 * RESP SCAN 结果（屏蔽驱动差异）
 *
 * @param <T> 元素类型
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellRespScanResult<T> {

    private final String cursor;
    private final List<T> result;

    public ShellRespScanResult(String cursor, List<T> result) {
        this.cursor = cursor;
        this.result = result;
    }

    public String getCursor() {
        return cursor;
    }

    public List<T> getResult() {
        return result;
    }

    public boolean isIterationFinished() {
        return ShellRespScanParams.SCAN_POINTER_START.equals(cursor);
    }
}
