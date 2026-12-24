package cn.oyzh.easyshell.trees.etcd.key;

import cn.oyzh.easyshell.dto.etcd.ShellEtcdKV;
import cn.oyzh.easyshell.trees.etcd.ShellEtcdTreeItem;
import cn.oyzh.easyshell.trees.etcd.ShellEtcdTreeView;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.etcd.ShellEtcdViewFactory;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.svg.glyph.OpenSVGGlyph;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import cn.oyzh.fx.plus.util.ClipboardUtil;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.MenuItem;

import java.util.ArrayList;
import java.util.List;

/**
 * etcd键节点
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellEtcdKeyTreeItem extends ShellEtcdTreeItem<ShellEtcdKeyTreeItemValue> {

    /**
     * 键值信息（keys_only模式，不含值）
     */
    private volatile ShellEtcdKV kv;

    /**
     * 构造etcd键节点
     *
     * @param treeView 树视图
     * @param kv       键值信息
     */
    public ShellEtcdKeyTreeItem(ShellEtcdTreeView treeView, ShellEtcdKV kv) {
        super(treeView);
        this.kv = kv;
        this.setValue(new ShellEtcdKeyTreeItemValue(this));
    }

    /**
     * 获取键值信息
     *
     * @return 键值信息
     */
    @Override
    public ShellEtcdKV kv() {
        return this.kv;
    }

    @Override
    public void kv(ShellEtcdKV kv) {
        this.kv = kv;
    }

    /**
     * 获取显示名称（键的最后一段）
     *
     * @return 显示名称
     */
    @Override
    public String displayName() {
        String key = this.key();
        int idx = key.lastIndexOf('/');
        String name = idx < 0 ? key : key.substring(idx + 1);
        return name.isEmpty() ? key : name;
    }

    @Override
    public String filterText() {
        return this.key();
    }

    @Override
    public void onPrimarySingleClick() {
        this.openKey();
    }

    @Override
    public void onPrimaryDoubleClick() {
        this.openKey();
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>(6);
        MenuItem open = MenuItemHelper.menuItem(I18nHelper.open(), new OpenSVGGlyph(), this::openKey);
        items.add(open);
        FXMenuItem copyKey = MenuItemHelper.copyKey(this::copyKey);
        items.add(copyKey);
        FXMenuItem deleteKey = MenuItemHelper.deleteKey(this::deleteKey);
        items.add(deleteKey);
        items.add(MenuItemHelper.separator());
        FXMenuItem updateTtl = MenuItemHelper.updateTtl(this::updateTtl);
        items.add(updateTtl);
        FXMenuItem refresh = MenuItemHelper.refreshData(this::refreshKey);
        items.add(refresh);
        FXMenuItem dataHistory = MenuItemHelper.dataHistory(this::dataHistory);
        items.add(dataHistory);
        return items;
    }

    /**
     * 数据历史
     */
    private void dataHistory() {
        ShellEtcdViewFactory.historyData(this.client(), this.key(), this.getTreeView());
    }

    /**
     * 打开键标签页
     */
    private void openKey() {
        this.getTreeView().openKey(this);
    }

    /**
     * 复制键名
     */
    private void copyKey() {
        ClipboardUtil.setStringAndTip(this.key());
    }

    /**
     * 刷新键信息
     */
    public void refreshKey() {
        StageManager.showMask(this.getWindow(), () -> {
            try {
                ShellEtcdKV kv = this.client().get(this.key());
                if (kv == null) {
                    // 键已被删除
                    FXUtil.runWait(() -> {
                        MessageBox.warn(ShellI18nHelper.etcdKeyNotFound(this.key()), this.getWindow());
                        this.getTreeView().closeKeyTab(this.key());
                        this.changeParentKeyCount(-1);
                        this.remove();
                        if (this.getTreeView().root() != null && this.getTreeView().root().getKeysChild() != null) {
                            this.getTreeView().root().getKeysChild().changeKeyCount(-1);
                        }
                        this.getTreeView().refresh();
                    });
                    return;
                }
                this.kv = kv;
                this.refresh();
            } catch (Exception ex) {
                FXUtil.runLater(() -> MessageBox.exception(ex, this.getWindow()));
            }
        });
    }

    /**
     * 删除键
     */
    public void deleteKey() {
        if (!MessageBox.confirm(ShellI18nHelper.etcdDeleteKeyConfirm(this.key()), this.getWindow())) {
            return;
        }
        StageManager.showMask(this.getWindow(), () -> {
            try {
                long deleted = this.client().delete(this.key());
                FXUtil.runWait(() -> {
                    // 关闭已打开的键标签页
                    this.getTreeView().closeKeyTab(this.key());
                    // 同步父目录键数量
                    this.changeParentKeyCount((int) -deleted);
                    // 从树中移除并同步键总数
                    this.remove();
                    if (this.getTreeView().root() != null && this.getTreeView().root().getKeysChild() != null) {
                        this.getTreeView().root().getKeysChild().changeKeyCount((int) -deleted);
                    }
                    this.getTreeView().refresh();
                    MessageBox.okToast(ShellI18nHelper.etcdDeletedKeys(deleted), this.getWindow());
                });
            } catch (Exception ex) {
                FXUtil.runLater(() -> MessageBox.exception(ex, this.getWindow()));
            }
        });
    }
}