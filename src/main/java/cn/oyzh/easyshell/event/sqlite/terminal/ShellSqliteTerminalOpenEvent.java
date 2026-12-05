package cn.oyzh.easyshell.event.sqlite.terminal;

import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
import cn.oyzh.event.Event;

/**
 * SQLite 终端打开事件。
 *
 * @since 2026-11-03
 */
public class ShellSqliteTerminalOpenEvent extends Event<ShellSqliteClient> {

    /**
     * 获取客户端
     *
     * @return 处理结果
     */
    public ShellSqliteClient client() {
        return this.data();
    }
}
