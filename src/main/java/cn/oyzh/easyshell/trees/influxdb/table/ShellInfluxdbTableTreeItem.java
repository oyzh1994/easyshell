package cn.oyzh.easyshell.trees.influxdb.table;

import cn.oyzh.easyshell.db.info.ShellInfoTable;
import cn.oyzh.easyshell.influxdb.ShellInfluxdbClient;
import cn.oyzh.easyshell.influxdb.object.InfluxdbTable;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBTableTreeItemValue;
import cn.oyzh.easyshell.util.influxdb.ShellInfluxdbViewFactory;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;
import cn.oyzh.i18n.I18nHelper;

/**
 * InfluxDB 表（measurement）节点。
 * <p>
 * 菜单统一由 {@link ShellDBTableTreeItem} 生成，仅关闭引擎不支持的仅结构克隆；支持打开记录、
 * 设计表、重命名（SELECT INTO 重建）、清空/截断（两者均以 DELETE FROM 清空全部点）、
 * 删除（DROP MEASUREMENT）、转储、导出、克隆（仅含数据）、表信息与复制对象名称。
 * 表设计入口与其他数据库保持一致，InfluxDB 无建表/改表 DDL，保存时由客户端返回不支持提示。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellInfluxdbTableTreeItem extends ShellDBTableTreeItem<ShellDBTableTreeItemValue, DBTable, ShellInfluxdbClient, ShellDBTablesTreeItem<ShellInfluxdbClient>> {

    /**
     * 构造表节点
     *
     * @param table    表对象
     * @param treeView 树视图
     */
    public ShellInfluxdbTableTreeItem(DBTable table, RichTreeView treeView) {
        super(treeView, table);
        this.setValue(new ShellDBTableTreeItemValue(this));
    }

    @Override
    protected boolean designSupported() {
        // 为统一交互开放表设计；measurement 字段/标签由写入点隐式决定，保存时由客户端提示不支持 CREATE/ALTER
        return true;
    }

    @Override
    protected boolean cloneStructureSupported() {
        // InfluxDB 没有独立于数据点的表结构，无法仅克隆结构
        return false;
    }

    @Override
    protected void dropObject() {
        this.client().dropTable(this.client().table(this.dbName(), null, this.tableName()));
    }

    @Override
    protected void renameObject(String oldName, String newName) {
        this.client().renameTable(new DBRenameParam(this.dbName(), null, oldName, newName));
    }

    @Override
    protected void onRenamed(String oldName, String newName) {
        super.onRenamed(oldName, newName);
        this.clearColumnsCache();
        this.parent().doSort();
    }

    @Override
    public void dump() {
        ShellInfluxdbViewFactory.dumpData(this.client(), this.dbName(), this.tableName(), 2, 0);
    }

    @Override
    public void export() {
        ShellInfluxdbViewFactory.exportData(this.client(), this.dbName(), this.tableName(), 0, null);
    }

    @Override
    protected ShellInfoTable loadTableInfo() {
        InfluxdbTable table = this.client().selectTable(this.client().tableParam(this.dbName(), null, this.tableName()));
        if (table == null) {
            return null;
        }
        return ShellInfoTable.of(DBDialect.INFLUXDB, table.getName())
                .type(table.getType())
                .comment(table.getComment());
    }

    @Override
    protected String cloneWithDataText() {
        return I18nHelper.data();
    }
}
