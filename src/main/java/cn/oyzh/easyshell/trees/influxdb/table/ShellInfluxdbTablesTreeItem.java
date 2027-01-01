package cn.oyzh.easyshell.trees.influxdb.table;

import cn.oyzh.easyshell.influxdb.ShellInfluxdbClient;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;
import javafx.scene.control.MenuItem;

import java.util.ArrayList;
import java.util.List;

/**
 * InfluxDB 表（measurement）分组节点。
 * <p>
 * measurement 由写入数据点隐式创建，没有 CREATE TABLE DDL，因此不提供「新增表」入口；
 * 可在表记录页直接新增记录来产生新的 measurement。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellInfluxdbTablesTreeItem extends ShellDBTablesTreeItem<ShellInfluxdbClient> {

    /**
     * 构造表分组节点
     *
     * @param treeView 树视图
     */
    public ShellInfluxdbTablesTreeItem(RichTreeView treeView) {
        super(treeView);
    }

    @Override
    protected List<? extends DBTable> selectItems() {
        DBTableSelectParam param = new DBTableSelectParam(this.dbName(), this.schema());
        return new ArrayList<>(this.client().selectTables(param));
    }

    @Override
    protected MenuItem createAddMenuItem() {
        // InfluxDB 没有 CREATE MEASUREMENT，隐藏新增表菜单
        return null;
    }

    @Override
    protected MenuItem createReloadMenuItem() {
        return MenuItemHelper.reloadDatabase(this::reloadChild);
    }

    /**
     * 追加表节点
     *
     * @param table 表对象
     */
    public void addTableItem(DBTable table) {
        this.addItem(table);
    }
}
