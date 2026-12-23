package cn.oyzh.easyshell.trees.db.object;

import cn.oyzh.common.thread.Task;
import cn.oyzh.common.thread.TaskBuilder;
import cn.oyzh.easyshell.trees.db.value.ShellDBTableSubGroupTreeItemValue;
import cn.oyzh.fx.db.object.DBNameObject;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.plus.information.MessageBox;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TreeItem;

import java.util.ArrayList;
import java.util.List;

/**
 * 表节点下的子对象分组节点
 * <p>
 * 每个表节点下挂字段、索引、外键、触发器、检查约束分组；分组双击或展开时按需查询对应对象，
 * 避免展开表列表时一次性加载所有表结构。
 *
 * @author oyzh
 * @since 2026-12-16
 */
public class ShellDBTableSubGroupTreeItem extends RichTreeItem<ShellDBTableSubGroupTreeItemValue> {

    /**
     * 所属表节点
     */
    private final ShellDBTableTreeItem<?, ?, ?, ?> tableItem;

    /**
     * 子对象类型
     */
    private final ShellDBTableSubKind kind;

    /**
     * 构造表节点子对象分组
     *
     * @param tableItem 所属表节点
     * @param kind      子对象类型
     */
    public ShellDBTableSubGroupTreeItem(ShellDBTableTreeItem<?, ?, ?, ?> tableItem, ShellDBTableSubKind kind) {
        super(tableItem.getTreeView());
        this.tableItem = tableItem;
        this.kind = kind;
        super.setFilterable(false);
        super.setSortable(false);
        this.setValue(new ShellDBTableSubGroupTreeItemValue(this));
        // 点击左侧箭头展开时按需加载子对象
        this.expandedProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue) {
                this.loadChild();
            }
        });
    }

    /**
     * 获取所属表节点
     *
     * @return 所属表节点
     */
    public ShellDBTableTreeItem<?, ?, ?, ?> tableItem() {
        return this.tableItem;
    }

    /**
     * 获取子对象类型
     *
     * @return 子对象类型
     */
    public ShellDBTableSubKind kind() {
        return this.kind;
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>();
        items.add(MenuItemHelper.refreshData(this::reloadChild));
        return items;
    }

    /**
     * 查询当前分组对应的子对象列表
     *
     * @return 子对象列表
     */
    private List<?> selectObjects() {
        return switch (this.kind) {
            case FIELD -> this.tableItem.columns();
            case INDEX -> this.tableItem.indexes();
            case FOREIGN_KEY -> this.tableItem.foreignKeys();
            case TRIGGER -> this.tableItem.triggers();
            case CHECK -> this.tableItem.checks();
        };
    }

    @Override
    public void loadChild() {
        if (this.isLoading() || this.isLoaded()) {
            return;
        }
        this.setLoaded(true);
        this.setLoading(true);
        Task task = TaskBuilder.newBuilder()
                .onStart(this::doLoadChild)
                .onSuccess(this::expend)
                .onError(ex -> {
                    this.setLoaded(false);
                    MessageBox.exception(ex, this.getWindow());
                })
                .onFinish(() -> {
                    this.setLoading(false);
                    this.doFilter();
                    this.refresh();
                })
                .build();
        this.startWaiting(task);
    }

    /**
     * 执行加载子对象
     */
    private void doLoadChild() {
        List<?> objects = this.selectObjects();
        List<TreeItem<?>> nodes = new ArrayList<>();
        if (objects != null) {
            for (Object object : objects) {
                if (object instanceof DBNameObject nameObject) {
                    nodes.add(new ShellDBTableSubObjectTreeItem(this, nameObject));
                }
            }
        }
        if (!nodes.isEmpty()) {
            this.setChild(nodes);
        }
    }

    @Override
    public void reloadChild() {
        // 空分组 clearChild() 不会重置 loaded，刷新前先手动失效，保证可以重新查询
        this.setLoaded(false);
        super.reloadChild();
    }

    /**
     * 获取已加载的子对象数量
     *
     * @return 子对象数量，未加载或加载中返回 null
     */
    public Integer getObjectSize() {
        if (!this.isLoaded() || this.isLoading()) {
            return null;
        }
        return this.unfilteredChildrenSize();
    }

    @Override
    public void onPrimaryDoubleClick() {
        // 未加载时分组没有子节点，JavaFX 视为叶子节点不会执行默认的双击展开，这里按需加载并由 expend() 展开；
        // 已加载后由 JavaFX 默认的双击行为对整行展开/收缩（与左侧箭头一致），此处不再重复切换
        if (!this.isLoaded() && !this.isLoading()) {
            this.loadChild();
        }
    }
}
