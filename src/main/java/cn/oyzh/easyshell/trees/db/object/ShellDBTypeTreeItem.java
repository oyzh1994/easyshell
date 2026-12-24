package cn.oyzh.easyshell.trees.db.object;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.ShellDdlHelper;
import cn.oyzh.easyshell.db.info.ShellInfoType;
import cn.oyzh.easyshell.db.info.ShellInfoViewFactory;
import cn.oyzh.easyshell.db.type.ShellTypeTarget;
import cn.oyzh.easyshell.event.db.type.ShellDBTypeEventUtil;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTypesTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBTypeTreeItemValue;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.db.ShellDBCopyHelper;
import cn.oyzh.fx.db.type.DBType;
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
 * 数据库树自定义类型节点
 * <p>
 * 各支持自定义类型的数据库共用此节点，类型数据与操作由 {@link ShellTypeTarget} 提供。
 *
 * @author oyzh
 * @since 2026-11-28
 */
public class ShellDBTypeTreeItem extends RichTreeItem<ShellDBTypeTreeItemValue> {

    /**
     * 当前值
     */
    private final DBType value;

    /**
     * 类型设计目标
     */
    private final ShellTypeTarget target;

    /**
     * 获取类型值
     *
     * @return 类型值
     */
    public DBType value() {
        return value;
    }

    /**
     * 构造数据库树类型节点
     *
     * @param type     类型
     * @param treeView 树视图
     * @param target   类型设计目标
     */
    public ShellDBTypeTreeItem(DBType type, RichTreeView treeView, ShellTypeTarget target) {
        super(treeView);
        super.setFilterable(true);
        this.value = type;
        this.target = target;
        this.setValue(new ShellDBTypeTreeItemValue(this));
    }

    @Override
    public ShellDBTypesTreeItem parent() {
        return (ShellDBTypesTreeItem) super.parent();
    }

    /**
     * 获取类型设计目标
     *
     * @return 类型设计目标
     */
    public ShellTypeTarget target() {
        return target;
    }

    /**
     * 获取类型名称
     *
     * @return 类型名称
     */
    public String typeName() {
        return this.value.getName();
    }

    /**
     * 获取对象类型（ENUM/DOMAIN/OBJECT 等）
     *
     * @return 对象类型
     */
    public String objectType() {
        return this.value.getObjectType();
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>();
        boolean editable = !(this.target instanceof ShellDBTreeItem<?, ?> targetItem) || targetItem.supportObjectEdit();
        if (editable) {
            items.add(MenuItemHelper.designType(this::design));
            items.add(MenuItemHelper.renameType(this::rename));
            items.add(MenuItemHelper.deleteType(this::delete));
            items.add(MenuItemHelper.separator());
            items.add(MenuItemHelper.cloneType(this::cloneType));
        }
        items.add(MenuItemHelper.typeInfo(this::showInfo));
        String name = this.typeName();
        ShellDBCopyHelper.appendCopyMenu(items, name, ShellDBCopyHelper.qualifiedName(
                this.target.getDialect(), this.target.typeDbName(), this.target.typeScope(), name));
        return items;
    }

    /**
     * 设计类型
     */
    private void design() {
        ShellDBTypeEventUtil.designType(this.target, this.value);
    }

    /**
     * 查看类型信息
     */
    public void showInfo() {
        ShellInfoViewFactory.typeInfo(this::loadTypeInfo);
    }

    /**
     * 加载类型信息数据
     *
     * @return 类型信息数据
     */
    private ShellInfoType loadTypeInfo() {
        String createDefinition = this.value.getCreateDefinition();
        if (StringUtil.isBlank(createDefinition)) {
            createDefinition = this.target.showCreateType(this.typeName());
        }
        List<String> dependencies = this.value.getDependencies();
        return ShellInfoType.of(this.target.getDialect(), this.typeName())
                .objectType(this.objectType())
                .definition(createDefinition)
                .bodyDefinition(this.value.getBodyDefinition())
                .dependencies(dependencies == null || dependencies.isEmpty() ? null : String.join("\n", dependencies))
                .createDefinition(createDefinition);
    }

    @Override
    public void rename() {
        String newName = MessageBox.prompt(I18nHelper.pleaseInputName(), this.typeName(), this.getWindow());
        // 名称为null或者跟当前名称相同，则忽略
        if (newName == null || Objects.equals(newName, this.typeName())) {
            return;
        }
        // 检查名称
        if (StringUtil.isBlank(newName)) {
            MessageBox.warn(I18nHelper.pleaseInputContent(), this.getWindow());
            return;
        }
        String oldName = this.typeName();
        StageManager.showMask(StageManager.getFrontWindow(), () -> {
            try {
                this.target.renameType(oldName, newName, this.objectType());
                // 先记录旧名称再更新节点值，避免异步事件读取到新名称
                ShellDBTypeEventUtil.renameType(this.target, this.value, newName);
                this.value.setName(newName);
                this.refresh();
            } catch (Exception ex) {
                MessageBox.exception(ex, this.getWindow());
            }
        });
    }

    /**
     * 克隆类型
     */
    private void cloneType() {
        StageManager.showMask(this.getWindow(), this::doCloneType);
    }

    /**
     * 执行克隆类型
     */
    private void doCloneType() {
        try {
            String newName = ShellDdlHelper.cloneObjectName(
                    this.typeName(), DBUtil.genCloneName(), this.target.getDialect());
            this.target.cloneType(this.typeName(), newName, this.objectType());
            this.target.reloadTypes();
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    @Override
    public void delete() {
        if (!MessageBox.confirm(ShellI18nHelper.confirmDeleteType(this.typeName()), this.getWindow())) {
            return;
        }
        StageManager.showMask(StageManager.getFrontWindow(), () -> {
            try {
                this.target.dropType(this.typeName(), this.objectType());
                ShellDBTypeEventUtil.dropType(this.target, this.value);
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
