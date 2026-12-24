package cn.oyzh.easyshell.trees.db.object;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.ShellDdlHelper;
import cn.oyzh.easyshell.db.info.ShellInfoSequence;
import cn.oyzh.easyshell.db.info.ShellInfoViewFactory;
import cn.oyzh.easyshell.event.db.sequence.ShellDBSequenceEventUtil;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBSequencesTreeItem;
import cn.oyzh.easyshell.trees.db.scope.ShellDBScopeTarget;
import cn.oyzh.easyshell.trees.db.value.ShellDBSequenceTreeItemValue;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.db.ShellDBCopyHelper;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;
import cn.oyzh.fx.db.sequence.DBSequence;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.MenuItem;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 数据库序列节点
 * <p>
 * 序列节点的设计、删除、重命名、克隆与信息入口全部基于 {@link DBClient} 的序列契约实现，
 * 作用域统一取 {@link #dbName()} 与 {@link #schema()}，因此各方言共用本类，不再各写一份子类。
 *
 * @param <C> 客户端类型
 * @author oyzh
 * @since 2026-12-02
 */
public class ShellDBSequenceTreeItem<C extends ShellBaseClient & DBClient>
        extends ShellDBTreeItem<ShellDBSequenceTreeItemValue, C> {

    /**
     * 序列对象
     */
    private final DBSequence value;

    /**
     * 构造序列节点
     *
     * @param value    序列对象
     * @param treeView 树视图
     */
    public ShellDBSequenceTreeItem(DBSequence value, RichTreeView treeView) {
        super(treeView);
        this.value = value;
        this.setValue(new ShellDBSequenceTreeItemValue(this));
    }

    /**
     * 获取序列对象
     *
     * @return 序列对象
     */
    public DBSequence value() {
        return this.value;
    }

    @SuppressWarnings("unchecked")
    @Override
    public ShellDBSequencesTreeItem<C> parent() {
        return (ShellDBSequencesTreeItem<C>) (Object) this.getParent();
    }

    /**
     * 获取序列名称
     *
     * @return 序列名称
     */
    public String objectName() {
        return this.value == null ? null : this.value.getName();
    }

    /**
     * 获取序列名称
     *
     * @return 名称
     */
    public String sequenceName() {
        return this.objectName();
    }

    /**
     * 打开序列，默认进入设计
     */
    public void open() {
        this.design();
    }

    /**
     * 设计序列
     */
    public void design() {
        ShellDBSequenceEventUtil.designSequence(this.value(), this.dbItem());
    }

    /**
     * 获取序列目标节点
     *
     * @return 所属作用域节点
     */
    protected ShellDBTreeItem<?, C> dbItem() {
        return this.scopeItem();
    }

    /**
     * 克隆序列
     * <p>
     * 「遮罩 → 执行」是各对象族的固定模板，方言只需提供执行细节。
     */
    public void cloneObject() {
        StageManager.showMask(this.getWindow(), this::doCloneSequence);
    }

    /**
     * 克隆序列实际业务
     * <p>
     * 克隆后重新读取一次序列对象并挂到序列分组上。
     */
    protected void doCloneSequence() {
        try {
            String cloneName = ShellDdlHelper.cloneObjectName(
                    this.sequenceName(), DBUtil.genCloneName(), this.getDialect());
            this.client().cloneSequence(new DBCloneParam(this.dbName(), this.schema(), this.sequenceName(), cloneName, false));
            DBSequenceSelectParam param = new DBSequenceSelectParam(this.dbName(), this.schema(), cloneName);
            DBSequence sequence = this.client().selectSequence(param);
            if (sequence != null && this.parent() != null) {
                this.parent().addSequence(sequence);
            }
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 查看序列信息
     */
    public void showInfo() {
        ShellInfoViewFactory.sequenceInfo(this::loadSequenceInfo);
    }

    /**
     * 是否展示信息菜单
     * <p>
     * 各支持序列的方言均展示信息页；DDL 由 {@link DBClient#showCreateSequence(DBSequence)}
     * 统一提供，H2 现可通过生成器重建建序列语句，不再特殊关闭。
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
        return ShellI18nHelper.confirmDeleteSequence(this.objectName());
    }

    /**
     * 执行删除
     */
    protected void dropObject() throws SQLException {
        DBSequence sequence = this.value();
        ShellDBTreeItem<?, C> item = this.dbItem();
        if (item instanceof ShellDBScopeTarget target) {
            target.dropSequence(sequence);
        } else {
            this.client().dropSequence(sequence);
        }
    }

    /**
     * 删除后回调
     */
    protected void onDropped() {
        ShellDBSequenceEventUtil.dropSequence(this);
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
            target.renameSequence(oldName, newName);
        } else {
            this.client().renameSequence(new DBRenameParam(this.dbName(), this.schema(), oldName, newName));
        }
    }

    /**
     * 重命名后回调
     *
     * @param oldName 原名称
     * @param newName 新名称
     */
    protected void onRenamed(String oldName, String newName) {
        ShellDBSequenceEventUtil.sequenceRenamed(oldName, newName, this);
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>();
        items.add(MenuItemHelper.designSequence(this::design));
        items.add(MenuItemHelper.renameSequence(this::rename));
        items.add(MenuItemHelper.deleteSequence(this::delete));
        items.add(MenuItemHelper.separator());
        items.add(MenuItemHelper.cloneSequence(this::cloneObject));
        if (this.infoSupported()) {
            items.add(MenuItemHelper.sequenceInfo(this::showInfo));
        }
        this.appendMenuItems(items);
        ShellDBCopyHelper.appendObjectMenu(items, this, this.sequenceName());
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
     *
     * @param name 新名称
     */
    protected void setObjectName(String name) {
        this.value().setName(name);
    }

    @Override
    public void onPrimarySingleClick() {
        this.open();
    }

    /**
     * 加载序列信息
     *
     * @return 序列信息
     */
    protected ShellInfoSequence loadSequenceInfo() {
        DBSequenceSelectParam param = new DBSequenceSelectParam(this.dbName(), this.schema(), this.sequenceName());
        DBSequence sequence = this.client().selectSequence(param);
        if (sequence == null) {
            return null;
        }
        // H2 的序列元数据不直接返回 DDL，统一通过 DBClient 契约按对象重建。
        String createDefinition = StringUtil.isBlank(sequence.getCreateDefinition())
                ? this.client().showCreateSequence(sequence)
                : sequence.getCreateDefinition();
        ShellInfoSequence data = ShellInfoSequence.of(this.getDialect(), sequence.getName())
                .createDefinition(createDefinition);
        if (sequence.getMinVal() != null) {
            data.minVal(sequence.getMinVal() + "");
        }
        if (sequence.getMaxVal() != null) {
            data.maxVal(sequence.getMaxVal() + "");
        }
        if (sequence.getCurrentVal() != null) {
            data.currentVal(sequence.getCurrentVal() + "");
        }
        if (sequence.getIncrementBy() != null) {
            data.incrementBy(sequence.getIncrementBy() + "");
        }
        data.order(sequence.isOrder() ? "Y" : "N")
                .cycle(sequence.isCycle() ? "Y" : "N");
        return data;
    }
}
