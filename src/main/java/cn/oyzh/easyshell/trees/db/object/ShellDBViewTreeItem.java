package cn.oyzh.easyshell.trees.db.object;

import cn.oyzh.common.dto.Paging;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.ShellDdlHelper;
import cn.oyzh.easyshell.db.data.ShellDataViewFactory;
import cn.oyzh.easyshell.db.info.ShellInfoDefinition;
import cn.oyzh.easyshell.db.info.ShellInfoViewFactory;
import cn.oyzh.easyshell.event.db.view.ShellDBViewEventUtil;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.trees.db.scope.ShellDBScopeTarget;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.db.ShellDBCopyHelper;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.object.DBNameObject;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBRecordDeleteParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBRecordUpdateParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.record.DBRecord;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.db.record.DBRecordFilter;
import cn.oyzh.fx.db.record.DBRecordPrimaryKey;
import cn.oyzh.fx.db.util.DBColumnUtil;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.MenuItem;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 数据库视图节点
 * <p>
 * 视图节点的打开、设计、克隆与信息入口在此独立实现，
 * 不与表、函数等其它对象共用父类，方言只需提供实际操作。
 *
 * @param <V> 节点值类型
 * @param <T> 视图对象类型
 * @param <C> 客户端类型
 * @param <P> 父节点类型
 * @author oyzh
 * @since 2026-12-02
 */
public abstract class ShellDBViewTreeItem<V extends RichTreeItemValue, T extends DBView, C extends ShellBaseClient & DBClient, P extends ShellDBTreeItem<?, C>>
        extends ShellDBTreeItem<V, C> {

    /**
     * 视图对象
     */
    private final T value;

    /**
     * 构造视图节点
     *
     * @param treeView 树视图
     * @param value    视图对象
     */
    protected ShellDBViewTreeItem(RichTreeView treeView, T value) {
        super(treeView);
        this.value = value;
    }

    /**
     * 获取视图对象
     *
     * @return 视图对象
     */
    public T value() {
        return this.value;
    }

    /**
     * 获取视图名称
     *
     * @return 视图名称
     */
    public String viewName() {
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
        DBColumnSelectParam param = new DBColumnSelectParam(this.dbName(), this.schema(), this.viewName());
        param.setTableName(this.viewName());
        this.client().applyScope(param, this.dbName(), this.schema());
        return this.client().viewColumns(param);
    }

    /**
     * 加载字段列表并写入视图对象
     * <p>
     * 视图的字段保存在视图对象上，记录页与主键判断都从这里取，方言无需各写一份回填逻辑。
     *
     * @return 字段列表
     */
    public DBColumns<? extends DBColumn> viewColumns() {
        this.value().setColumns(DBColumns.of(this.columns()));
        return this.value().getColumns();
    }

    /**
     * 获取主键列，优先返回自增列
     *
     * @param <K> 字段类型
     * @return 主键列
     */
    @SuppressWarnings("unchecked")
    public <K extends DBColumn> K getPrimaryKey() {
        if (this.value().getColumns() == null) {
            this.viewColumns();
        }
        return (K) DBColumnUtil.getPrimaryKey(this.value().columns());
    }

    /**
     * 视图是否可更新
     *
     * @return 是否可更新
     */
    public boolean isUpdatable() {
        return this.value().isUpdatable();
    }

    @SuppressWarnings("unchecked")
    @Override
    public P parent() {
        return (P) this.getParent();
    }

    /**
     * 获取视图名称
     *
     * @return 视图名称
     */
    public String objectName() {
        return this.value == null ? null : this.value.getName();
    }

    /**
     * 打开视图数据
     * <p>
     * 方言差异只在事件目标节点，由 {@link #dbItem()} 提供。
     */
    public void open() {
        ShellDBViewEventUtil.viewOpen(this, this.dbItem());
    }

    /**
     * 设计视图
     */
    public void design() {
        ShellDBViewEventUtil.designView(this.value(), this.dbItem());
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
     * 导出视图
     * <p>
     * 旧实现仅 H2/SQLite 方言各自覆写、其余方言为空，导致视图右键菜单没有导出入口。
     * 现统一走数据工作流工厂，按视图对象类别打开导出页并预选当前视图；
     * 方言若需保留自有导出页仍可覆写本方法（H2/SQLite 的覆写保留）。
     */
    public void export() {
        // 旧实现：空方法，仅部分方言覆写
        // ShellDataViewFactory.exportData(this.client(), this.dataScope(), this.viewName());
        ShellDataViewFactory.exportData(this.client(), this.dataScope(), this.viewName(), 0, null, true);
    }

    /**
     * 克隆视图
     * <p>
     * 「遮罩 → 执行」是各对象族的固定模板，方言只需提供执行细节。
     */
    public void cloneObject() {
        StageManager.showMask(this.getWindow(), this::doCloneView);
    }

    /**
     * 克隆视图实际业务
     * <p>
     * 「复制 → 重新查询 → 挂到视图分组」是各对象族的固定模板，作用域由
     * {@link DBClient#applyScope} 折算，方言不再各写一份。
     */
    protected void doCloneView() {
        try {
            String cloneName = this.cloneName();
            this.client().cloneView(new DBCloneParam(this.dbName(), this.schema(), this.viewName(), cloneName, false));
            DBView view = this.client().selectView(this.client().viewParam(this.dbName(), this.schema(), cloneName));
            // 挂载到视图分组：分组基类已统一 addView(DBView)，这里只按基类判断，不依赖方言泛型
            if (view != null && this.getParent() instanceof ShellDBViewsTreeItem<?> group) {
                group.addView(view);
            }
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 生成克隆视图名称
     *
     * @return 克隆视图名称
     */
    protected String cloneName() {
        return ShellDdlHelper.cloneObjectName(
                this.viewName(), DBUtil.genCloneName(), this.getDialect());
    }

    /**
     * 查看视图信息
     */
    public void showInfo() {
        ShellInfoViewFactory.viewInfo(this::loadViewInfo);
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
        return ShellI18nHelper.confirmDeleteView(this.objectName());
    }

    /**
     * 执行删除
     */
    protected void dropObject() {
        DBView view = this.value();
        ShellDBTreeItem<?, C> item = this.dbItem();
        if (item instanceof ShellDBScopeTarget target) {
            target.dropView(view);
        } else {
            this.client().dropView(view);
        }
    }

    /**
     * 删除后回调
     */
    protected void onDropped() {
        ShellDBViewEventUtil.dropView(this);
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
            target.renameView(oldName, newName);
        } else {
            this.client().renameView(new DBRenameParam(this.dbName(), this.schema(), oldName, newName));
        }
    }

    /**
     * 重命名后回调
     *
     * @param oldName 原名称
     * @param newName 新名称
     */
    protected void onRenamed(String oldName, String newName) {
        ShellDBViewEventUtil.viewRenamed(oldName, newName, this);
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>();
        items.add(MenuItemHelper.openView(this::open));
        items.add(MenuItemHelper.designView(this::design));
        items.add(MenuItemHelper.renameView(this::rename));
        items.add(MenuItemHelper.deleteView(this::delete));
        items.add(MenuItemHelper.separator());
        // 与表节点右键菜单位置一致：分隔符之后、克隆之前
        items.add(MenuItemHelper.exportData(this::export));
        items.add(MenuItemHelper.cloneView(this::cloneObject));
        if (this.infoSupported()) {
            items.add(MenuItemHelper.viewInfo(this::showInfo));
        }
        this.appendMenuItems(items);
        ShellDBCopyHelper.appendObjectMenu(items, this, this.viewName());
        return items;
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
        this.open();
    }

    // ===== 视图记录 =====

    /**
     * 分页查询视图记录
     * <p>
     * 与表记录同源：主键类型统一为 {@link DBRecordPrimaryKey}，记录类型统一为 {@link DBRecord}，
     * 作用域由 {@link DBClient#applyScope} 统一折算，方言不再各写一份。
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
        param.setColumns(ShellDBViewTreeItem.cast(columns));
        param.setReadonly(this.recordReadonly());
        param.setTableName(this.recordTableName());
        this.client().applyScope(param, this.dbName(), this.schema());
        List<? extends DBRecord> rows = this.client().selectRecords(param);
        long count = this.client().selectRecordCount(param);
        Paging<DBRecord> paging = new Paging<>(ShellDBViewTreeItem.cast(rows), limit, count);
        paging.currentPage(pageNo);
        return paging;
    }

    /**
     * 新增视图记录
     *
     * @param recordData 记录数据
     * @return 受影响行数
     */
    public long insertRecord(DBRecordData recordData) {
        return this.insertRecord(recordData, null);
    }

    /**
     * 新增视图记录
     *
     * @param recordData 记录数据
     * @param primaryKey 主键
     * @return 受影响行数
     */
    public long insertRecord(DBRecordData recordData, DBRecordPrimaryKey<?> primaryKey) {
        DBRecordInsertParam<DBRecordPrimaryKey<?>> param =
                new DBRecordInsertParam<>(this.dbName(), this.schema());
        param.setRecord(this.mapRecordData(recordData));
        param.setPrimaryKey(this.mapPrimaryKey(primaryKey));
        param.setTableName(this.writeTableName());
        this.client().applyScope(param, this.dbName(), this.schema());
        return this.client().insertRecord(param);
    }

    /**
     * 删除视图记录
     *
     * @param recordData 记录数据
     * @return 受影响行数
     */
    public long deleteRecord(DBRecordData recordData) {
        DBRecordDeleteParam<DBRecordPrimaryKey<?>> param =
                new DBRecordDeleteParam<>(this.dbName(), this.schema());
        param.setRecord(this.mapRecordData(recordData));
        param.setTableName(this.writeTableName());
        this.client().applyScope(param, this.dbName(), this.schema());
        return this.client().deleteRecord(param);
    }

    /**
     * 删除视图记录
     *
     * @param primaryKey 主键
     * @return 受影响行数
     */
    public long deleteRecord(DBRecordPrimaryKey<?> primaryKey) {
        DBRecordDeleteParam<DBRecordPrimaryKey<?>> param =
                new DBRecordDeleteParam<>(this.dbName(), this.schema());
        param.setPrimaryKey(this.mapPrimaryKey(primaryKey));
        param.setTableName(this.writeTableName());
        this.client().applyScope(param, this.dbName(), this.schema());
        return this.client().deleteRecord(param);
    }

    /**
     * 查询单条视图记录
     *
     * @param primaryKey 主键
     * @return 视图记录
     */
    public DBRecord selectRecord(DBRecordPrimaryKey<?> primaryKey) {
        DBRecordSelectParam<DBColumn, DBRecordPrimaryKey<?>> param =
                new DBRecordSelectParam<>(this.dbName(), this.schema());
        param.setPrimaryKey(this.mapPrimaryKey(primaryKey));
        param.setTableName(this.recordTableName());
        this.client().applyScope(param, this.dbName(), this.schema());
        return this.client().selectRecord(param);
    }

    /**
     * 更新视图记录
     *
     * @param recordData 记录数据
     * @param primaryKey 主键
     * @return 受影响行数
     */
    public long updateRecord(DBRecordData recordData, DBRecordPrimaryKey<?> primaryKey) {
        DBRecordUpdateParam<DBRecordPrimaryKey<?>> param =
                new DBRecordUpdateParam<>(this.dbName(), this.schema());
        param.setUpdateRecord(this.mapRecordData(recordData));
        param.setPrimaryKey(this.mapPrimaryKey(primaryKey));
        param.setTableName(this.writeTableName());
        this.client().applyScope(param, this.dbName(), this.schema());
        return this.client().updateRecord(param);
    }

    /**
     * 更新视图记录
     *
     * @param recordData         记录数据
     * @param originalRecordData 原始记录数据
     * @return 受影响行数
     */
    public long updateRecord(DBRecordData recordData, DBRecordData originalRecordData) {
        DBRecordUpdateParam<DBRecordPrimaryKey<?>> param =
                new DBRecordUpdateParam<>(this.dbName(), this.schema());
        param.setUpdateRecord(this.mapRecordData(recordData));
        param.setRecord(this.mapRecordData(originalRecordData));
        param.setTableName(this.writeTableName());
        this.client().applyScope(param, this.dbName(), this.schema());
        return this.client().updateRecord(param);
    }

    /**
     * 记录操作的目标表名称
     * <p>
     * 普通视图直接读写视图名；部分方言的视图不可直接写，需要映射到基础表，
     * 由方言覆写本方法回答真实目标表。
     *
     * @return 目标表名称
     */
    protected String recordTableName() {
        return this.viewName();
    }

    /**
     * 记录写入的目标表名称
     * <p>
     * 默认与查询目标一致（直接写视图名）；部分方言的视图可以查询但不能直接写入
     * （如 PolarDB-X），由方言覆写本方法把写入映射到基础表。
     *
     * @return 写入目标表名称
     */
    protected String writeTableName() {
        return this.recordTableName();
    }

    /**
     * 记录查询是否只读
     *
     * @return 只读返回 true
     */
    protected boolean recordReadonly() {
        return false;
    }

    /**
     * 主键映射
     * <p>
     * 视图映射到基础表时，主键字段需要一并换算，方言按需覆写。
     *
     * @param primaryKey 视图主键
     * @return 目标表主键
     */
    protected DBRecordPrimaryKey<?> mapPrimaryKey(DBRecordPrimaryKey<?> primaryKey) {
        return primaryKey;
    }

    /**
     * 记录数据映射
     * <p>
     * 视图字段与基础表字段不一致时按需换算，方言按需覆写。
     *
     * @param recordData 视图记录
     * @return 目标表记录
     */
    protected DBRecordData mapRecordData(DBRecordData recordData) {
        return recordData;
    }

    /**
     * 泛型擦除转换
     *
     * @param list 原始集合
     * @param <T>  目标元素类型
     * @return 转换后的集合
     */
    @SuppressWarnings("unchecked")
    private static <T> List<T> cast(List<?> list) {
        return (List<T>) list;
    }

    /**
     * 加载view信息
     *
     * @return 信息
     */
    protected abstract ShellInfoDefinition loadViewInfo();

}
