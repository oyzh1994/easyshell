package cn.oyzh.easyshell.trees.db.object;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.ShellDdlHelper;
import cn.oyzh.easyshell.db.info.ShellInfoTrigger;
import cn.oyzh.easyshell.db.info.ShellInfoViewFactory;
import cn.oyzh.easyshell.db.trigger.ShellTriggerTarget;
import cn.oyzh.easyshell.event.db.trigger.ShellDBTriggerEventUtil;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTriggersTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBTriggerTreeItemValue;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.db.ShellDBCopyHelper;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.MenuItem;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 数据库树触发器节点
 * <p>
 * 各数据库共用此节点，触发器数据与操作由 {@link ShellTriggerTarget} 提供。
 *
 * @author oyzh
 * @since 2026-11-28
 */
public class ShellDBTriggerTreeItem extends RichTreeItem<ShellDBTriggerTreeItemValue> {

    /**
     * 当前值
     */
    private final DBTrigger value;

    /**
     * 触发器设计目标
     */
    private final ShellTriggerTarget target;

    /**
     * 获取触发器值
     *
     * @return 触发器值
     */
    public DBTrigger value() {
        return value;
    }

    /**
     * 构造数据库树触发器节点
     *
     * @param trigger  触发器
     * @param treeView 树视图
     * @param target   触发器设计目标
     */
    public ShellDBTriggerTreeItem(DBTrigger trigger, RichTreeView treeView, ShellTriggerTarget target) {
        super(treeView);
        super.setFilterable(true);
        // 触发器对象来自 selectTriggers，只带名称与所属表，进树时补齐库/模式
        target.applyTriggerScope(trigger);
        this.value = trigger;
        this.target = target;
        this.setValue(new ShellDBTriggerTreeItemValue(this));
    }

    @Override
    public ShellDBTriggersTreeItem parent() {
        return (ShellDBTriggersTreeItem) super.parent();
    }

    /**
     * 获取触发器设计目标
     *
     * @return 触发器设计目标
     */
    public ShellTriggerTarget target() {
        return target;
    }

    /**
     * 获取触发器名称
     *
     * @return 触发器名称
     */
    public String triggerName() {
        return this.value.getName();
    }

    /**
     * 获取所属表名称
     *
     * @return 表名称
     */
    public String tableName() {
        return this.value.getTableName();
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>();
        boolean editable = !(this.target instanceof ShellDBTreeItem<?, ?> targetItem) || targetItem.supportObjectEdit();
        if (editable) {
            items.add(MenuItemHelper.designTrigger(this::design));
            items.add(MenuItemHelper.renameTrigger(this::rename));
            items.add(MenuItemHelper.deleteTrigger(this::delete));
            items.add(MenuItemHelper.separator());
            items.add(MenuItemHelper.cloneTrigger(this::cloneTrigger));
        }
        items.add(MenuItemHelper.triggerInfo(this::showInfo));
        String name = this.triggerName();
        ShellDBTreeItem<?, ?> scopeItem = this.target instanceof ShellDBTreeItem<?, ?> item ? item : null;
        String dbName = scopeItem == null ? this.value.getDbName() : scopeItem.dbName();
        String schema = scopeItem == null ? this.value.getSchema() : scopeItem.schema();
        ShellDBCopyHelper.appendCopyMenu(items, name, ShellDBCopyHelper.qualifiedName(
                this.target.getDialect(), dbName, schema, this.tableName(), name));
        return items;
    }

    /**
     * 设计触发器
     */
    private void design() {
        ShellDBTriggerEventUtil.designTrigger(this.target, this.value);
    }

    /**
     * 查看触发器信息
     */
    public void showInfo() {
        ShellInfoViewFactory.triggerInfo(this::loadTriggerInfo);
    }

    /**
     * 加载触发器信息数据
     *
     * @return 触发器信息数据
     */
    private ShellInfoTrigger loadTriggerInfo() {
        String definition = this.value.getDefinition();
        String createDefinition = this.target.triggerDefinition(this.value);
        if (StringUtil.isBlank(definition)) {
            definition = createDefinition;
        }
        return ShellInfoTrigger.of(this.target.getDialect(), this.triggerName())
                .tableName(this.tableName())
                .policy(this.value.getPolicy())
                .definition(definition)
                .createDefinition(createDefinition);
    }

    @Override
    public void rename() {
        String newName = MessageBox.prompt(I18nHelper.pleaseInputName(), this.triggerName(), this.getWindow());
        // 名称为null或者跟当前名称相同，则忽略
        if (newName == null || Objects.equals(newName, this.triggerName())) {
            return;
        }
        // 检查名称
        if (StringUtil.isBlank(newName)) {
            MessageBox.warn(I18nHelper.pleaseInputContent(), this.getWindow());
            return;
        }
        StageManager.showMask(StageManager.getFrontWindow(), () -> {
            try {
                this.target.renameTrigger(this.value, newName);
                // 先记录旧名称再更新节点值，避免异步事件读取到新名称
                ShellDBTriggerEventUtil.renameTrigger(this.target, this.value, newName);
                this.value.setName(newName);
                this.refresh();
                // 回读目录刷新节点：部分方言会把未加引号的新名规范成大写，
                // 继续使用用户输入的名称会让后续定义查询按错误的大小写匹配。
                this.target.reloadTriggers();
            } catch (Exception ex) {
                MessageBox.exception(ex, this.getWindow());
            }
        });
    }

    /**
     * 克隆触发器
     */
    private void cloneTrigger() {
        StageManager.showMask(this.getWindow(), this::doCloneTrigger);
    }

    /**
     * 执行克隆触发器
     */
    private void doCloneTrigger() {
        try {
            String newName = ShellDdlHelper.cloneObjectName(
                    this.triggerName(), DBUtil.genCloneName(), this.target.getDialect());
            this.target.cloneTrigger(this.value, newName);
            this.target.reloadTriggers();
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    @Override
    public void delete() {
        if (!MessageBox.confirm(ShellI18nHelper.confirmDeleteTrigger(this.triggerName()), this.getWindow())) {
            return;
        }
        StageManager.showMask(StageManager.getFrontWindow(), () -> {
            try {
                this.target.dropTrigger(this.value);
                ShellDBTriggerEventUtil.dropTrigger(this.target, this.value);
                super.remove();
            } catch (Exception ex) {
                MessageBox.exception(ex, this.getWindow());
            }
        });
    }

    @Override
    public void onPrimarySingleClick() {
        this.design();
    }
}
