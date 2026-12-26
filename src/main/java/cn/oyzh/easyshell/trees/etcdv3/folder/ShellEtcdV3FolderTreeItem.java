package cn.oyzh.easyshell.trees.etcdv3.folder;

import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3KV;
import cn.oyzh.easyshell.trees.etcdv3.ShellEtcdV3TreeItem;
import cn.oyzh.easyshell.trees.etcdv3.ShellEtcdV3TreeView;
import cn.oyzh.easyshell.trees.etcdv3.key.ShellEtcdV3KeyTreeItem;
import cn.oyzh.easyshell.trees.etcdv3.keys.ShellEtcdV3KeysTreeItem;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.etcdv3.ShellEtcdV3ViewFactory;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.svg.glyph.CopySVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.OpenSVGGlyph;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import cn.oyzh.fx.plus.util.ClipboardUtil;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TreeItem;

import java.util.ArrayList;
import java.util.List;

/**
 * etcdv3目录节点，按 "/" 分组展示键
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellEtcdV3FolderTreeItem extends ShellEtcdV3TreeItem<ShellEtcdV3FolderTreeItemValue> {

    /**
     * 目录前缀（以 "/" 结尾）
     */
    private final String prefix;

    /**
     * 当前目录路径对应的键（键名与目录路径重合时合并到目录节点，参考zookeeper节点）
     */
    private volatile ShellEtcdV3KV kv;

    /**
     * 目录下的键总数（含当前目录自身承载的键）
     */
    private int keyCount;

    /**
     * 构造etcdv3目录节点
     *
     * @param treeView 树视图
     * @param prefix   目录前缀
     */
    public ShellEtcdV3FolderTreeItem(ShellEtcdV3TreeView treeView, String prefix) {
        super(treeView);
        this.prefix = prefix;
        this.setValue(new ShellEtcdV3FolderTreeItemValue(this));
    }

    /**
     * 获取目录前缀
     *
     * @return 目录前缀
     */
    public String prefix() {
        return prefix;
    }

    @Override
    public ShellEtcdV3KV kv() {
        return this.kv;
    }

    /**
     * 设置当前目录路径对应的键
     *
     * @param kv 键值信息
     */
    @Override
    public void kv(ShellEtcdV3KV kv) {
        this.kv = kv;
    }

    @Override
    public String path() {
        if ("/".equals(this.prefix)) {
            return "/";
        }
        String path = this.prefix.endsWith("/") ? this.prefix.substring(0, this.prefix.length() - 1) : this.prefix;
        return path.isEmpty() ? "/" : path;
    }

    @Override
    public String displayName() {
        String path = this.path();
        int idx = path.lastIndexOf('/');
        if (idx < 0) {
            return path;
        }
        String name = path.substring(idx + 1);
        return name.isEmpty() ? path : name;
    }

    /**
     * 获取目录下的键总数
     *
     * @return 键总数
     */
    public int keyCount() {
        return this.keyCount;
    }

    /**
     * 设置目录下的键总数
     *
     * @param keyCount 键总数
     */
    public void setKeyCount(int keyCount) {
        this.keyCount = Math.max(0, keyCount);
    }

    /**
     * 调整目录下的键总数
     *
     * @param delta 变化数量
     */
    public void changeKeyCount(int delta) {
        this.keyCount = Math.max(0, this.keyCount + delta);
        this.refresh();
    }

    @Override
    public String filterText() {
        return this.prefix;
    }

    @Override
    public void onPrimarySingleClick() {
        if (this.hasKey()) {
            this.openKey();
        }
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>(12);
        if (this.hasKey()) {
            MenuItem open = MenuItemHelper.menuItem(I18nHelper.open(), new OpenSVGGlyph(), this::openKey);
            items.add(open);
        }
        FXMenuItem addKey = MenuItemHelper.addKey(this::addKey);
        items.add(addKey);
        if (this.hasKey()) {
            FXMenuItem copyKey = MenuItemHelper.copyKey(this::copyKey);
            items.add(copyKey);
        }
        MenuItem copyPath = MenuItemHelper.menuItem(I18nHelper.copyPath(), new CopySVGGlyph(), this::copyPrefix);
        items.add(copyPath);
        if (this.hasKey()) {
            FXMenuItem deleteKey = MenuItemHelper.deleteKey(this::deleteKey);
            items.add(deleteKey);
        }
        items.add(MenuItemHelper.separator());
        if (this.hasKey()) {
            FXMenuItem updateTtl = MenuItemHelper.updateTtl(this::updateTtl);
            items.add(updateTtl);
        }
        FXMenuItem refresh = MenuItemHelper.refreshData(this::refreshData);
        items.add(refresh);
        if (this.hasKey()) {
            FXMenuItem dataHistory = MenuItemHelper.dataHistory(this::dataHistory);
            items.add(dataHistory);
        }
        FXMenuItem expandAll = MenuItemHelper.expandAll(this::expandAllChildren);
        items.add(expandAll);
        FXMenuItem collapseAll = MenuItemHelper.collapseAll(this::collapseAllChildren);
        items.add(collapseAll);
        items.add(MenuItemHelper.separator());
        FXMenuItem deletePrefix = MenuItemHelper.deleteNode(this::deletePrefix);
        items.add(deletePrefix);
        return items;
    }

    /**
     * 数据历史
     */
    private void dataHistory() {
        if (this.hasKey()) {
            ShellEtcdV3ViewFactory.historyData(this.client(), this.key(), this.getTreeView());
        }
    }

    /**
     * 打开当前目录对应的键标签页
     */
    private void openKey() {
        if (this.hasKey()) {
            this.getTreeView().openKey(this);
        }
    }

    /**
     * 复制当前目录对应的键名
     */
    private void copyKey() {
        if (this.hasKey()) {
            ClipboardUtil.setStringAndTip(this.key());
        }
    }

    /**
     * 刷新数据
     */
    private void refreshData() {
        this.getTreeView().reloadAllAsync();
    }

    /**
     * 展开全部子节点
     */
    private void expandAllChildren() {
        this.expandAll(this);
    }

    /**
     * 收缩全部子节点
     */
    private void collapseAllChildren() {
        this.collapseAll(this);
    }

    /**
     * 复制目录前缀
     */
    private void copyPrefix() {
        ClipboardUtil.setStringAndTip(this.prefix);
    }

    /**
     * 在当前目录下新增键
     */
    private void addKey() {
        this.getTreeView().addKey(this.prefix);
    }

    /**
     * 删除当前目录对应的键（仅删除该键本身，目录及子键保留）
     */
    public void deleteKey() {
        String key = this.key();
        if (key == null) {
            return;
        }
        if (!MessageBox.confirm(ShellI18nHelper.etcdv3DeleteKeyConfirm(key), this.getWindow())) {
            return;
        }
        StageManager.showMask(this.getWindow(), () -> {
            try {
                long deleted = this.client().delete(key);
                FXUtil.runWait(() -> {
                    // 关闭已打开的键标签页
                    this.getTreeView().closeKeyTab(key);
                    // 清除键标记并同步键数量
                    this.kv = null;
                    this.changeKeyCount((int) -deleted);
                    this.changeParentKeyCount((int) -deleted);
                    if (this.getTreeView().root() != null && this.getTreeView().root().getKeysChild() != null) {
                        this.getTreeView().root().getKeysChild().changeKeyCount((int) -deleted);
                    }
                    // 没有子节点时移除空目录
                    if (this.isChildEmpty()) {
                        this.remove();
                    } else {
                        this.refresh();
                    }
                    this.getTreeView().refresh();
                    MessageBox.okToast(ShellI18nHelper.etcdv3DeletedKeys(deleted), this.getWindow());
                });
            } catch (Exception ex) {
                FXUtil.runLater(() -> MessageBox.exception(ex, this.getWindow()));
            }
        });
    }

    /**
     * 删除当前目录及目录下全部键
     */
    public void deletePrefix() {
        if (!MessageBox.confirm(ShellI18nHelper.etcdv3DeletePrefixConfirm(this.prefix), this.getWindow())) {
            return;
        }
        StageManager.showMask(this.getWindow(), () -> {
            try {
                long deleted = this.client().deletePrefix(this.prefix);
                // 与目录路径重合的键不在前缀删除范围内，需要单独删除
                String ownKey = this.key();
                if (ownKey != null && !ownKey.startsWith(this.prefix)) {
                    deleted += this.client().delete(ownKey);
                }
                long totalDeleted = deleted;
                FXUtil.runWait(() -> {
                    // 关闭此目录下已打开的键标签页
                    this.closeKeyTabs(this);
                    // 同步父目录及键总数
                    this.changeParentKeyCount((int) -totalDeleted);
                    // 从树中移除并同步键总数
                    this.remove();
                    if (this.getTreeView().root() != null && this.getTreeView().root().getKeysChild() != null) {
                        this.getTreeView().root().getKeysChild().changeKeyCount((int) -totalDeleted);
                    }
                    this.getTreeView().refresh();
                    MessageBox.okToast(ShellI18nHelper.etcdv3DeletedKeys(totalDeleted), this.getWindow());
                });
            } catch (Exception ex) {
                FXUtil.runLater(() -> MessageBox.exception(ex, this.getWindow()));
            }
        });
    }

    /**
     * 关闭节点下已打开的键标签页
     *
     * @param item 节点
     */
    private void closeKeyTabs(ShellEtcdV3TreeItem<?> item) {
        if (item.hasKey()) {
            this.getTreeView().closeKeyTab(item.key());
        }
        for (TreeItem<?> child : item.unfilteredChildren()) {
            if (child instanceof ShellEtcdV3TreeItem<?> childItem) {
                this.closeKeyTabs(childItem);
            }
        }
    }
}