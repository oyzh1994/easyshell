package cn.oyzh.easyshell.fx.db;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDatabase;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;

import java.util.List;

/**
 * 数据库下拉选择框
 *
 * @author oyzh
 * @since 2026-12-02
 */
public class ShellDBDatabaseComboBox extends FXComboBox<String> {

    /**
     * 初始化数据库下拉选项
     *
     * @param client 客户端
     */
    public void init(DBClient client) {
        this.init(client, null);
    }

    /**
     * 初始化数据库下拉选项并选中指定数据库
     *
     * @param client 客户端
     * @param dbName 数据库名称
     */
    public void init(DBClient client, String dbName) {
        this.clearItems();
        List<? extends DBDatabase> databases = client.selectDatabases();
        if (CollectionUtil.isNotEmpty(databases)) {
            this.setItem(databases.parallelStream().map(DBDatabase::getName).toList());
        }
        if (StringUtil.isNotBlank(dbName)) {
            this.select(dbName);
        }
    }
}
