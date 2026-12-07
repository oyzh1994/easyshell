package cn.oyzh.easyshell.fx.db.table;

import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;

import java.util.List;

/**
 * 达梦数据表下拉选择框
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class ShellDBTableComboBox extends FXComboBox<String> {

    /**
     * 初始化数据表下拉选项
     *
     * @param schema 模式名
     * @param client 达梦客户端
     */
    public void init(String schema, DBClient client) {
        this.init(schema, null, client);
    }

    /**
     * 初始化数据表下拉选项并选中指定数据表
     *
     * @param schema    模式名
     * @param tableName 数据表名
     * @param client    数据库客户端
     */
    public void init(String schema, String tableName, DBClient client) {
        this.init(null, schema, tableName, client);
    }

    /**
     * 初始化数据表下拉选项并选中指定数据表
     *
     * @param database  库名，可为空
     * @param schema    模式名
     * @param tableName 数据表名
     * @param client    数据库客户端
     */
    public void init(String database, String schema, String tableName, DBClient client) {
        List<? extends DBTable> list = client.selectTablesSimple(database, schema);
        this.setItem(list.parallelStream().map(DBTable::getName).toList());
        if (tableName != null) {
            this.select(tableName);
        }
    }
}
