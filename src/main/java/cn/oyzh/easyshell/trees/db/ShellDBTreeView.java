package cn.oyzh.easyshell.trees.db;

import cn.oyzh.easyshell.db.index.ShellIndexTarget;
import cn.oyzh.easyshell.db.routine.ShellFunctionTarget;
import cn.oyzh.easyshell.db.routine.ShellProcedureTarget;
import cn.oyzh.easyshell.db.trigger.ShellTriggerTarget;
import cn.oyzh.easyshell.db.type.ShellTypeTarget;
import cn.oyzh.easyshell.event.db.database.ShellDBDatabaseAddedEvent;
import cn.oyzh.easyshell.event.db.database.ShellDBDatabaseUpdatedEvent;
import cn.oyzh.easyshell.event.db.function.ShellDBFunctionAlertedEvent;
import cn.oyzh.easyshell.event.db.index.ShellDBIndexAddedEvent;
import cn.oyzh.easyshell.event.db.index.ShellDBIndexAlertedEvent;
import cn.oyzh.easyshell.event.db.procedure.ShellDBProcedureAlertedEvent;
import cn.oyzh.easyshell.event.db.trigger.ShellDBTriggerAddedEvent;
import cn.oyzh.easyshell.event.db.trigger.ShellDBTriggerAlertedEvent;
import cn.oyzh.easyshell.event.db.type.ShellDBTypeAddedEvent;
import cn.oyzh.easyshell.event.db.type.ShellDBTypeAlertedEvent;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.trees.db.group.ShellDBFunctionsTreeItem;
import cn.oyzh.event.EventSubscribe;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeCell;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.event.FXEventListener;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableTreeItem;
import javafx.animation.PauseTransition;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TreeCell;
import javafx.scene.control.TreeView;
import javafx.util.Callback;
import javafx.util.Duration;

/**
 * 数据库树视图
 * <p>
 * 统一客户端、选择模式、单元格工厂、过滤器与根节点初始化，
 * 子类只需提供具体根节点与过滤器。
 *
 * @param <C> 客户端类型
 * @author oyzh
 * @since 2026-12-02
 */
public abstract class ShellDBTreeView<C extends ShellBaseClient & DBClient> extends RichTreeView implements FXEventListener {

    /**
     * 数据库客户端
     */
    private C client;

    /**
     * 构造数据库树视图
     */
    protected ShellDBTreeView() {
        this.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);
        this.setCellFactory((Callback<TreeView<?>, TreeCell<?>>) param -> new RichTreeCell<>());
        super.setRoot(this.createRoot());
        // 表节点单击打开数据页，双击按 JavaFX 默认行为展开/折叠子分组
    }

    /**
     * 表节点单击打开延迟任务，用于区分单击打开表与双击展开/收缩子分组
     */
    private PauseTransition tableOpenTask;

    /**
     * 延迟打开表节点
     * <p>
     * 首击不立即打开表，避免创建标签页与遮罩打断双击第二击；双击时由 {@link #cancelDelayOpenTable()} 取消。
     *
     * @param item 表节点
     */
    public void delayOpenTable(ShellDBTableTreeItem<?, ?, ?, ?> item) {
        this.cancelDelayOpenTable();
        PauseTransition task = new PauseTransition(Duration.millis(350));
        task.setOnFinished(e -> {
            this.tableOpenTask = null;
            item.open();
        });
        this.tableOpenTask = task;
        task.playFromStart();
    }

    /**
     * 取消延迟打开表节点
     */
    public void cancelDelayOpenTable() {
        if (this.tableOpenTask != null) {
            this.tableOpenTask.stop();
            this.tableOpenTask = null;
        }
    }

    /**
     * 设置数据库客户端
     *
     * @param client 客户端
     */
    public void setClient(C client) {
        this.client = client;
    }

    /**
     * 获取数据库客户端
     *
     * @return 客户端
     */
    public C getClient() {
        return this.client;
    }

    /**
     * 创建根节点
     *
     * @return 根节点
     */
    protected abstract ShellDBTreeItem<?, C> createRoot();

    /**
     * 创建节点过滤器
     * <p>
     * 默认实现即为通用过滤器（只看节点类型与名称），各方言目前没有差异，
     * 因此子类无需重复实现；将来某个方言要定制过滤规则时覆写本方法即可。
     *
     * @return 节点过滤器
     */
    protected ShellDBTreeItemFilter<C> createItemFilter() {
        return new ShellDBTreeItemFilter<>();
    }

    @Override
    @SuppressWarnings("unchecked")
    public ShellDBTreeItem<?, C> root() {
        return (ShellDBTreeItem<?, C>) super.root();
    }

    @Override
    @SuppressWarnings("unchecked")
    public ShellDBTreeItemFilter<C> getItemFilter() {
        if (this.itemFilter == null) {
            this.itemFilter = this.createItemFilter();
        }
        return (ShellDBTreeItemFilter<C>) this.itemFilter;
    }

    /**
     * 数据库新增事件
     * <p>
     * 只处理本棵树的新增（新增时事件携带的是连接根节点），挂载动作由根节点按方言完成。
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onDatabaseAdded(ShellDBDatabaseAddedEvent event) {
        ShellDBTreeItem<?, C> root = this.root();
        if (root == null || !this.owns(event.getConnectItem())) {
            return;
        }
        root.databaseAdded(event.data());
    }

    /**
     * 数据库更新事件
     * <p>
     * 库属性变更后刷新本树中对应的库节点。更新时事件携带的可能是库节点本身（在库节点上编辑），
     * 因此按「是否属于本树」判定，而非直接比较根节点。
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onDatabaseUpdated(ShellDBDatabaseUpdatedEvent event) {
        ShellDBTreeItem<?, C> root = this.root();
        if (root == null || !this.owns(event.getConnectItem())) {
            return;
        }
        root.databaseUpdated(event.data());
    }

    /**
     * 触发器新增事件
     * <p>
     * 触发器的创建入口不只在树上（SQL编辑器可直接执行DDL），因此由树统一按事件刷新触发器分组，
     * 各页面不再各写一份刷新逻辑。
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTriggerAdded(ShellDBTriggerAddedEvent event) {
        this.reloadTriggers(event.getTarget());
    }

    /**
     * 触发器结构变更事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTriggerAlerted(ShellDBTriggerAlertedEvent event) {
        this.reloadTriggers(event.getTarget());
    }

    /**
     * 索引新增事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onIndexAdded(ShellDBIndexAddedEvent event) {
        this.reloadIndexes(event.getTarget());
    }

    /**
     * 索引结构变更事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onIndexAlerted(ShellDBIndexAlertedEvent event) {
        this.reloadIndexes(event.getTarget());
    }

    /**
     * 类型新增事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTypeAdded(ShellDBTypeAddedEvent event) {
        this.reloadTypes(event.getTarget());
    }

    /**
     * 类型结构变更事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTypeAlerted(ShellDBTypeAlertedEvent event) {
        this.reloadTypes(event.getTarget());
    }

    /**
     * 函数结构变更事件
     * <p>
     * openGauss 修改函数会按旧签名 DROP + CREATE，OID 随之变化；
     * 刷新函数分组让树节点拿到最新标识，否则再次打开设计页会按旧标识查不到函数。
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onFunctionAlerted(ShellDBFunctionAlertedEvent event) {
        if (!(event.getDbItem() instanceof ShellFunctionTarget<?> target) || !this.ownsTarget(target)) {
            return;
        }
        ShellDBFunctionsTreeItem<?> group = target.getFunctionTypeChild();
        if (group != null) {
            if (group.isLoaded()) {
                group.reloadChild();
            } else {
                group.refresh();
            }
        }
    }

    /**
     * 存储过程结构变更事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onProcedureAlerted(ShellDBProcedureAlertedEvent event) {
        if (!(event.getDbItem() instanceof ShellProcedureTarget<?> target) || !this.ownsTarget(target)) {
            return;
        }
        RichTreeItem<?> group = target.getProcedureTypeChild();
        if (group != null) {
            if (group.isLoaded()) {
                group.reloadChild();
            } else {
                group.refresh();
            }
        }
    }

    /**
     * 刷新触发器分组
     *
     * @param target 触发器设计目标
     */
    private void reloadTriggers(ShellTriggerTarget target) {
        if (this.ownsTarget(target)) {
            target.reloadTriggers();
        }
    }

    /**
     * 刷新索引分组
     *
     * @param target 索引设计目标
     */
    private void reloadIndexes(ShellIndexTarget target) {
        if (this.ownsTarget(target)) {
            target.reloadIndexes();
        }
    }

    /**
     * 刷新类型分组
     *
     * @param target 类型设计目标
     */
    private void reloadTypes(ShellTypeTarget target) {
        if (this.ownsTarget(target)) {
            target.reloadTypes();
        }
    }

    /**
     * 设计目标是否属于本棵树
     *
     * @param target 设计目标（模式节点或数据库节点）
     * @return 结果
     */
    private boolean ownsTarget(Object target) {
        return target instanceof ShellDBTreeItem<?, ?> item && this.owns(item);
    }

    /**
     * 事件来源是否属于本棵树
     *
     * @param item 事件携带的节点
     * @return 结果
     */
    private boolean owns(ShellDBTreeItem<?, ?> item) {
        return item != null && item.getTreeView() == this;
    }
}
