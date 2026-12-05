package cn.oyzh.easyshell.event.mongo.terminal;

import cn.oyzh.easyshell.mongo.ShellMongoClient;
import cn.oyzh.event.Event;

/**
 * mongodb终端关闭事件
 *
 * @author oyzh
 * @since 2026-06-16
 */
public class ShellMongoTerminalCloseEvent extends Event<ShellMongoClient> {

    /**
     * 数据库名称
     */
    private String dbName;

    /**
     * 获取数据库名称
     *
     * @return 获取到的数据库名称
     */
    public String getDbName() {
        return dbName;
    }

    /**
     * 设置数据库名称
     *
     * @param dbName 数据库名称
     */
    public void setDbName(String dbName) {
        this.dbName = dbName;
    }
}
