package cn.oyzh.easyshell.fx.db;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBSchema;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;

import java.util.List;

/**
 * 数据库模式选择框
 *
 * @author oyzh
 * @since 2026-12-02
 */
public class ShellDBSchemaComboBox extends FXComboBox<String> {

    /**
     * 初始化模式列表
     *
     * @param client 数据库客户端
     */
    public void init(DBClient client) {
        this.init(client, null);
    }

    /**
     * 初始化模式列表并选中指定模式
     *
     * @param client 数据库客户端
     * @param schema 模式名称
     */
    public void init(DBClient client, String schema) {
        this.clearItems();
        List<? extends DBSchema> schemas = client.selectSchemas();
        if (CollectionUtil.isNotEmpty(schemas)) {
            this.setItem(schemas.stream().map(DBSchema::getName).toList());
        }
        if (schema != null) {
            this.select(schema);
        }
    }
}
