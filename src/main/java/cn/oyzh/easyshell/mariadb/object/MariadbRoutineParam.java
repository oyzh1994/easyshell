package cn.oyzh.easyshell.mariadb.object;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.fx.db.ShellDBEnumTextFiled;
import cn.oyzh.fx.db.ui.DBCharsetComboBox;
import cn.oyzh.easyshell.fx.mariadb.ShellMariadbCollationComboBox;
import cn.oyzh.easyshell.fx.db.routine.ShellDBParamModeComboBox;
import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.routine.DBRoutineParam;
import cn.oyzh.fx.db.object.DBObject;
import cn.oyzh.fx.db.ui.DBFiledTypeComboBox;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.gui.text.field.ClearableTextField;
import cn.oyzh.fx.gui.text.field.NumberTextField;
import cn.oyzh.fx.plus.tableview.TableViewUtil;
import cn.oyzh.i18n.I18nHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * MariaDB存储程序参数
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class MariadbRoutineParam extends DBObject implements DBRoutineParam {

    /**
     * db客户端
     */
    private ShellMariadbClient dbClient;

    /**
     * 是否为函数参数，MariaDB 函数参数只能是 IN
     */
    private boolean functionParam;

    /**
     * 判断是否为函数参数
     *
     * @return 是否满足条件
     */
    public boolean isFunctionParam() {
        return functionParam;
    }

    /**
     * 设置函数参数，函数参数固定为 IN
     *
     * @param functionParam 是否为函数参数
     */
    public void setFunctionParam(boolean functionParam) {
        this.functionParam = functionParam;
        if (functionParam) {
            this.setMode("IN");
        }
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
        comboBox.setDialect(DBDialect.MARIADB);
        comboBox.selectedItemChanged((observable, oldValue, newValue) -> this.setType(newValue));
        comboBox.selectFirstIfNull(this.getType());
        TableViewUtil.selectRowOnMouseClicked(comboBox);
        return comboBox;
    }

    /**
     * 字符集组件
     */
    private DBCharsetComboBox charsetControl;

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

    /**
     * 小数位组件
     */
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

    /**
     * 长度组件
     */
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

    /**
     * 值组件
     */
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
     * 排序组件
     */
    private ShellMariadbCollationComboBox collationControl;

    /**
     * 获取排序组件
     *
     * @return 排序组件
     */
    public ShellMariadbCollationComboBox getCollationControl() {
        if (this.collationControl != null) {
            return collationControl;
        }
        ShellMariadbCollationComboBox comboBox = new ShellMariadbCollationComboBox();
        this.collationControl = comboBox;
        comboBox.init(this.getCharset(), this.dbClient);
        comboBox.selectedItemChanged((observable, oldValue, newValue) -> this.setCollation(newValue));
        comboBox.select(this.getCollation());
        TableViewUtil.selectRowOnMouseClicked(comboBox);
        return comboBox;
    }

    /**
     * 获取模式组件
     *
     * @return 模式组件
     */
    public ShellDBParamModeComboBox getModeControl() {
        if (this.functionParam) {
            this.setMode("IN");
        }
        ShellDBParamModeComboBox comboBox = new ShellDBParamModeComboBox(DBDialect.MARIADB, this.functionParam);
        comboBox.selectedItemChanged((observable, oldValue, newValue) -> this.setMode(newValue));
        comboBox.selectFirstIfNull(this.getMode());
        comboBox.setDisable(this.functionParam);
        TableViewUtil.selectRowOnMouseClicked(comboBox);
        return comboBox;
    }

    /**
     * 是否为返回值参数
     *
     * @return 结果
     */
    public boolean isReturnParam() {
        return StringUtil.isBlank(this.getName()) && StringUtil.isBlank(this.getMode());
    }

    /**
     * 获取字段定义
     *
     * @param mode 包含mode类型
     * @return 字段定义
     */
    public String getDefinition(boolean mode) {
        String definition = "";
        if (mode && this.getMode() != null) {
            definition += this.getMode() + " ";
        }
        if (StringUtil.isNotBlank(this.getName())) {
            definition += DBUtil.wrap(this.getName(), DBDialect.MARIADB);
        }
        definition += " " + this.getType();
        definition += " (";
        // 与建表列一致：字符串/二进制类型未填长度时回退推荐长度，
        // 否则会生成 MariaDB 不接受的 VARCHAR（无长度）参数定义。
        Integer size = this.getSize();
        if (size == null && DBColumnFieldManager.supportSize(DBDialect.MARIADB, this.getType())
                && (DBColumnFieldManager.supportString(DBDialect.MARIADB, this.getType())
                || DBColumnFieldManager.supportBinary(DBDialect.MARIADB, this.getType()))) {
            size = DBColumnFieldManager.suggestSize(DBDialect.MARIADB, this.getType());
        }
        if (DBColumnFieldManager.supportSize(DBDialect.MARIADB, this.getType()) && size != null) {
            definition += size;
            if (DBColumnFieldManager.supportDigits(DBDialect.MARIADB, this.getType()) && this.getDigits() != null) {
                definition += "," + this.getDigits();
            }
        }
        if (DBColumnFieldManager.supportValue(DBDialect.MARIADB, this.getType()) && this.getValue() != null) {
            definition += this.getValue();
        }
        definition += ")";
        definition = definition.replaceFirst("\\(\\)", "");
        // 字符集、排序：按例程参数语法使用 CHARACTER SET/COLLATE 字符串字面量。
        if (DBColumnFieldManager.supportCharset(DBDialect.MARIADB, this.getType())) {
            if (StringUtil.isNotBlank(this.getCharset())) {
                definition += " CHARACTER SET " + DBUtil.wrapString(this.getCharset(), DBDialect.MARIADB);
            }
            if (StringUtil.isNotBlank(this.getCollation())) {
                definition += " COLLATE " + DBUtil.wrapString(this.getCollation(), DBDialect.MARIADB);
            }
        }
        return definition;
    }

    /**
     * 设置字段定义标识
     *
     * @param dtdIdentifier 字段定义标识
     */
    public void setDtdIdentifier(String dtdIdentifier) {
        String type;
        if (!dtdIdentifier.contains("(") && !dtdIdentifier.contains(" ")) {
            type = dtdIdentifier;
        } else if (!dtdIdentifier.contains("(")) {
            type = dtdIdentifier;
        } else {
            type = dtdIdentifier.substring(0, dtdIdentifier.indexOf("("));
            String sub1 = dtdIdentifier.substring(dtdIdentifier.indexOf("(") + 1, dtdIdentifier.lastIndexOf(")"));
            if (DBColumnFieldManager.supportEnum(DBDialect.MARIADB, type)) {
                this.setValue(sub1);
            } else if (DBColumnFieldManager.supportDigits(DBDialect.MARIADB, type) && sub1.contains(",")) {
                String[] arr = sub1.split(",");
                this.setSize(Integer.parseInt(arr[0]));
                this.setDigits(Integer.parseInt(arr[1]));
            } else {
                this.setSize(Integer.parseInt(sub1));
            }
        }
        this.setType(type.toUpperCase(Locale.ROOT));
    }

    /**
     * 设置数据库客户端
     *
     * @param dbClient 数据库客户端
     */
    public void setDbClient(ShellMariadbClient dbClient) {
        if (this.dbClient != null) {
            return;
        }
        this.dbClient = dbClient;
        if (dbClient != null) {
            // 类型变更
            this.typeProperty().addListener((observable, oldValue, newValue) -> {
                if (DBColumnFieldManager.supportCharset(DBDialect.MARIADB, this.getType())) {
                    this.getCharsetControl().enable();
                    this.getCollationControl().enable();
                } else {
                    this.getCharsetControl().disable();
                    this.getCharsetControl().clearSelection();
                    this.getCollationControl().disable();
                    this.getCollationControl().clearSelection();
                }
                if (DBColumnFieldManager.supportDigits(DBDialect.MARIADB, this.getType())) {
                    this.getDigitsControl().enable();
                } else {
                    this.getDigitsControl().disable();
                    this.getDigitsControl().clear();
                }
                if (DBColumnFieldManager.supportSize(DBDialect.MARIADB, this.getType())) {
                    this.getSizeControl().enable();
                } else {
                    this.getSizeControl().disable();
                    this.getSizeControl().clear();
                }
                if (DBColumnFieldManager.supportValue(DBDialect.MARIADB, this.getType())) {
                    this.getValueControl().enable();
                } else {
                    this.getValueControl().disable();
                    this.getValueControl().clear();
                }
            });

            // 字符集变更
            this.charsetProperty().addListener((observable, oldValue, newValue) -> {
                this.getCollationControl().init(newValue, dbClient);
                this.getCollationControl().select(this.getCollation());
            });
        }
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
