package cn.oyzh.easyshell.trees.oracle.function;

import cn.oyzh.easyshell.db.info.ShellDBDefinitionInfoData;
import cn.oyzh.easyshell.db.info.ShellDBInfoViewFactory;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.event.oracle.ShellOracleEventUtil;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.oracle.function.OracleFunction;
import cn.oyzh.easyshell.trees.db.DBObjectKind;
import cn.oyzh.easyshell.trees.db.DBObjectTreeItem;
import cn.oyzh.easyshell.trees.db.value.DBObjectTreeItemValue;
import cn.oyzh.easyshell.trees.oracle.schema.ShellOracleSchemaTreeItem;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.gui.svg.glyph.database.FunctionSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.StageManager;

/**
 * Oracle数据库树函数节点
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class ShellOracleFunctionTreeItem extends DBObjectTreeItem<DBObjectTreeItemValue, OracleFunction, ShellOracleClient, ShellOracleFunctionsTreeItem> {

    /**
     * 构造Oracle数据库树函数节点
     *
     * @param function 函数
     * @param treeView 树视图
     */
    public ShellOracleFunctionTreeItem(OracleFunction function, RichTreeView treeView) {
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
     * 获取模式名称
     *
     * @return 模式名称
     */
    public String schema() {
        return this.dbName();
    }

    /**
     * 获取连接信息
     *
     * @return 连接信息
     */
    public ShellConnect info() {
        return this.parent().info();
    }

    /**
     * 获取连接名称
     *
     * @return 连接名称
     */
    public String infoName() {
        return this.parent().infoName();
    }

    /**
     * 获取所属模式节点
     *
     * @return 模式节点
     */
    public ShellOracleSchemaTreeItem dbItem() {
        return this.parent().parent();
    }

    @Override
    public void open() {
        this.design();
    }

    @Override
    public void design() {
        ShellOracleEventUtil.designFunction(this.value(), this.dbItem());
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
        ShellOracleEventUtil.dropFunction(this);
    }

    @Override
    protected void renameObject(String oldName, String newName) {
        this.dbItem().renameFunction(oldName, newName);
    }

    @Override
    protected void onRenamed(String oldName, String newName) {
        ShellOracleEventUtil.functionRenamed(oldName, newName, this.dbItem());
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
            String cloneFunction = this.functionName() + DBUtil.genCloneName();
            this.dbItem().cloneFunction(this.functionName(), cloneFunction);
            OracleFunction function = this.dbItem().selectFunction(cloneFunction);
            this.parent().addFunction(function);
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
        OracleFunction function = this.dbItem().selectFunction(this.functionName());
        if (function == null) {
            return null;
        }
        return ShellDBDefinitionInfoData.of(DBDialect.ORACLE, function.getName())
                .definition(function.getDefinition())
                .createDefinition(function.getCreateDefinition());
    }

    @Override
    public void loadChild() {
        try {
            this.setLoaded(true);
            this.setLoading(true);
            OracleFunction function = this.client().selectFunction(this.dbName(), this.functionName());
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
}
