package cn.oyzh.easyshell.event.db;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.event.Event;
import cn.oyzh.event.EventFormatter;

/**
 * 打印sql事件
 *
 * @author oyzh
 * @since 2025-11-11
 */
public class ShellDBPrintSqlEvent extends Event<String> implements EventFormatter {

    /**
     * 连接
     */
    private ShellConnect connect;

    /**
     * 设置Connect
     *
     * @param connect 参数
     */
    public void setConnect(ShellConnect connect) {
        this.connect = connect;
    }

    @Override
    public String eventFormat() {
        return " " + this.connect.getName() + " > " + this.data();
    }
}
