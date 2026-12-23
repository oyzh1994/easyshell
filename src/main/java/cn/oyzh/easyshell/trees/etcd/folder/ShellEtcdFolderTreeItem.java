package cn.oyzh.easyshell.trees.etcd.folder;

import cn.oyzh.easyshell.trees.etcd.ShellEtcdTreeItem;
import cn.oyzh.easyshell.trees.etcd.ShellEtcdTreeView;
import cn.oyzh.easyshell.trees.etcd.key.ShellEtcdKeyTreeItem;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.svg.glyph.CopySVGGlyph;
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
 * etcd目录节点，按 "/" 分组展示键
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellEtcdFolderTreeItem extends ShellEtcdTreeItem<ShellEtcdFolderTreeItemValue> {

    /**
     * 目录前缀（以 "/" 结尾）
     */
    private final String prefix;

    /**
     * 构造etcd目录节点
     *
     * @param treeView 树视图
     * @param prefix   目录前缀
     */
    public ShellEtcdFolderTreeItem(ShellEtcdTreeView treeView, String prefix) {
        super(treeView);
        this.prefix = prefix;
        this.setValue(new ShellEtcdFolderTreeItemValue(this));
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
    public String filterText() {
        return this.prefix;
    }

    @Override
    public void onPrimaryDoubleClick() {
        if (this.isExpanded()) {
            this.collapse();
        } else {
            this.expend();
        }
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>(8);
        FXMenuItem addKey = MenuItemHelper.addKey(this::addKey);
        items.add(addKey);
        MenuItem copyPrefix = MenuItemHelper.menuItem(I18nHelper.copyPath(), new CopySVGGlyph(), this::copyPrefix);
        items.add(copyPrefix);
        FXMenuItem deletePrefix = MenuItemHelper.deleteNode(this::deletePrefix);
        items.add(deletePrefix);
        items.add(MenuItemHelper.separator());
        FXMenuItem expandAll = MenuItemHelper.expandAll(this::expandAllChildren);
        items.add(expandAll);
        FXMenuItem collapseAll = MenuItemHelper.collapseAll(this::collapseAllChildren);
        items.add(collapseAll);
        return items;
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
        String key = this.getTreeView().promptAddKey(this.prefix);
        if (key != null) {
            this.getTreeView().addKey(key);
        }
    }

    /**
     * 删除当前目录及目录下全部键
     */
    public void deletePrefix() {
        if (!MessageBox.confirm(ShellI18nHelper.etcdDeletePrefixConfirm(this.prefix), this.getWindow())) {
            return;
        }
        StageManager.showMask(this.getWindow(), () -> {
            try {
                long deleted = this.client().deletePrefix(this.prefix);
                FXUtil.runWait(() -> {
                    // 关闭此目录下已打开的键标签页
                    this.closeKeyTabs(this);
                    // 从树中移除
                    this.remove();
                    this.getTreeView().refresh();
                    MessageBox.okToast(ShellI18nHelper.etcdDeletedKeys(deleted), this.getWindow());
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
    private void closeKeyTabs(ShellEtcdTreeItem<?> item) {
        if (item instanceof ShellEtcdKeyTreeItem keyItem) {
            this.getTreeView().closeKeyTab(keyItem.key());
        }
        for (TreeItem<?> child : item.unfilteredChildren()) {
            if (child instanceof ShellEtcdTreeItem<?> childItem) {
                this.closeKeyTabs(childItem);
            }
        }
    }
}