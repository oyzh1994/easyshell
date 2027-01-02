package cn.oyzh.easyshell.trees.db.object;

import cn.oyzh.common.dto.Paging;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.ShellDdlHelper;
import cn.oyzh.easyshell.db.info.ShellInfoTable;
import cn.oyzh.easyshell.db.info.ShellInfoViewFactory;
import cn.oyzh.easyshell.event.db.table.ShellDBTableEventUtil;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.db.scope.ShellDBScopeTarget;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.db.ShellDB18nHelper;
import cn.oyzh.easyshell.util.db.ShellDBCopyHelper;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.object.DBNameObject;
import cn.oyzh.fx.db.param.DBCheckSelectParam;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBForeignKeySelectParam;
import cn.oyzh.fx.db.param.DBRecordDeleteParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBRecordUpdateParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.record.DBRecord;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.db.record.DBRecordFilter;
import cn.oyzh.fx.db.record.DBRecordPrimaryKey;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.svg.glyph.CopySVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.i18n.I18nHelper;
import javafx.application.Platform;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TreeItem;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 数据库表节点
 * <p>
 * 表节点的菜单、清空、截断、转储、导出、克隆与信息入口在此独立实现，
 * 不与视图、函数等其它对象共用父类，方言只需提供实际操作。
 *
 * @param <V> 节点值类型
 * @param <T> 表对象类型
 * @param <C> 客户端类型
 * @param <P> 父节点类型
 * @author oyzh
 * @since 2026-12-02
 */
public abstract class ShellDBTableTreeItem<V extends RichTreeItemValue, T extends DBTable, C extends ShellBaseClient & DBClient, P extends ShellDBTreeItem<?, C>>
        extends ShellDBTreeItem<V, C> {

    /**
     * 表对象
     */
    private final T value;

    /**
     * 表字段缓存
     * <p>
     * 方言列类型由 {@link #columns()} 提供，这里只保存最近一次读取的结果，
     * 主键判断复用同一份数据，方言不必再各写一份缓存字段与判空逻辑。
     */
    private DBColumns<? extends DBColumn> columns;

    /**
     * 构造表节点
     *
     * @param treeView 树视图
     * @param value    表对象
     */
    protected ShellDBTableTreeItem(RichTreeView treeView, T value) {
        super(treeView);
        this.value = value;
        this.initSubGroups();
    }

    /**
     * 初始化表节点下的子对象分组
     * <p>
     * 分组节点只描述类型与数量，不查询数据库；各分组实际子对象在展开或双击时按需加载，
     * 这样表节点立即可展开且不会在加载表列表时额外产生结构查询。
     */
    private void initSubGroups() {
        if (!this.isChildEmpty()) {
            return;
        }
        List<TreeItem<?>> groups = new ArrayList<>();
        groups.add(new ShellDBTableSubGroupTreeItem(this, ShellDBTableSubKind.FIELD));
        groups.add(new ShellDBTableSubGroupTreeItem(this, ShellDBTableSubKind.INDEX));
        if (this.client() != null && this.supportForeignKey()) {
            groups.add(new ShellDBTableSubGroupTreeItem(this, ShellDBTableSubKind.FOREIGN_KEY));
        }
        if (this.client() != null && this.supportTrigger()) {
            groups.add(new ShellDBTableSubGroupTreeItem(this, ShellDBTableSubKind.TRIGGER));
        }
        if (this.client() != null && this.supportCheck()) {
            groups.add(new ShellDBTableSubGroupTreeItem(this, ShellDBTableSubKind.CHECK));
        }
        if (Platform.isFxApplicationThread() || this.getTreeView() == null) {
            this.unfilteredChildren().addAll(groups);
        } else {
            FXUtil.runWait(() -> this.unfilteredChildren().addAll(groups));
        }
    }

    /**
     * 获取表对象
     *
     * @return 表对象
     */
    public T value() {
        return this.value;
    }

    @SuppressWarnings("unchecked")
    @Override
    public P parent() {
        return (P) this.getParent();
    }

    /**
     * 获取表名称
     *
     * @return 表名称
     */
    public String objectName() {
        return this.value == null ? null : this.value.getName();
    }

    /**
     * 获取表名称
     *
     * @return 表名称
     */
    public String tableName() {
        return this.objectName();
    }

    /**
     * 获取字段列表
     * <p>
     * 作用域（库/模式）由 {@link DBClient#applyScope} 统一折算，方言不再各自拼参数。
     *
     * @return 字段列表
     */
    public List<? extends DBColumn> columns() {
        DBColumnSelectParam param = new DBColumnSelectParam(this.dbName(), this.schema(), this.tableName());
        param.setTableName(this.tableName());
        this.client().applyScope(param, this.dbName(), this.schema());
        return this.client().selectColumns(param);
    }

    /**
     * 获取索引列表
     *
     * @return 索引列表
     */
    public List<? extends DBIndex> indexes() {
        return this.client().selectIndexes(this.client().indexesParam(this.dbName(), this.schema(), this.tableName()));
    }

    /**
     * 获取检查约束列表
     *
     * @return 检查约束列表
     */
    public List<? extends DBCheck> checks() {
        return this.client().selectChecks(new DBCheckSelectParam(this.dbName(), this.schema(), this.tableName()));
    }

    /**
     * 获取外键列表
     *
     * @return 外键列表
     */
    public List<? extends DBForeignKey> foreignKeys() {
        if (!this.supportForeignKey()) {
            return List.of();
        }
        return this.client().selectForeignKeys(new DBForeignKeySelectParam(this.dbName(), this.schema(), this.tableName()));
    }

    /**
     * 获取触发器列表
     *
     * @return 触发器列表
     */
    public List<? extends DBTrigger> triggers() {
        if (!this.supportTrigger()) {
            return List.of();
        }
        DBTriggerSelectParam param = DBTriggerSelectParam.of(this.dbName(), this.schema(), this.tableName());
        this.client().applyScope(param, this.dbName(), this.schema());
        return this.client().selectTriggers(param);
    }

    /**
     * 获取字段缓存，首次访问时按需加载
     *
     * @return 字段缓存
     */
    @SuppressWarnings("unchecked")
    protected DBColumns<DBColumn> columnsCache() {
        if (this.columns == null) {
            this.columns = new DBColumns<>((List<DBColumn>) this.columns());
        }
        return (DBColumns<DBColumn>) this.columns;
    }

    /**
     * 清空字段缓存
     */
    protected void clearColumnsCache() {
        this.columns = null;
    }

    /**
     * 获取主键列，优先返回自增列
     * <p>
     * 返回值用泛型方法交付，调用点仍能推断出方言具体列类型，方言无需再各写一份。
     *
     * @return 主键列
     */
    @SuppressWarnings("unchecked")
    public <K extends DBColumn> K getPrimaryKey() {
        List<K> primaryKeys = (List<K>) this.columnsCache().primaryKeys();
        return primaryKeys.isEmpty() ? null : primaryKeys.getFirst();
    }

    /**
     * 判断是否存在主键
     *
     * @return 是否存在
     */
    public boolean hasPrimaryKey() {
        return !this.columnsCache().primaryKeys().isEmpty();
    }

    /**
     * 打开表数据
     * <p>
     * 方言差异只在事件目标节点，由 {@link #dbItem()} 提供。
     */
    public void open() {
        ShellDBTableEventUtil.tableOpen(this, this.dbItem());
    }

    /**
     * 设计表
     * <p>
     * 多数方言在打开设计页前刷新字段节点，H2、SQLite 无需刷新，由 {@link #reloadBeforeDesign()} 控制。
     */
    public void design() {
        if (this.reloadBeforeDesign()) {
            this.reloadChild();
        }
        ShellDBTableEventUtil.designTable(this.value(), this.dbItem());
    }

    /**
     * 打开表设计页并定位到指定页签与子对象
     *
     * @param tabId    表设计页签标识
     * @param itemName 子对象名称
     */
    public void design(String tabId, String itemName) {
        ShellDBTableEventUtil.designTable(this.value(), this.dbItem(), tabId, itemName);
    }

    /**
     * 获取事件目标节点
     *
     * @return 所属作用域节点
     */
    protected ShellDBTreeItem<?, C> dbItem() {
        return this.scopeItem();
    }

    /**
     * 设计表前是否需要刷新字段节点
     *
     * @return 是否需要刷新
     */
    protected boolean reloadBeforeDesign() {
        return true;
    }

    /**
     * 清空表数据
     * <p>
     * 「确认 → 执行 → 发布事件」是各对象族的固定模板，方言只需提供执行细节。
     */
    public void clear() {
        if (MessageBox.confirm(this.confirmClearMessage(), this.getWindow())) {
            try {
                this.clearTable();
                ShellDBTableEventUtil.tableCleared(this, this.dbItem());
            } catch (Exception ex) {
                MessageBox.exception(ex, this.getWindow());
            }
        }
    }

    /**
     * 清空确认文案
     *
     * @return 确认文案
     */
    protected String confirmClearMessage() {
        return ShellI18nHelper.confirmClearTableData(this.tableName());
    }

    /**
     * 执行清空
     */
    protected void clearTable() {
        this.client().clearTable(this.client().table(this.dbName(), this.schema(), this.tableName()));
    }

    /**
     * 清空表数据并重置自增
     */
    public void truncate() {
        if (MessageBox.confirm(ShellI18nHelper.confirmTruncateTable(this.tableName()), this.getWindow())) {
            try {
                this.truncateTable();
                ShellDBTableEventUtil.tableTruncated(this, this.dbItem());
            } catch (Exception ex) {
                MessageBox.exception(ex, this.getWindow());
            }
        }
    }

    /**
     * 执行截断
     */
    protected void truncateTable() {
        this.client().truncateTable(this.client().table(this.dbName(), this.schema(), this.tableName()));
    }

    /**
     * 转储表
     */
    public void dump() {
    }

    /**
     * 导出表
     */
    public void export() {
    }

    /**
     * 克隆表
     *
     * @param includeRecord 是否包含数据
     */
    public void cloneObject(boolean includeRecord) {
        StageManager.showMask(this.getWindow(), () -> this.doCloneTable(includeRecord));
    }

    /**
     * 克隆表实际业务
     * <p>
     * 「复制 → 重新查询 → 挂到表分组」是各对象族的固定模板，作用域由
     * {@link DBClient#applyScope} 折算，方言不再各写一份。
     *
     * @param includeRecord 是否包含数据
     */
    protected void doCloneTable(boolean includeRecord) {
        try {
            String cloneName = this.cloneName();
            this.client().cloneTable(new DBCloneParam(this.dbName(), this.schema(), this.tableName(), cloneName, includeRecord));
            DBTable table = this.client().selectTable(this.client().tableParam(this.dbName(), this.schema(), cloneName));
            // 挂载到表分组：分组基类已统一 addTable(DBTable)，这里只按基类判断，不依赖方言泛型
            if (table != null && this.getParent() instanceof ShellDBTablesTreeItem<?> group) {
                group.addTable(table);
            }
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 生成克隆表名称
     *
     * @return 克隆表名称
     */
    protected String cloneName() {
        return ShellDdlHelper.cloneObjectName(
                this.tableName(), DBUtil.genCloneName(), this.getDialect());
    }

    /**
     * 查看表信息
     */
    public void showInfo() {
        ShellInfoViewFactory.tableInfo(this::loadTableInfo);
    }

    /**
     * 是否展示信息菜单
     *
     * @return 结果
     */
    protected boolean infoSupported() {
        return true;
    }

    /**
     * 删除确认文案
     *
     * @return 确认文案
     */
    protected String confirmDeleteMessage() {
        return ShellI18nHelper.confirmDeleteTable(this.objectName());
    }

    /**
     * 执行删除
     */
    protected void dropObject() {
        ShellDBTreeItem<?, C> item = this.dbItem();
        if (item instanceof ShellDBScopeTarget target) {
            target.dropTable(this.objectName());
        } else {
            this.client().dropTable(this.client().table(this.dbName(), this.schema(), this.objectName()));
        }
    }

    /**
     * 删除后回调
     */
    protected void onDropped() {
        ShellDBTableEventUtil.tableDropped(this);
    }

    /**
     * 执行重命名
     *
     * @param oldName 原名称
     * @param newName 新名称
     */
    protected void renameObject(String oldName, String newName) {
        ShellDBTreeItem<?, C> item = this.dbItem();
        if (item instanceof ShellDBScopeTarget target) {
            target.renameTable(oldName, newName);
        } else {
            this.client().renameTable(new DBRenameParam(this.dbName(), this.schema(), oldName, newName));
        }
    }

    /**
     * 重命名后回调
     *
     * @param oldName 原名称
     * @param newName 新名称
     */
    protected void onRenamed(String oldName, String newName) {
        ShellDBTableEventUtil.tableRenamed(oldName, newName, this);
    }

    /**
     * 克隆表（含数据）的菜单文案
     *
     * @return 菜单文案
     */
    protected String cloneWithDataText() {
        return ShellDB18nHelper.tableTip3();
    }

    /**
     * 克隆表（仅结构）的菜单文案
     *
     * @return 菜单文案
     */
    protected String cloneStructureText() {
        return ShellDB18nHelper.tableTip4();
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>();
        items.add(MenuItemHelper.openTable(this::open));
        if (this.designSupported()) {
            items.add(MenuItemHelper.designTable(this::design));
        }
        if (this.renameSupported()) {
            items.add(MenuItemHelper.renameTable(this::rename));
        }
        if (this.clearSupported()) {
            items.add(MenuItemHelper.clearTable(this::clear));
        }
        if (this.truncateSupported()) {
            items.add(MenuItemHelper.truncateTable(this::truncate));
        }
        items.add(MenuItemHelper.deleteTable(this::delete));
        items.add(MenuItemHelper.separator());
        items.add(MenuItemHelper.dumpData(this::dump));
        items.add(MenuItemHelper.exportData(this::export));
        // 克隆表：包含数据、仅结构
        if (this.cloneSupported()) {
            Menu cloneMenu = MenuItemHelper.menu(I18nHelper.cloneTable(), new CopySVGGlyph());
            cloneMenu.getItems().add(MenuItemHelper.menuItem(this.cloneWithDataText(), () -> this.cloneObject(true)));
            if (this.cloneStructureSupported()) {
                cloneMenu.getItems().add(MenuItemHelper.menuItem(this.cloneStructureText(), () -> this.cloneObject(false)));
            }
            items.add(cloneMenu);
        }
        if (this.infoSupported()) {
            items.add(MenuItemHelper.tableInfo(this::showInfo));
        }
        this.appendMenuItems(items);
        ShellDBCopyHelper.appendObjectMenu(items, this, this.tableName());
        return items;
    }

    /**
     * 是否支持设计表
     *
     * @return 结果
     */
    protected boolean designSupported() {
        return true;
    }

    /**
     * 是否支持重命名
     *
     * @return 结果
     */
    protected boolean renameSupported() {
        return true;
    }

    /**
     * 是否支持清空
     *
     * @return 结果
     */
    protected boolean clearSupported() {
        return true;
    }

    /**
     * 是否支持截断
     *
     * @return 结果
     */
    protected boolean truncateSupported() {
        return true;
    }

    /**
     * 是否支持克隆
     *
     * @return 结果
     */
    protected boolean cloneSupported() {
        return true;
    }

    /**
     * 是否支持仅结构克隆
     *
     * @return 结果
     */
    protected boolean cloneStructureSupported() {
        return true;
    }

    /**
     * 追加方言菜单
     *
     * @param items 菜单列表
     */
    protected void appendMenuItems(List<MenuItem> items) {
    }

    @Override
    public void delete() {
        if (!MessageBox.confirm(this.confirmDeleteMessage(), this.getWindow())) {
            return;
        }
        StageManager.showMask(StageManager.getFrontWindow(), () -> {
            try {
                this.dropObject();
                this.onDropped();
                super.remove();
            } catch (Exception ex) {
                MessageBox.exception(ex, this.getWindow());
            }
        });
    }

    @Override
    public void rename() {
        String name = MessageBox.prompt(I18nHelper.pleaseInputName(), this.objectName(), this.getWindow());
        // 名称为null或者跟当前名称相同，则忽略
        if (name == null || Objects.equals(name, this.objectName())) {
            return;
        }
        // 检查名称
        if (StringUtil.isBlank(name)) {
            MessageBox.warn(I18nHelper.pleaseInputContent(), this.getWindow());
            return;
        }
        String oldName = this.objectName();
        StageManager.showMask(StageManager.getFrontWindow(), () -> {
            try {
                this.renameObject(oldName, name);
                this.setObjectName(name);
                this.refresh();
                this.onRenamed(oldName, name);
            } catch (Exception ex) {
                MessageBox.exception(ex, this.getWindow());
            }
        });
    }

    /**
     * 设置对象名称
     * <p>
     * 默认写入名称公共模型，方言对象不支持时自行覆盖。
     *
     * @param name 新名称
     */
    protected void setObjectName(String name) {
        if (this.value instanceof DBNameObject object) {
            object.setName(name);
        }
    }

    @Override
    public void onPrimarySingleClick() {
        // 打开表会创建标签页并显示遮罩，如果首击立即打开，双击的第二击会被遮罩/加载打断导致双击不稳定；
        // 因此延迟到双击判定窗口之后再打开，双击时由 onPrimaryDoubleClick 取消打开，专用于展开/收缩子分组
        // this.open();
        this.getTreeView().delayOpenTable(this);
    }

    @Override
    public void onPrimaryDoubleClick() {
        // 双击整行由 JavaFX 默认行为切换展开/收缩子分组；取消单击挂起的打开动作，避免双击后误打开表
        this.getTreeView().cancelDelayOpenTable();
    }

    @Override
    public void reloadChild() {
        // 重新加载意味着表结构可能已变更，字段缓存随之失效
        this.clearColumnsCache();
        super.reloadChild();
    }

    @Override
    public void loadChild() {
        try {
            DBTableSelectParam param = new DBTableSelectParam(this.dbName(), this.schema());
            param.setFull(true);
            param.setTableName(this.tableName());
            this.client().applyScope(param, this.dbName(), this.schema());
            DBTable table = this.client().selectTable(param);
            if (table != null && this.value() instanceof ObjectCopier copier) {
                copier.copy(table);
            }
            super.loadChild();
            this.initSubGroups();
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    // ===== 表记录 =====

    /**
     * 分页查询表记录
     * <p>
     * 记录页与方言无关：主键类型统一为 {@link DBRecordPrimaryKey}，记录类型统一为 {@link DBRecord}，
     * 各方言不再各写一份「拼参数 → 查询 → 统计 → 组装分页」的模板。
     *
     * @param pageNo  页码
     * @param limit   每页大小
     * @param filters 过滤条件
     * @param columns 列信息
     * @return 分页结果
     */
    public Paging<? extends DBRecord> recordPage(long pageNo, long limit,
                                                 List<? extends DBRecordFilter> filters,
                                                 List<? extends DBColumn> columns) {
        DBRecordSelectParam<DBColumn, DBRecordPrimaryKey<?>> param =
                new DBRecordSelectParam<>(this.dbName(), this.schema());
        param.setLimit(limit);
        param.setStart(pageNo * limit);
        param.setFilters(filters);
        param.setColumns(ShellDBTableTreeItem.cast(columns));
        param.setTableName(this.tableName());
        this.client().applyScope(param, this.dbName(), this.schema());
        List<? extends DBRecord> rows = this.client().selectRecords(param);
        long count = this.client().selectRecordCount(param);
        Paging<DBRecord> paging = new Paging<>(ShellDBTableTreeItem.cast(rows), limit, count);
        paging.currentPage(pageNo);
        return paging;
    }

    /**
     * 新增表记录
     *
     * @param recordData 记录数据
     * @return 受影响行数
     */
    public long insertRecord(DBRecordData recordData) {
        return this.insertRecord(recordData, null);
    }

    /**
     * 新增表记录
     *
     * @param recordData 记录数据
     * @param primaryKey 主键
     * @return 受影响行数
     */
    public long insertRecord(DBRecordData recordData, DBRecordPrimaryKey<?> primaryKey) {
        DBRecordInsertParam<DBRecordPrimaryKey<?>> param =
                new DBRecordInsertParam<>(this.dbName(), this.schema());
        param.setRecord(recordData);
        param.setPrimaryKey(primaryKey);
        param.setTableName(this.tableName());
        this.client().applyScope(param, this.dbName(), this.schema());
        return this.client().insertRecord(param);
    }

    /**
     * 删除表记录
     *
     * @param recordData 记录数据
     * @return 受影响行数
     */
    public long deleteRecord(DBRecordData recordData) {
        DBRecordDeleteParam<DBRecordPrimaryKey<?>> param =
                new DBRecordDeleteParam<>(this.dbName(), this.schema());
        param.setRecord(recordData);
        param.setTableName(this.tableName());
        this.client().applyScope(param, this.dbName(), this.schema());
        return this.client().deleteRecord(param);
    }

    /**
     * 删除表记录
     *
     * @param primaryKey 主键
     * @return 受影响行数
     */
    public long deleteRecord(DBRecordPrimaryKey<?> primaryKey) {
        DBRecordDeleteParam<DBRecordPrimaryKey<?>> param =
                new DBRecordDeleteParam<>(this.dbName(), this.schema());
        param.setPrimaryKey(primaryKey);
        param.setTableName(this.tableName());
        this.client().applyScope(param, this.dbName(), this.schema());
        return this.client().deleteRecord(param);
    }

    /**
     * 查询单条表记录
     *
     * @param primaryKey 主键
     * @return 表记录
     */
    public DBRecord selectRecord(DBRecordPrimaryKey<?> primaryKey) {
        DBRecordSelectParam<DBColumn, DBRecordPrimaryKey<?>> param =
                new DBRecordSelectParam<>(this.dbName(), this.schema());
        param.setPrimaryKey(primaryKey);
        param.setTableName(this.tableName());
        this.client().applyScope(param, this.dbName(), this.schema());
        return this.client().selectRecord(param);
    }

    /**
     * 更新表记录
     *
     * @param recordData 记录数据
     * @param primaryKey 主键
     * @return 受影响行数
     */
    public long updateRecord(DBRecordData recordData, DBRecordPrimaryKey<?> primaryKey) {
        DBRecordUpdateParam<DBRecordPrimaryKey<?>> param =
                new DBRecordUpdateParam<>(this.dbName(), this.schema());
        param.setUpdateRecord(recordData);
        param.setPrimaryKey(primaryKey);
        param.setTableName(this.tableName());
        this.client().applyScope(param, this.dbName(), this.schema());
        return this.client().updateRecord(param);
    }

    /**
     * 更新表记录
     *
     * @param recordData         记录数据
     * @param originalRecordData 原始记录数据
     * @return 受影响行数
     */
    public long updateRecord(DBRecordData recordData, DBRecordData originalRecordData) {
        DBRecordUpdateParam<DBRecordPrimaryKey<?>> param =
                new DBRecordUpdateParam<>(this.dbName(), this.schema());
        param.setUpdateRecord(recordData);
        param.setRecord(originalRecordData);
        param.setTableName(this.tableName());
        this.client().applyScope(param, this.dbName(), this.schema());
        return this.client().updateRecord(param);
    }

    /**
     * 泛型擦除转换
     * <p>
     * 记录页的字段、记录集合在各方言间只有具体类型不同，查询参数要求精确类型，
     * 这里统一做一次受控转换，避免每个调用点重复写强制类型转换。
     *
     * @param list 原始集合
     * @param <T>  目标元素类型
     * @return 转换后的集合
     */
    @SuppressWarnings("unchecked")
    private static <T> List<T> cast(List<?> list) {
        return (List<T>) list;
    }

//    @Override
//    public boolean itemVisible() {
//        return this.isVisible();
//    }

    /**
     * 加载表信息
     * <p>
     * 注释、表空间、建表语句是各方言表模型的公共信息，默认实现已足够；
     * 引擎、字符集、表类型等方言专属字段由对应方言覆写补充。
     *
     * @return 信息
     */
    protected ShellInfoTable loadTableInfo() {
        DBTableSelectParam param = new DBTableSelectParam(this.dbName(), this.schema());
        param.setFull(true);
        param.setTableName(this.tableName());
        this.client().applyScope(param, this.dbName(), this.schema());
        DBTable table = this.client().selectTable(param);
        if (table == null) {
            return null;
        }
        return ShellInfoTable.of(this.getDialect(), table.getName())
                .comment(table.getComment())
                .tableSpace(table.getTableSpace())
                .createDefinition(table.getCreateDefinition());
    }

}
