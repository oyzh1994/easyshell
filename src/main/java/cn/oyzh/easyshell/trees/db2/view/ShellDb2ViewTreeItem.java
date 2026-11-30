package cn.oyzh.easyshell.trees.db2.view;

import cn.oyzh.common.dto.Paging;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.db2.column.Db2Column;
import cn.oyzh.easyshell.db2.column.Db2Columns;
import cn.oyzh.easyshell.db2.record.Db2DeleteRecordParam;
import cn.oyzh.easyshell.db2.record.Db2InsertRecordParam;
import cn.oyzh.easyshell.db2.record.Db2Record;
import cn.oyzh.easyshell.db2.record.Db2RecordFilter;
import cn.oyzh.easyshell.db2.record.Db2RecordPrimaryKey;
import cn.oyzh.easyshell.db2.record.Db2SelectRecordParam;
import cn.oyzh.easyshell.db2.record.Db2UpdateRecordParam;
import cn.oyzh.easyshell.db2.view.Db2View;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.event.db2.ShellDb2EventUtil;
import cn.oyzh.easyshell.trees.db2.ShellDb2TreeItem;
import cn.oyzh.easyshell.trees.db2.schema.ShellDb2SchemaTreeItem;
import cn.oyzh.easyshell.util.db2.ShellDb2ViewFactory;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.gui.menu.MenuItemHelper;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.MenuItem;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Db2数据库树视图节点
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class ShellDb2ViewTreeItem extends ShellDb2TreeItem<ShellDb2ViewTreeItemValue> {

    /**
     * 当前值
     */
    private final Db2View value;

    /**
     * 获取视图值
     *
     * @return 视图值
     */
    public Db2View value() {
        return value;
    }

    /**
     * 构造Db2数据库树视图节点
     *
     * @param view     视图
     * @param treeView 树视图
     */
    public ShellDb2ViewTreeItem(Db2View view, RichTreeView treeView) {
        super(treeView);
        super.setFilterable(true);
        this.value = view;
        this.setValue(new ShellDb2ViewTreeItemValue(this));
    }

    @Override
    public ShellDb2ViewsTreeItem parent() {
        return (ShellDb2ViewsTreeItem) super.parent();
    }

    /**
     * 获取Db2数据库客户端
     *
     * @return Db2数据库客户端
     */
    public ShellDb2Client client() {
        return this.parent().client();
    }

    /**
     * 获取模式名称
     *
     * @return 模式名称
     */
    public String schema() {
        return this.parent().schema();
    }

    /**
     * 获取连接信息
     *
     * @return 连接信息
     */
    public ShellConnect info() {
        return this.parent().info();
    }

    /**
     * 获取视图列
     *
     * @return 视图列
     */
    public Db2Columns viewColumns() {
        this.value.setColumns(new Db2Columns(this.columns()));
        return this.value.getColumns();
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>();
        FXMenuItem open = MenuItemHelper.openView(this::onPrimaryDoubleClick);
        items.add(open);
        FXMenuItem design = MenuItemHelper.designView(this::designView);
        items.add(design);
        FXMenuItem renameView = MenuItemHelper.renameView(this::rename);
        items.add(renameView);
        FXMenuItem delete = MenuItemHelper.deleteView(this::delete);
        items.add(delete);
        items.add(MenuItemHelper.separator());
        FXMenuItem cloneView = MenuItemHelper.cloneView(this::cloneView);
        items.add(cloneView);
        FXMenuItem info = MenuItemHelper.viewInfo(this::viewInfo);
        items.add(info);
        return items;
    }

    /**
     * 克隆视图
     */
    private void cloneView() {
        StageManager.showMask(this.getWindow(), this::doCloneView);
    }

    /**
     * 执行克隆视图
     */
    private void doCloneView() {
        try {
            String cloneView = this.viewName() + DBUtil.genCloneName();
            this.dbItem().cloneView(this.viewName(), cloneView);
            Db2View view = this.dbItem().selectView(cloneView);
            this.dbItem().getViewTypeChild().addView(view);
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 视图信息
     */
    private void viewInfo() {
        ShellDb2ViewFactory.viewInfo(this);
    }

    /**
     * 设计视图
     */
    private void designView() {
        ShellDb2EventUtil.designView(this.value, this.dbItem());
    }

    @Override
    public void delete() {
        if (!MessageBox.confirm(ShellI18nHelper.confirmDeleteView(this.value.getName()), this.getWindow())) {
            return;
        }
        try {
            this.dbItem().dropView(this.value);
            ShellDb2EventUtil.dropView(this);
//            this.parent().clearViewSize();
            super.remove();
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 获取所属模式节点
     *
     * @return 模式节点
     */
    public ShellDb2SchemaTreeItem dbItem() {
        return this.parent().parent();
    }

    /**
     * 分页查询记录
     *
     * @param pageNo  页码
     * @param limit   每页数量
     * @param filters 过滤条件
     * @param columns 列
     * @return 分页数据
     */
    public Paging<Db2Record> recordPage(long pageNo, long limit, List<Db2RecordFilter> filters, List<Db2Column> columns) {
        Db2SelectRecordParam param = new Db2SelectRecordParam();
        param.setLimit(limit);
        param.setFilters(filters);
        param.setColumns(columns);
        param.setStart(pageNo * limit);
        param.setSchema(this.schema());
        param.setTableName(this.viewName());
        List<Db2Record> records = this.client().viewRecords(
                this.schema(), this.viewName(), pageNo * limit, limit, filters, columns);
        long count = this.client().selectRecordCount(param);
        Paging<Db2Record> paging = new Paging<>(records, limit, count);
        paging.currentPage(pageNo);
        return paging;
    }

    /**
     * 获取连接名称
     *
     * @return 连接名称
     */
    public String infoName() {
        return this.parent().infoName();
    }

    /**
     * 查询列
     *
     * @return 列
     */
    public Db2Columns columns() {
        return new Db2Columns(this.client().viewColumns(this.schema(), this.viewName()));
    }

    @Override
    public void onPrimaryDoubleClick() {
        ShellDb2EventUtil.viewOpen(this, this.dbItem());
    }

    /**
     * 获取主键列，优先返回自动递增列
     *
     * @return 主键列
     */
    public Db2Column getPrimaryKey() {
        if (this.value.getColumns() == null) {
            this.viewColumns();
        }
        Db2Column dbColumn = null;
        if (this.value.columns() != null) {
            for (Db2Column column : this.value.columns().primaryKeys()) {
                if (column.isAutoIncrement()) {
                    return column;
                }
            }
            for (Db2Column column : this.value.columns().primaryKeys()) {
                return column;
            }
        }
        return dbColumn;
    }

    /**
     * 判断视图是否可更新
     *
     * @return 是否可更新
     */
    public boolean isUpdatable() {
        return this.value.isUpdatable();
    }

    /**
     * 获取视图名称
     *
     * @return 视图名称
     */
    public String viewName() {
        return this.value.getName();
    }

    /**
     * 新增记录
     *
     * @param recordData 记录数据
     * @return 影响行数
     */
    public int insertRecord(DBRecordData recordData) {
        return this.insertRecord(recordData, null);
    }

    /**
     * 新增记录
     *
     * @param recordData 记录数据
     * @param primaryKey 主键
     * @return 影响行数
     */
    public int insertRecord(DBRecordData recordData, Db2RecordPrimaryKey primaryKey) {
        Db2InsertRecordParam param = new Db2InsertRecordParam();
        param.setRecord(recordData);
        param.setSchema(this.schema());
        param.setPrimaryKey(primaryKey);
        param.setTableName(this.viewName());
        return this.client().insertRecord(param);
    }

    /**
     * 删除记录
     *
     * @param recordData 记录数据
     * @return 影响行数
     */
    public int deleteRecord(DBRecordData recordData) {
        Db2DeleteRecordParam param = new Db2DeleteRecordParam();
        param.setRecord(recordData);
        param.setSchema(this.schema());
        param.setTableName(this.viewName());
        return this.client().deleteRecord(param);
    }

    /**
     * 删除记录
     *
     * @param primaryKey 主键
     * @return 影响行数
     */
    public int deleteRecord(Db2RecordPrimaryKey primaryKey) {
        Db2DeleteRecordParam param = new Db2DeleteRecordParam();
        param.setSchema(this.schema());
        param.setTableName(this.viewName());
        param.setPrimaryKey(primaryKey);
        return this.client().deleteRecord(param);
    }

    /**
     * 查询记录
     *
     * @param primaryKey 主键
     * @return 记录
     */
    public Db2Record selectRecord(Db2RecordPrimaryKey primaryKey) {
        Db2SelectRecordParam param = new Db2SelectRecordParam();
        param.setSchema(this.schema());
        param.setTableName(this.viewName());
        param.setPrimaryKey(primaryKey);
        return this.client().selectRecord(param);
    }

    /**
     * 修改记录
     *
     * @param recordData 记录数据
     * @param primaryKey 主键
     * @return 影响行数
     */
    public int updateRecord(DBRecordData recordData, Db2RecordPrimaryKey primaryKey) {
        Db2UpdateRecordParam param = new Db2UpdateRecordParam();
        param.setSchema(this.schema());
        param.setTableName(this.viewName());
        param.setPrimaryKey(primaryKey);
        param.setUpdateRecord(recordData);
        return this.client().updateRecord(param);
    }

    /**
     * 修改记录
     *
     * @param recordData         记录数据
     * @param originalRecordData 原始记录数据
     * @return 影响行数
     */
    public int updateRecord(DBRecordData recordData, DBRecordData originalRecordData) {
        Db2UpdateRecordParam param = new Db2UpdateRecordParam();
        param.setSchema(this.schema());
        param.setTableName(this.viewName());
        param.setUpdateRecord(recordData);
        param.setRecord(originalRecordData);
        return this.client().updateRecord(param);
    }

    @Override
    public void rename() {
        try {
            String newName = MessageBox.prompt(I18nHelper.pleaseInputName(), this.viewName(), this.getWindow());
            // 名称为null或者跟当前名称相同，则忽略
            if (newName == null || Objects.equals(newName, this.viewName())) {
                return;
            }
            // 检查名称
            if (StringUtil.isBlank(newName)) {
                MessageBox.warn(I18nHelper.pleaseInputContent(), this.getWindow());
                return;
            }
            String oldName = this.viewName();
            // 修改名称
            this.dbItem().renameView(oldName, newName);
            this.value.setName(newName);
            this.refresh();
            ShellDb2EventUtil.viewRenamed(oldName, newName, this.dbItem());
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, this.getWindow());
        }
    }
}
