package cn.oyzh.easyshell.fx.db.table;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;

import java.util.ArrayList;
import java.util.List;

/**
 * 数据库触发器策略下拉选择框
 *
 * @author oyzh
 * @since 2026-12-02
 */
public class ShellDBTriggerPolicyComboBox extends FXComboBox<String> {

    /**
     * 构造触发器策略下拉选择框
     */
    public ShellDBTriggerPolicyComboBox() {
    }

    /**
     * 构造并初始化触发器策略下拉选择框
     *
     * @param dialect 数据库方言
     */
    public ShellDBTriggerPolicyComboBox(DBDialect dialect) {
        this.init(dialect);
    }

    /**
     * 初始化触发器策略下拉选项
     *
     * @param dialect 数据库方言
     */
    public void init(DBDialect dialect) {
        List<String> items = new ArrayList<>();
        if (dialect == DBDialect.SQLSERVER) {
            // SQLServer：AFTER、INSTEAD OF
            items.add("AFTER INSERT");
            items.add("AFTER UPDATE");
            items.add("AFTER DELETE");
            items.add("INSTEAD OF INSERT");
            items.add("INSTEAD OF UPDATE");
            items.add("INSTEAD OF DELETE");
        } else {
            // 常规数据库：BEFORE、AFTER
            items.add("BEFORE INSERT");
            items.add("BEFORE UPDATE");
            items.add("BEFORE DELETE");
            items.add("AFTER INSERT");
            items.add("AFTER UPDATE");
            items.add("AFTER DELETE");
        }
        this.clearItems();
        this.addItems(items);
    }
}
