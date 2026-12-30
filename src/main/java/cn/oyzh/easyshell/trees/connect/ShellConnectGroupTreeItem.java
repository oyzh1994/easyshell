package cn.oyzh.easyshell.trees.connect;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellGroup;
import cn.oyzh.easyshell.event.ShellEventUtil;
import cn.oyzh.easyshell.store.ShellConnectStore;
import cn.oyzh.easyshell.store.ShellGroupStore;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.ShellViewFactory;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.svg.glyph.MoveSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.drag.DragNodeItem;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import cn.oyzh.i18n.I18nHelper;
import javafx.event.EventHandler;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TreeItem;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * shell分组节点
 *
 * @author oyzh
 * @since 2025-02-14
 */
public class ShellConnectGroupTreeItem extends RichTreeItem<ShellConnectGroupTreeItemValue> implements ShellConnectManager {

    /**
     * 分组对象
     */
    private final ShellGroup value;

    /**
     * 获取分组对象
     *
     * @return 分组对象
     */
    public ShellGroup value() {
        return value;
    }

    /**
     * shell分组储存
     */
    private final ShellGroupStore groupStore = ShellGroupStore.INSTANCE;

    /**
     * shell连接储存
     */
    private final ShellConnectStore connectStore = ShellConnectStore.INSTANCE;

    /**
     * 分支收缩事件处理器
     */
    private EventHandler<? super TreeItem.TreeModificationEvent<TreeItem<?>>> onBranchCollapsed = (EventHandler<TreeModificationEvent<TreeItem<?>>>) event -> {
        if (this.value().isExpand()) {
            this.value().setExpand(false);
            this.groupStore.update(this.value());
        }
        if (Objects.equals(this, event.getTreeItem())) {
            this.collapseDescendants();
        }
    };

    /**
     * 分支展开事件处理器
     */
    private EventHandler<? super TreeItem.TreeModificationEvent<TreeItem<?>>> onBranchExpanded = (EventHandler<TreeModificationEvent<TreeItem<?>>>) event -> {
        if (!this.value().isExpand()) {
            this.value().setExpand(true);
            this.groupStore.update(this.value());
        }
    };

    /**
     * 收缩所有后代节点
     */
    public void collapseDescendants() {
        ShellConnectTreeView treeView = this.getTreeView();
        TreeItem<?> selected = treeView != null ? treeView.getSelectedItem() : null;
        this.collapseDescendants(this);
        if (treeView != null && selected != null) {
            treeView.select(selected);
        }
    }

    /**
     * 收缩直接子节点，各子节点的 {@link #onBranchCollapsed} 处理器会继续向孙节点级联处理
     *
     * @param item 树节点
     */
    private void collapseDescendants(TreeItem<?> item) {
        List<? extends TreeItem<?>> list;
        if (item instanceof RichTreeItem<?> treeItem) {
            list = treeItem.unfilteredChildren();
        } else {
            list = item.getChildren();
        }
        for (TreeItem<?> child : list) {
            child.setExpanded(false);
            collapseDescendants(child);
        }
    }

    /**
     * 构造分组节点
     *
     * @param group    分组对象
     * @param treeView 树视图
     */
    public ShellConnectGroupTreeItem(ShellGroup group, RichTreeView treeView) {
        super(treeView);
        this.value = group;
        this.setValue(new ShellConnectGroupTreeItemValue(this));
        // 判断是否展开
        this.setExpanded(this.value.isExpand());
        // 监听展开变化
        super.addEventFilter(branchExpandedEvent(), this.onBranchExpanded);
        // 监听收缩变化
        super.addEventFilter(branchCollapsedEvent(), this.onBranchCollapsed);
    }

    @Override
    public ShellConnectTreeView getTreeView() {
        return (ShellConnectTreeView) super.getTreeView();
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>();
        FXMenuItem addConnect = MenuItemHelper.addConnect(this::addConnect);
        items.add(addConnect);
        FXMenuItem addGroup = MenuItemHelper.addFolder1(this::addGroup);
        items.add(addGroup);
        items.add(MenuItemHelper.separator());
        FXMenuItem renameFolder = MenuItemHelper.renameFolder1(this::rename);
        items.add(renameFolder);
        FXMenuItem deleteFolder = MenuItemHelper.deleteFolder1(this::delete);
        items.add(deleteFolder);
        // 处理分组移动
        List<ShellConnectGroupTreeItem> groupItems = this.getTreeView().getGroupItems();
        Menu moveTo = MenuItemHelper.menu(I18nHelper.moveTo(), new MoveSVGGlyph());
        if (CollectionUtil.isNotEmpty(groupItems)) {
            ShellConnectManager manager = this.getTreeView().root();
            this.buildMoveToMenuItems(moveTo, manager);
            MenuItem rootItem = MenuItemHelper.menuItem(I18nHelper.hostList(), null, () -> this.moveTo(manager));
            moveTo.getItems().add(rootItem);
        } else {
            moveTo.setDisable(true);
        }
        items.add(moveTo);
        items.add(this.tagMenu());
        items.add(MenuItemHelper.separator());
        items.addAll(this.getTreeView().getMenuItems());
        FXMenuItem sortAsc = MenuItemHelper.sortAsc(this::sortAsc);
        FXMenuItem sortDesc = MenuItemHelper.sortDesc(this::sortDesc);
        items.add(sortAsc);
        items.add(sortDesc);
        return items;
    }

    /**
     * 标签菜单
     */
    private Menu tagMenu() {
        return ShellConnectTagMenu.create(this.value.getTags(), tags -> {
            String oldTags = this.value.getTags();
            this.value.setTags(tags);
            if (this.groupStore.update(this.value)) {
                this.refresh();
                return true;
            }
            this.value.setTags(oldTags);
            MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
            return false;
        });
    }

    /**
     * 构建移动到菜单
     *
     * @param moveTo  移动到图标
     * @param manager 连接管理器
     */
    private void buildMoveToMenuItems(Menu moveTo, ShellConnectManager manager) {
        List<ShellConnectGroupTreeItem> groupItems = manager.getGroupItems();
        if (CollectionUtil.isEmpty(groupItems)) {
            return;
        }
        List<MenuItem> items = new ArrayList<>();
        for (ShellConnectGroupTreeItem item : groupItems) {
            List<ShellConnectGroupTreeItem> list = item.getGroupItems();
            if (CollectionUtil.isEmpty(list)) {
                MenuItem subMoveTo = MenuItemHelper.menuItem(item.getGroupName(), null, () -> this.moveTo(item));
                if (StringUtil.equals(this.getGroupId(), item.getGroupId())) {
                    subMoveTo.setDisable(true);
                }
                items.add(subMoveTo);
            } else {
                Menu subMoveTo = MenuItemHelper.menu(item.getGroupName(), null, () -> this.moveTo(item));
                if (StringUtil.equals(this.getGroupId(), item.getGroupId())) {
                    subMoveTo.setDisable(true);
                }
                items.add(subMoveTo);
                this.buildMoveToMenuItems(subMoveTo, item);
            }
        }
        moveTo.getItems().setAll(items);
    }

    /**
     * 移动到分组
     *
     * @param manager 连接管理
     */
    private void moveTo(ShellConnectManager manager) {
        this.remove();
        manager.addGroupItem(this);
    }

    @Override
    public void rename() {
        String groupName = MessageBox.prompt(I18nHelper.pleaseInputFolder1Name(), this.value.getName(), this.getWindow());
        // 名称为null或者跟当前名称相同，则忽略
        if (StringUtil.isBlank(groupName) || Objects.equals(groupName, this.value.getName())) {
            return;
        }
        // 旧名称
        String oldName = this.value.getName();
        // 修改名称
        this.value.setName(groupName);
        if (this.groupStore.replace(this.value)) {
            this.refresh();
            ShellEventUtil.groupRenamed(groupName, oldName);
        } else {
            MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
        }
    }

    @Override
    public void delete() {
        List<ShellConnectTreeItem> allConnects = this.getAllConnectItems();
        boolean deleteConnects = false;
        if (CollectionUtil.isEmpty(allConnects)) {
            if (!MessageBox.confirm(I18nHelper.deleteFolder1(), this.getWindow())) {
                return;
            }
        } else {
            int choice = MessageBox.choose(
                    ShellI18nHelper.deleteFolderConnectTip(this.getGroupName(), allConnects.size()),
                    ShellI18nHelper.deleteFolderConnectMove(),
                    I18nHelper.deleteConnect(),
                    I18nHelper.cancel(),
                    this.getWindow());
            if (choice != 0 && choice != 1) {
                return;
            }
            deleteConnects = choice == 1;
        }
        if (!allConnects.isEmpty()) {
            if (deleteConnects) {
                boolean allDeleted = true;
                for (ShellConnectTreeItem item : new ArrayList<>(allConnects)) {
                    if (this.connectStore.delete(item.value())) {
                        item.remove();
                        ShellEventUtil.connectDeleted(item.value());
                    } else {
                        allDeleted = false;
                    }
                }
                if (!allDeleted) {
                    MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
                    return;
                }
            } else {
                ShellConnectRootTreeItem root = this.getTreeView().root();
                for (ShellConnectTreeItem item : new ArrayList<>(allConnects)) {
                    item.remove();
                    root.addConnectItem(item);
                }
            }
        }
        // 删除分组（自底向上先删子分组，再删当前分组）
        List<ShellConnectGroupTreeItem> groupItems = this.getAllGroupItems();
        for (int i = groupItems.size() - 1; i >= 0; i--) {
            if (!this.groupStore.delete(groupItems.get(i).value)) {
                MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
                return;
            }
        }
        // 发送事件
        ShellEventUtil.groupDeleted(this.value.getName());
        // 移除节点
        this.remove();
        // 原局部旧实现：非空目录不弹确认且仅把直接子连接在内存中移根目录、未落库且未处理子分组连接，已由上方三选一确认与持久化逻辑取代：
        // if (!this.isChildEmpty()) {
        //     List<ShellConnectTreeItem> childes = this.getConnectItems();
        //     childes.forEach(c -> c.value().setGroupId(null));
        //     this.getTreeView().root().addConnectItems(childes);
        // }
    }

    /**
     * 添加连接
     */
    private void addConnect() {
        //        ShellEventUtil.showAddConnect(this.value);
        ShellViewFactory.addConnectGuid(this.value);
    }

    // @Override
    // public ShellConnectRootTreeItem parent() {
    //     TreeItem<?> treeItem = this.getParent();
    //     return (ShellConnectRootTreeItem) treeItem;
    // }

    /**
     * 获取管理对象
     *
     * @return 管理对象
     */
    public ShellConnectManager manager() {
        TreeItem<?> treeItem = this.getParent();
        return (ShellConnectManager) treeItem;
    }

    /**
     * 添加分组
     */
    public void addGroup() {
        String groupName = MessageBox.prompt(I18nHelper.pleaseInputFolder1Name(), this.getWindow());
        // 名称为null，则忽略
        if (groupName == null) {
            return;
        }
        // 不能为空
        if (StringUtil.isBlank(groupName)) {
            MessageBox.warn(I18nHelper.nameCanNotEmpty(), this.getWindow());
            return;
        }
        ShellGroup group = new ShellGroup();
        group.setName(groupName);
        this.addGroup(group);
    }

    @Override
    public void addGroup(ShellGroup group) {
        group.setPid(this.getGroupId());
        if (this.groupStore.replace(group)) {
            this.addChild(new ShellConnectGroupTreeItem(group, this.getTreeView()));
            ShellEventUtil.groupAdded(group.getName());
        } else {
            MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
        }
    }

    @Override
    public void addGroupItem(ShellConnectGroupTreeItem item) {
        if (!this.containsChild(item)) {
            item.value().setPid(this.getGroupId());
            this.groupStore.replace(item.value());
            super.addChild(item);
        }
    }

    @Override
    public void addConnect(ShellConnect shellConnect) {
        this.addConnectItem(new ShellConnectTreeItem(shellConnect, this.getTreeView()));
    }

    @Override
    public void addConnectItem(ShellConnectTreeItem item) {
        if (!this.containsChild(item)) {
            if (!Objects.equals(item.value().getGroupId(), this.getGroupId())) {
                item.value().setGroupId(this.getGroupId());
                this.connectStore.replace(item.value());
            }
            super.addChild(item);
        }
    }

    @Override
    public void addConnectItems(List<ShellConnectTreeItem> items) {
        if (CollectionUtil.isNotEmpty(items)) {
            this.addChild((List) items);
        }
    }

    @Override
    public boolean delConnectItem(ShellConnectTreeItem item) {
        // 删除连接
        if (this.connectStore.delete(item.value())) {
            this.removeChild(item);
            return true;
        }
        return false;
    }

    @Override
    public List<ShellConnectTreeItem> getConnectItems() {
        List<ShellConnectTreeItem> items = new ArrayList<>(this.getChildrenSize());
        for (TreeItem<?> item : this.unfilteredChildren()) {
            if (item instanceof ShellConnectTreeItem treeItem) {
                items.add(treeItem);
            }
        }
        return items;
    }

    @Override
    public List<ShellConnectTreeItem> getAllConnectItems() {
        List<ShellConnectTreeItem> items = new ArrayList<>(this.getChildrenSize());
        this.findConnectItems(items);
        return items;
    }

    @Override
    public boolean allowDrag() {
        return true;
    }

    @Override
    public boolean allowDrop() {
        return true;
    }

    @Override
    public boolean allowDropNode(DragNodeItem item) {
        if (item instanceof ShellConnectTreeItem connectTreeItem) {
            return !Objects.equals(connectTreeItem.value().getGroupId(), this.getGroupId());
        }
        if (item instanceof ShellConnectGroupTreeItem groupTreeItem) {
            return !Objects.equals(this, item) && !Objects.equals(groupTreeItem.getParentId(), this.getGroupId());
        }
        return !Objects.equals(this, item);
    }

    @Override
    public void onDropNode(DragNodeItem item) {
        if (item == this) {
            return;
        }
        if (item instanceof ShellConnectTreeItem connectTreeItem) {
            connectTreeItem.remove();
            this.addConnectItem(connectTreeItem);
        } else if (item instanceof ShellConnectGroupTreeItem groupTreeItem) {
            groupTreeItem.remove();
            this.addGroupItem(groupTreeItem);
        }
    }

    /**
     * 获取父id
     *
     * @return 父id
     */
    public String getParentId() {
        return this.value.getPid();
    }

    /**
     * 获取分组id
     *
     * @return 分组id
     */
    public String getGroupId() {
        return this.value.getGid();
    }

    /**
     * 获取分组名称
     *
     * @return 分组名称
     */
    public String getGroupName() {
        return this.value.getName();
    }

    @Override
    public List<ShellConnectGroupTreeItem> getGroupItems() {
        List<ShellConnectGroupTreeItem> items = new ArrayList<>(this.getChildrenSize());
        for (TreeItem<?> item : this.unfilteredChildren()) {
            if (item instanceof ShellConnectGroupTreeItem groupTreeItem) {
                items.add(groupTreeItem);
            }
        }
        return items;
    }

    @Override
    public List<ShellConnectGroupTreeItem> getAllGroupItems() {
        List<ShellConnectGroupTreeItem> items = new ArrayList<>();
        this.findGroupItems(items);
        return items;
    }

    /**
     * 寻找分组树节点
     *
     * @param items 节点列表
     */
    protected void findGroupItems(List<ShellConnectGroupTreeItem> items) {
        items.add(this);
        for (Object child : this.getChildren()) {
            if (child instanceof ShellConnectGroupTreeItem item) {
                item.findGroupItems(items);
            }
        }
    }

    /**
     * 寻找连接节点
     *
     * @param items 节点列表
     */
    protected void findConnectItems(List<ShellConnectTreeItem> items) {
        for (Object child : this.getChildren()) {
            if (child instanceof ShellConnectTreeItem item) {
                items.add(item);
            } else if (child instanceof ShellConnectGroupTreeItem item) {
                item.findConnectItems(items);
            }
        }
    }

    @Override
    public void destroy() {
        this.removeEventFilter(branchExpandedEvent(), this.onBranchExpanded);
        this.removeEventFilter(branchCollapsedEvent(), this.onBranchCollapsed);
        this.onBranchExpanded = null;
        this.onBranchCollapsed = null;
        super.destroy();
    }
}
