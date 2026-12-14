package cn.oyzh.easyshell.db.base;

import cn.oyzh.easyshell.db.ShellDBForeignKeyControlHelper;
import cn.oyzh.easyshell.fx.db.ShellDBSelectTextField;
import cn.oyzh.easyshell.fx.db.table.ShellDBFieldTextFiled;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.foreignKey.DBForeignKeyBase;
import cn.oyzh.fx.db.foreignKey.DBForeignKeyDeletePolicyComboBox;
import cn.oyzh.fx.db.foreignKey.DBForeignKeyUpdatePolicyComboBox;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import javafx.scene.control.ComboBox;

import java.util.List;

/**
 * 外键模型公共基类
 * <p>
 * 外键设计页通过 FXML 的 {@code valueName} 反射调用模型实例的控件入口，
 * 因此控件方法落在模型上。各方言重复的入口统一转发到
 * {@link ShellDBForeignKeyControlHelper}，方言只提供策略下拉框所需的方言标识
 * 与引用字段的解析模式。
 *
 * @author oyzh
 * @since 2026-12-07
 */
public abstract class ShellDBForeignKeyBase extends DBForeignKeyBase {

    /**
     * 数据库客户端
     */
    protected DBClient dbClient;

    /**
     * 候选字段列表
     */
    protected List<? extends DBColumn> columnList;

    public ShellDBForeignKeyBase(DBDialect dialect) {
        super(dialect);
    }

    /**
     * 获取引用表所属模式
     * <p>
     * 默认与引用库一致；单库方言（H2、SQLite）没有引用库概念，覆写为连接默认模式。
     *
     * @return 模式名称
     */
    protected String referencedSchema() {
        return this.getReferencedDatabase();
    }

    /**
     * 设置数据库客户端
     *
     * @param dbClient 数据库客户端
     */
    public void setDbClient(DBClient dbClient) {
        this.dbClient = dbClient;
    }

    /**
     * 设置候选字段列表
     *
     * @param columnList 候选字段列表
     */
    public void setColumnList(List<? extends DBColumn> columnList) {
        this.columnList = columnList;
    }

    /**
     * 创建名称编辑控件
     *
     * @return 名称编辑控件
     */
    public ClearableTextField getNameControl() {
        return ShellDBForeignKeyControlHelper.nameControl(this);
    }

    /**
     * 创建字段选择控件
     *
     * @return 字段选择控件
     */
    public ShellDBFieldTextFiled getColumnControl() {
        return ShellDBForeignKeyControlHelper.columnControl(this, this.columnList);
    }

    /**
     * 创建引用模式选择控件
     *
     * @return 引用模式选择控件
     */
    public ShellDBSelectTextField getReferencedDatabaseControl() {
        return ShellDBForeignKeyControlHelper.referencedDatabaseControl(this, this.dbClient);
    }

    /**
     * 创建引用表选择控件
     *
     * @return 引用表选择控件
     */
    public ShellDBSelectTextField getReferencedTableControl() {
        return ShellDBForeignKeyControlHelper.referencedTableControl(this, this.dbClient);
    }

    /**
     * 创建引用字段选择控件
     *
     * @return 引用字段选择控件
     */
    public ShellDBFieldTextFiled getReferencedColumnControl() {
        return ShellDBForeignKeyControlHelper.referencedColumnControl(this, this.dbClient, this.referencedSchema());
    }

    /**
     * 创建删除策略选择控件
     *
     * @return 删除策略选择控件
     */
    public ComboBox<String> getDeletePolicyControl() {
        return ShellDBForeignKeyControlHelper.deletePolicyControl(
                new DBForeignKeyDeletePolicyComboBox(this.getDialect()), this);
    }

    /**
     * 创建更新策略选择控件
     *
     * @return 更新策略选择控件
     */
    public ComboBox<String> getUpdatePolicyControl() {
        return ShellDBForeignKeyControlHelper.updatePolicyControl(
                new DBForeignKeyUpdatePolicyComboBox(this.getDialect()), this);
    }
}
