package cn.oyzh.easyshell.trees.memcached.key;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.dto.memcached.ShellMemcachedKeyItem;
import cn.oyzh.easyshell.memcached.ShellMemcachedClient;
import cn.oyzh.easyshell.trees.memcached.ShellMemcachedTreeItem;
import cn.oyzh.easyshell.trees.memcached.ShellMemcachedTreeView;
import cn.oyzh.easyshell.trees.memcached.keys.ShellMemcachedKeysTreeItem;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.memcached.ShellMemcachedViewFactory;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.fx.plus.gui.svg.glyph.OpenSVGGlyph;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.MenuItem;

import java.util.ArrayList;
import java.util.List;

/**
 * memcached键节点
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellMemcachedKeyTreeItem extends ShellMemcachedTreeItem<ShellMemcachedKeyTreeItemValue> {

    /**
     * 键数据
     */
    private final ShellMemcachedKeyItem item;

    /**
     * 构造memcached键节点
     *
     * @param treeView 树视图
     * @param item     键数据
     */
    public ShellMemcachedKeyTreeItem(ShellMemcachedTreeView treeView, ShellMemcachedKeyItem item) {
        super(treeView);
        this.item = item;
        this.setValue(new ShellMemcachedKeyTreeItemValue(this));
    }

    /**
     * 获取键数据
     *
     * @return 键数据
     */
    public ShellMemcachedKeyItem item() {
        return this.item;
    }

    /**
     * 刷新节点展示
     *
     * @param newItem 新的键数据
     */
    public void update(ShellMemcachedKeyItem newItem) {
        this.item.setFlags(newItem.getFlags());
        this.item.setCas(newItem.getCas());
        this.item.setSize(newItem.getSize());
        this.item.setTtlSeconds(newItem.getTtlSeconds());
        this.item.setExpireAt(newItem.getExpireAt());
        this.item.setFetched(newItem.getFetched());
        this.refresh();
    }

    @Override
    public String key() {
        return this.item.getKey();
    }

    @Override
    public String filterText() {
        return this.item.getKey();
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>(8);
        MenuItem open = MenuItemHelper.menuItem(I18nHelper.open(), new OpenSVGGlyph(), this::open);
        items.add(open);
        FXMenuItem copyKey = MenuItemHelper.copyKey(this::copyKey);
        items.add(copyKey);
        items.add(MenuItemHelper.separator());
        FXMenuItem updateTtl = MenuItemHelper.updateTtl(this::updateTtl);
        items.add(updateTtl);
        FXMenuItem refresh = MenuItemHelper.refreshData(this::refreshData);
        items.add(refresh);
        items.add(MenuItemHelper.separator());
        FXMenuItem delete = MenuItemHelper.deleteKey(this::deleteKey);
        items.add(delete);
        return items;
    }

    @Override
    public void onPrimaryDoubleClick() {
        this.open();
    }

    /**
     * 打开键
     */
    private void open() {
        this.getTreeView().openKey(this);
    }

    /**
     * 复制键名
     */
    private void copyKey() {
        cn.oyzh.fx.plus.util.ClipboardUtil.setStringAndTip(this.item.getKey());
    }

    /**
     * 修改TTL
     */
    private void updateTtl() {
        ShellMemcachedClient client = this.client();
        if (this.connect().isReadonly()) {
            this.showReadonly();
            return;
        }
        StageAdapter adapter = ShellMemcachedViewFactory.ttlKey(client, this.item.getKey(), this.item.getTtlSeconds());
        if (adapter == null) {
            return;
        }
        Integer ttl = adapter.getProp("ttl");
        if (ttl == null) {
            return;
        }
        // -1 表示永不过期
        if (ttl == -1) {
            this.item.setTtlSeconds(-1L);
            this.item.setExpireAt(-1L);
            this.refresh();
        } else if (ttl == 0) {
            // 键已删除
            this.getTreeView().closeKeyTab(this.item.getKey());
            this.removeFromParent();
        } else {
            long now = System.currentTimeMillis();
            this.item.setTtlSeconds((long) ttl);
            this.item.setExpireAt(now + ttl * 1000L);
            this.refresh();
        }
        this.getTreeView().refreshKeyTtl(this.item.getKey());
    }

    /**
     * 刷新键数据
     */
    private void refreshData() {
        this.getTreeView().reloadAllAsync(this.item.getKey());
    }

    /**
     * 删除键
     */
    public void deleteKey() {
        if (this.connect().isReadonly()) {
            this.showReadonly();
            return;
        }
        if (!MessageBox.confirm(ShellI18nHelper.memcachedDeleteKeyConfirm(this.item.getKey()), this.getWindow())) {
            return;
        }
        ShellMemcachedClient client = this.client();
        try {
            boolean deleted = client.delete(this.item.getKey());
            if (deleted) {
                MessageBox.okToast(ShellI18nHelper.memcachedDeletedKey(this.item.getKey()), this.getWindow());
                this.getTreeView().closeKeyTab(this.item.getKey());
                this.removeFromParent();
            } else {
                MessageBox.warn(ShellI18nHelper.memcachedNotDeleted(this.item.getKey()), this.getWindow());
            }
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 从父节点移除
     */
    private void removeFromParent() {
        Object parent = this.getParent();
        if (parent instanceof ShellMemcachedKeysTreeItem keysItem) {
            keysItem.getChildren().remove(this);
            keysItem.changeKeyCount(-1);
        }
    }

    /**
     * 提示只读
     */
    private void showReadonly() {
        MessageBox.warn(new cn.oyzh.easyshell.exception.ShellReadonlyOperationException().getMessage(), this.getWindow());
    }
}
