package cn.oyzh.easyshell.db.base;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.fx.db.ShellDBEnumTextFiled;
import cn.oyzh.easyshell.fx.db.routine.ShellDBParamModeComboBox;
import cn.oyzh.easyshell.util.db.ShellDBParamModeUtil;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.routine.DBRoutineParamBase;
import cn.oyzh.fx.db.ui.DBFiledTypeComboBox;
import cn.oyzh.fx.db.ui.DBCharsetComboBox;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.gui.text.field.NumberTextField;
import cn.oyzh.fx.plus.tableview.TableViewUtil;
import cn.oyzh.i18n.I18nHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 存储例程参数公共实现。
 * <p>
 * 集中维护名称、类型、长度、小数位、值、模式等设计页控件以及 DTD 解析、
 * 状态监听；方言特有定义语句、返回参数判定和字符集/排序控件由子类覆盖。
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class ShellDBRoutineParamBase extends DBRoutineParamBase {

    /**
     * 是否为函数参数
     */
    private boolean functionParam;

    /**
     * 数据库客户端
     */
    protected DBClient dbClient;

    /**
     * 构造方言参数
     *
     * @param dialect 方言
     */
    protected ShellDBRoutineParamBase(DBDialect dialect) {
        super(dialect);
    }

    /**
     * 判断是否Function参数。
     *
     * @return 判断结果。
     */
    public boolean isFunctionParam() {
        return this.functionParam;
    }

    /**
     * 设置Function参数。
     *
     * @param functionParam function参数。
     */
    public void setFunctionParam(boolean functionParam) {
        this.functionParam = functionParam;
        // 不可一概而论「函数参数只能 IN」：MySQL、OceanBase MySQL 模式、SQL Server 的函数参数仅支持 IN；
        // MariaDB 10.8+、DB2 SQL 标量函数、Oracle、PostgreSQL、达梦函数均支持 OUT/INOUT。
        // 仅对输入受限方言强制回 IN；旧代码仅在 MySQL/MariaDB/DB2/SQLServer 各自重写里强制 IN，
        // 其中 MariaDB 10.8+ 与 DB2 实际支持输出模式，属于旧实现误限。
        if (functionParam && this.functionParamsInputOnly()) {
            this.setMode("IN");
        }
        if (!functionParam) {
            this.normalizeProcedureMode();
        }
    }

    /**
     * 将当前方言过程不支持的参数模式转换为可保存的等价模式。
     */
    private void normalizeProcedureMode() {
        if (!ShellDBParamModeUtil.inOutOnlyProcedure(this.getDialect(), this.functionParam)) {
            return;
        }
        String mode = this.getMode();
        if (StringUtil.isBlank(mode)) {
            return;
        }
        String normalized = ShellDBParamModeUtil.normalizeProcedureMode(this.getDialect(), mode);
        if (!normalized.equalsIgnoreCase(mode)) {
            this.setMode(normalized);
        }
    }

    /**
     * 函数参数是否仅支持 IN 模式
     *
     * @return 仅支持 IN 时返回 true
     */
    protected boolean functionParamsInputOnly() {
        DBDialect dialect = this.getDialect();
        return dialect == DBDialect.MYSQL
                || dialect == DBDialect.DOLT
                || dialect == DBDialect.GREATSQL
                || dialect == DBDialect.OCEANBASE
                || dialect == DBDialect.POLARDBX
                || dialect == DBDialect.SQLSERVER
                || dialect == DBDialect.FIREBIRD
                || dialect == DBDialect.HSQLDB
                || dialect == DBDialect.IRIS
                || dialect == DBDialect.DERBY;
    }

    /**
     * 模式下拉是否仅允许输入模式
     *
     * @return 仅输入时返回 true
     */
    protected boolean modeInputOnly() {
        // 仅 MySQL/OceanBase/SQL Server 函数参数限制为 IN；MariaDB/DB2/Oracle/PostgreSQL/达梦函数可选 OUT/INOUT
        return this.isFunctionParam() && this.functionParamsInputOnly();
    }

    /**
     * 获取名称组件
     *
     * @return 名称组件
     */
    public ClearableTextField getNameControl() {
        ClearableTextField textField = new ClearableTextField();
        textField.setFlexWidth("100% - 10");
        textField.setPromptText(I18nHelper.pleaseInputContent());
        textField.addTextChangeListener((observable, oldValue, newValue) -> this.setName(newValue));
        textField.setText(this.getName());
        TableViewUtil.rowOnCtrlS(textField);
        TableViewUtil.selectRowOnMouseClicked(textField);
        return textField;
    }

    /**
     * 获取类型组件
     *
     * @return 类型组件
     */
    public DBFiledTypeComboBox getTypeControl() {
        DBFiledTypeComboBox comboBox = new DBFiledTypeComboBox();
        comboBox.setDialect(this.getDialect());
        comboBox.selectedItemChanged((observable, oldValue, newValue) -> this.setType(newValue));
        comboBox.selectFirstIfNull(this.getType());
        TableViewUtil.selectRowOnMouseClicked(comboBox);
        return comboBox;
    }

    /**
     * 获取字符集组件
     *
     * @return 字符集组件
     */
    public DBCharsetComboBox getCharsetControl() {
        if (this.charsetControl != null) {
            return this.charsetControl;
        }
        DBCharsetComboBox comboBox = new DBCharsetComboBox();
        this.charsetControl = comboBox;
        comboBox.init(this.dbClient);
        comboBox.selectedItemChanged((observable, oldValue, newValue) -> this.setCharset(newValue));
        comboBox.select(this.getCharset());
        TableViewUtil.selectRowOnMouseClicked(comboBox);
        return comboBox;
    }

    private DBCharsetComboBox charsetControl;

    private NumberTextField digitsControl;

    /**
     * 获取小数位组件
     *
     * @return 小数位组件
     */
    public NumberTextField getDigitsControl() {
        if (this.digitsControl != null) {
            return this.digitsControl;
        }
        NumberTextField textField = new NumberTextField();
        this.digitsControl = textField;
        textField.setFlexWidth("100% - 12");
        textField.addTextChangeListener((observable, oldValue, newValue) -> this.setDigits(textField.getIntValue()));
        textField.setValue(this.getDigits());
        TableViewUtil.rowOnCtrlS(textField);
        TableViewUtil.selectRowOnMouseClicked(textField);
        return textField;
    }

    private NumberTextField sizeControl;

    /**
     * 获取字段长度组件
     *
     * @return 字段长度组件
     */
    public NumberTextField getSizeControl() {
        if (this.sizeControl != null) {
            return this.sizeControl;
        }
        NumberTextField textField = new NumberTextField();
        this.sizeControl = textField;
        textField.setFlexWidth("100% - 12");
        textField.addTextChangeListener((observable, oldValue, newValue) -> this.setSize(textField.getIntValue()));
        textField.setValue(this.getSize());
        TableViewUtil.rowOnCtrlS(textField);
        TableViewUtil.selectRowOnMouseClicked(textField);
        return textField;
    }

    /**
     * 获取值列表
     *
     * @return 值列表
     */
    public List<String> getValueList() {
        List<String> valueList = new ArrayList<>();
        if (this.getValue() != null) {
            List<String> list = StringUtil.split(this.getValue(), ",");
            for (String s : list) {
                if (s.startsWith("'") && s.endsWith("'")) {
                    valueList.add(s.substring(1, s.length() - 1));
                } else {
                    valueList.add(s);
                }
            }
        }
        return valueList;
    }

    private ShellDBEnumTextFiled valueControl;

    /**
     * 获取值组件
     *
     * @return 值组件
     */
    public ShellDBEnumTextFiled getValueControl() {
        if (this.valueControl != null) {
            return this.valueControl;
        }
        ShellDBEnumTextFiled textField = new ShellDBEnumTextFiled();
        this.valueControl = textField;
        textField.setFlexWidth("100% - 12");
        textField.addTextChangeListener((observable, oldValue, newValue) -> this.setValue(textField.getTextTrim()));
        textField.setValues(this.getValueList());
        TableViewUtil.rowOnCtrlS(textField);
        TableViewUtil.selectRowOnMouseClicked(textField);
        return textField;
    }

    /**
     * 获取模式组件
     *
     * @return 模式组件
     */
    public ShellDBParamModeComboBox getModeControl() {
        // 仅 MySQL/SQL Server 的函数参数强制回 IN 并禁用下拉；
        // MariaDB 10.8+、DB2、Oracle、PostgreSQL、达梦函数支持 OUT/INOUT，保持可编辑。
        boolean inputOnly = this.isFunctionParam() && this.functionParamsInputOnly();
        if (inputOnly) {
            this.setMode("IN");
        } else {
            this.normalizeProcedureMode();
        }
        ShellDBParamModeComboBox comboBox = new ShellDBParamModeComboBox(
                this.getDialect(), this.isFunctionParam(), this.modeInputOnly());
        comboBox.selectedItemChanged((observable, oldValue, newValue) -> this.setMode(newValue));
        comboBox.selectFirstIfNull(this.getMode());
        comboBox.setDisable(inputOnly);
        TableViewUtil.selectRowOnMouseClicked(comboBox);
        return comboBox;
    }

    /**
     * 绑定数据库客户端并注册类型联动监听
     *
     * @param client 客户端
     */
    protected void bindDbClient(DBClient client) {
        if (this.dbClient != null) {
            return;
        }
        this.dbClient = client;
        if (client == null) {
            return;
        }
        this.typeProperty().addListener((observable, oldValue, newValue) -> {
            if (DBColumnFieldManager.supportCharset(this.getDialect(), this.getType())) {
                this.onCharsetSupport(true);
            } else {
                this.onCharsetSupport(false);
            }
            if (DBColumnFieldManager.supportDigits(this.getDialect(), this.getType())) {
                this.getDigitsControl().enable();
            } else {
                this.getDigitsControl().disable();
                this.getDigitsControl().clear();
            }
            if (DBColumnFieldManager.supportSize(this.getDialect(), this.getType())) {
                this.getSizeControl().enable();
            } else {
                this.getSizeControl().disable();
                this.getSizeControl().clear();
            }
            if (DBColumnFieldManager.supportValue(this.getDialect(), this.getType())) {
                this.getValueControl().enable();
            } else {
                this.getValueControl().disable();
                this.getValueControl().clear();
            }
        });
        this.charsetProperty().addListener((observable, oldValue, newValue) -> this.onCharsetChanged(newValue));
    }

    /**
     * 类型是否支持字符集时的联动扩展点
     *
     * @param support 是否支持
     */
    protected void onCharsetSupport(boolean support) {
        // 默认无字符集控件，由 MySQL/MariaDB 子类覆盖
    }

    /**
     * 字符集变化联动扩展点
     *
     * @param charset 字符集
     */
    protected void onCharsetChanged(String charset) {
        // 默认无排序规则控件，由 MySQL/MariaDB 子类覆盖
    }

    /**
     * 设置字段定义标识
     *
     * @param dtdIdentifier 字段定义标识
     */
    public void setDtdIdentifier(String dtdIdentifier) {
        String type;
        if (!dtdIdentifier.contains("(")) {
            type = dtdIdentifier;
        } else {
            type = dtdIdentifier.substring(0, dtdIdentifier.indexOf("("));
            String sub1 = dtdIdentifier.substring(dtdIdentifier.indexOf("(") + 1, dtdIdentifier.lastIndexOf(")"));
            if (DBColumnFieldManager.supportDigits(this.getDialect(), type) && sub1.contains(",")) {
                String[] arr = sub1.split(",");
                this.setSize(Integer.parseInt(arr[0]));
                this.setDigits(Integer.parseInt(arr[1]));
            } else if (StringUtil.isNotBlank(sub1)) {
                this.setSize(Integer.parseInt(sub1));
            }
        }
        this.setType(type.toUpperCase(Locale.ROOT));
    }

    @Override
    public void destroy() {
        if (this.valueControl != null) {
            this.valueControl.destroy();
            this.valueControl = null;
        }
        super.destroy();
    }
}
