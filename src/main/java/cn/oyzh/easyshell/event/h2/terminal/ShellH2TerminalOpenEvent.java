package cn.oyzh.easyshell.event.h2.terminal;

import cn.oyzh.easyshell.h2.ShellH2Client;
import cn.oyzh.event.Event;

/**
 * H2 终端打开事件。
 *
 * @since 2026-11-29
 */
public class ShellH2TerminalOpenEvent extends Event<ShellH2Client> {

    private String schema;

    /**
     * 获取客户端
     *
     * @return 处理结果
     */
    public ShellH2Client client() {
        return this.data();
    }

    /**
     * 获取Schema
     *
     * @return 获取到的Schema
     */
    public String getSchema() {
        return this.schema;
    }

    /**
     * 设置Schema
     *
     * @param schema 参数
     */
    public void setSchema(String schema) {
        this.schema = schema;
    }
}
