package cn.oyzh.easyshell.tabs.db.table;

import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumnKindComboBox;
import cn.oyzh.fx.db.ui.DBDefaultValueTextFiled;
import cn.oyzh.fx.plus.gui.tabs.SubTabController;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.controls.box.FXHBox;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import javafx.fxml.FXML;

/**
 * 数据库表字段高级配置控制器基类。
 * <p>
 * 统一持有各数据库共用的表单控件与当前字段、客户端、回写抑制状态。
 * 表设计页通过 {@link #initColumn(DBColumn, DBClient)} 静态分派到方言实现，
 * 避免按方法名反射查找 {@code init}。方言专用控件与逻辑仍保留在子类。
 *
 * @param <C> 方言字段类型
 * @param <K> 方言客户端类型
 * @author oyzh
 * @since 2026-12-16
 */
public abstract class ShellDBTableColumnExtraController<C extends DBColumn, K extends DBClient> extends SubTabController {

    /**
     * 默认值组件
     */
    @FXML
    protected FXHBox defaultValueBox;

    /**
     * 默认值
     */
    @FXML
    protected DBDefaultValueTextFiled defaultValue;

    /**
     * 自动递增组件
     */
    @FXML
    protected FXHBox autoIncrementBox;

    /**
     * 自动递增
     */
    @FXML
    protected FXCheckBox autoIncrement;

    /**
     * 字段种类组件
     */
    @FXML
    protected FXHBox columnKindBox;

    /**
     * 字段种类
     */
    @FXML
    protected DBColumnKindComboBox columnKind;

    /**
     * 生成表达式组件
     */
    @FXML
    protected FXHBox generatedExpressionBox;

    /**
     * 生成表达式
     */
    @FXML
    protected ClearableTextField generatedExpression;

    /**
     * 数据库字段
     */
    protected C column;

    /**
     * 数据库客户端
     */
    protected K dbClient;

    /**
     * 忽略控件变更回写
     */
    protected boolean ignoreChanged;

    /**
     * 初始化字段高级配置。
     *
     * @param column   数据库字段
     * @param dbClient 数据库客户端
     */
    public abstract void init(C column, K dbClient);

    /**
     * 按公共字段与客户端类型初始化当前方言字段配置。
     *
     * @param column   数据库字段
     * @param dbClient 数据库客户端
     */
    @SuppressWarnings("unchecked")
    public final void initColumn(DBColumn column, DBClient dbClient) {
        this.init((C) column, (K) dbClient);
    }
}
