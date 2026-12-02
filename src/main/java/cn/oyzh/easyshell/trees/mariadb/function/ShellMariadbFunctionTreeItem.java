package cn.oyzh.easyshell.trees.mariadb.function;

import cn.oyzh.easyshell.db.info.ShellDBDefinitionInfoData;
import cn.oyzh.easyshell.db.info.ShellDBInfoViewFactory;
import cn.oyzh.easyshell.event.mariadb.ShellMariadbEventUtil;
import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
import cn.oyzh.easyshell.mariadb.function.MariadbFunction;
import cn.oyzh.easyshell.trees.db.DBObjectKind;
import cn.oyzh.easyshell.trees.db.DBObjectTreeItem;
import cn.oyzh.easyshell.trees.db.value.DBObjectTreeItemValue;
import cn.oyzh.easyshell.trees.mariadb.database.ShellMariadbDatabaseTreeItem;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.gui.svg.glyph.database.FunctionSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.StageManager;

/**
 * mariadb函数节点
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellMariadbFunctionTreeItem extends DBObjectTreeItem<DBObjectTreeItemValue, MariadbFunction, ShellMariadbClient, ShellMariadbFunctionsTreeItem> {

    /**
     * 构造函数节点
     *
     * @param function 函数对象
     * @param treeView 树视图
     */
    public ShellMariadbFunctionTreeItem(MariadbFunction function, RichTreeView treeView) {
        super(treeView, function);
        this.setValue(new DBObjectTreeItemValue(this, this::functionName, FunctionSVGGlyph::new));
    }

    @Override
    protected DBObjectKind kind() {
        return DBObjectKind.FUNCTION;
    }

    /**
     * 获取函数名称
     *
     * @return 函数名称
     */
    public String functionName() {
        return this.objectName();
    }

    /**
     * 获取所属数据库节点
     *
     * @return 数据库节点
     */
    public ShellMariadbDatabaseTreeItem dbItem() {
        return this.parent().parent();
    }

    @Override
    public void open() {
        this.design();
    }

    @Override
    public void design() {
        ShellMariadbEventUtil.designFunction(this.value(), this.dbItem());
    }

    @Override
    protected String confirmDeleteMessage() {
        return ShellI18nHelper.confirmDeleteFunction(this.functionName());
    }

    @Override
    protected void dropObject() {
        this.dbItem().dropFunction(this.value());
    }

    @Override
    protected void onDropped() {
        ShellMariadbEventUtil.dropFunction(this);
    }

    @Override
    protected void renameObject(String oldName, String newName) {
        this.dbItem().renameFunction(oldName, newName);
    }

    @Override
    protected void onRenamed(String oldName, String newName) {
        ShellMariadbEventUtil.functionRenamed(oldName, newName, this.dbItem());
    }

    @Override
    public void cloneObject(boolean includeRecord) {
        StageManager.showMask(this.getWindow(), this::doCloneFunction);
    }

    /**
     * 执行克隆函数
     */
    private void doCloneFunction() {
        try {
            String cloneName = this.functionName() + DBUtil.genCloneName();
            this.dbItem().cloneFunction(this.functionName(), cloneName);
            MariadbFunction function = this.dbItem().selectFunction(cloneName);
            this.dbItem().getFunctionTypeChild().addFunction(function);
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 查看函数信息
     */
    @Override
    public void showInfo() {
        ShellDBInfoViewFactory.functionInfo(this::loadFunctionInfo);
    }

    /**
     * 加载函数信息
     *
     * @return 函数信息
     */
    private ShellDBDefinitionInfoData loadFunctionInfo() {
        MariadbFunction function = this.dbItem().selectFunction(this.functionName());
        if (function == null) {
            return null;
        }
        return ShellDBDefinitionInfoData.of(DBDialect.MARIADB, function.getName())
                .comment(function.getComment())
                .definition(function.getDefinition())
                .createDefinition(function.getCreateDefinition());
    }

    @Override
    public void loadChild() {
        try {
            this.setLoaded(true);
            this.setLoading(true);
            MariadbFunction function = this.client().selectFunction(this.dbName(), this.functionName());
            if (function != null) {
                this.value().copy(function);
            }
        } catch (Exception ex) {
            this.setLoaded(false);
            MessageBox.exception(ex, this.getWindow());
        } finally {
            this.setLoading(false);
        }
    }

    /**
     * 获取连接名称
     *
     * @return 连接名称
     */
    public String infoName() {
        return this.parent().infoName();
    }
}
