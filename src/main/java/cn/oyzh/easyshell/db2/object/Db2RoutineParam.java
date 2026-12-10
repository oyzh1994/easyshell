package cn.oyzh.easyshell.db2.object;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.util.db2.ShellDb2ColumnUtil;
import cn.oyzh.easyshell.fx.db.ShellDBEnumTextFiled;
import cn.oyzh.easyshell.fx.db.routine.ShellDBParamModeComboBox;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.object.DBObject;
import cn.oyzh.fx.db.routine.DBRoutineParam;
import cn.oyzh.fx.db.ui.DBFiledTypeComboBox;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.gui.text.field.ClearableTextField;
import cn.oyzh.fx.gui.text.field.NumberTextField;
import cn.oyzh.fx.plus.tableview.TableViewUtil;
import cn.oyzh.i18n.I18nHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Db2存储程序参数
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class Db2RoutineParam extends DBObject implements DBRoutineParam {

    /**
     * 数据库客户端
     */
    private ShellDb2Client dbClient;

    /**
     * 是否为函数参数。DB2 的 SQL 函数只支持 IN 参数，OUT/INOUT 仅 LANGUAGE C 外部函数支持。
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
     * 设置是否为函数参数，函数参数固定为 IN。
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
        comboBox.setDialect(DBDialect.DB2);
        comboBox.selectedItemChanged((observable, oldValue, newValue) -> this.setType(newValue));
        comboBox.selectFirstIfNull(this.getType());
        TableViewUtil.selectRowOnMouseClicked(comboBox);
        return comboBox;
    }
//
//    private DBCharsetComboBox charsetControl;
//
//    /**
//     * 获取字符集组件
//     *
//     * @return 字符集组件
//     */
//    public DBCharsetComboBox getCharsetControl() {
//        if (this.charsetControl != null) {
//            return this.charsetControl;
//        }
//        //ShellDb2Client dbClient = CacheHelper.get("db2:dbClient");
//        DBCharsetComboBox comboBox = new DBCharsetComboBox();
//        this.charsetControl = comboBox;
//        comboBox.init(this.dbClient);
//        comboBox.selectedItemChanged((observable, oldValue, newValue) -> this.setCharset(newValue));
//        comboBox.select(this.getCharset());
//        TableViewUtil.selectRowOnMouseClicked(comboBox);
//        return comboBox;
//    }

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
        // Runnable func = () -> {
        //     if (Db2ColumnUtil.supportDigits(this.getType())) {
        //         textField.enable();
        //     } else {
        //         textField.disable();
        //         textField.clear();
        //     }
        // };
        // this.typeProperty().addListener((observable, oldValue, newValue) -> func.run());
        // func.run();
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
        // Runnable func = () -> {
        //     if (Db2ColumnUtil.supportSize(this.getType())) {
        //         textField.enable();
        //     } else {
        //         textField.disable();
        //         textField.clear();
        //     }
        // };
        // this.typeProperty().addListener((observable, oldValue, newValue) -> func.run());
        // func.run();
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

//    private DBCollationComboBox collationControl;

    //    /**
    //     * 获取排序组件
    //     *
    //     * @return 排序组件
    //     */
    //    public DBCollationComboBox getCollationControl() {
    //        if (this.collationControl != null) {
    //            return collationControl;
    //        }
    //        //ShellDb2Client dbClient = CacheHelper.get("db2:dbClient");
    //        DBCollationComboBox comboBox = new DBCollationComboBox();
    //        this.collationControl = comboBox;
    //        comboBox.init(this.getCharset(), this.dbClient);
    //        comboBox.selectedItemChanged((observable, oldValue, newValue) -> this.setCollation(newValue));
    //        comboBox.select(this.getCollation());
    //        // this.charsetProperty().addListener((observable, oldValue, newValue) -> {
    //        //     comboBox.init(newValue, dbClient);
    //        //     comboBox.selectFirst();
    //        // });
    //        TableViewUtil.selectRowOnMouseClicked(comboBox);
    //        return comboBox;
    //    }

    /**
     * 获取模式组件
     *
     * @return 模式组件
     */
    public ShellDBParamModeComboBox getModeControl() {
        if (this.functionParam) {
            this.setMode("IN");
        }
        ShellDBParamModeComboBox comboBox = new ShellDBParamModeComboBox(DBDialect.DB2, this.functionParam);
        comboBox.selectedItemChanged((observable, oldValue, newValue) -> this.setMode(newValue));
        // 驱动元数据可能返回 IN OUT，下拉项是 IN/OUT；先归一，避免双向参数回显为空
        String mode = this.getMode();
        if (StringUtil.equalsIgnoreCase(mode, "IN OUT") || StringUtil.equalsIgnoreCase(mode, "INOUT")) {
            mode = "IN/OUT";
        }
        comboBox.selectFirstIfNull(mode);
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
        return Objects.equals(this.getPosition(), 0) && StringUtil.equalsIgnoreCase(this.getMode(), "OUT");
    }

    /**
     * 获取字段定义
     *
     * @return 字段定义
     */
    public String getDefinition() {
        String definition = "";
        // DB2 的双向参数关键字是 INOUT（一个词），不是 IN OUT
        if (!this.functionParam && StringUtil.isNotBlank(this.getMode())) {
            if (StringUtil.containsIgnoreCase(this.getMode(), "IN") && StringUtil.containsIgnoreCase(this.getMode(), "OUT")) {
                definition += "INOUT ";
            } else if (StringUtil.containsIgnoreCase(this.getMode(), "IN")) {
                definition += "IN ";
            } else if (StringUtil.containsIgnoreCase(this.getMode(), "OUT")) {
                definition += "OUT ";
            }
        }
        if (StringUtil.isNotBlank(this.getName())) {
            definition += DBUtil.wrap(this.getName(), DBDialect.DB2) + " ";
        }
        definition += this.getTypeDefinition();
        return definition;
    }

    /**
     * 获取类型定义（用于函数返回类型、参数类型，含长度/精度）。
     *
     * @return 类型定义
     */
    public String getTypeDefinition() {
        if (StringUtil.isBlank(this.getType())) {
            return "";
        }
        StringBuilder definition = new StringBuilder(this.getType());
        // DB2 的 VARCHAR/CHAR 等必须带长度；未填长度时用类型默认长度兜底，
        // 否则会生成裸 VARCHAR，被 DB2 拒绝（SQLCODE=-604 / 42611）
        boolean supportSize = DBColumnFieldManager.supportSize(DBDialect.DB2, this.getType());
        Integer size = this.getSize();
        if (size == null && supportSize) {
            size = ShellDb2ColumnUtil.requiredSize(this.getType());
        }
        // 必须再次校验 supportSize：DB2 回读会把 INTEGER/SMALLINT/BIGINT 的字节长度填进 size
        // （如 INTEGER -> 4），整数类型不接受长度参数，补成 INTEGER(4) 会报 SQLCODE=-104 / 42601
        if (size != null && supportSize) {
            definition.append('(').append(size);
            if (DBColumnFieldManager.supportDigits(DBDialect.DB2, this.getType()) && this.getDigits() != null) {
                definition.append(',').append(this.getDigits());
            }
            definition.append(')');
        }
        return definition.toString();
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
            //            if (Db2ColumnUtil.supportEnum(type)) {
            //                this.setValue(sub1);
            //            } else if (Db2ColumnUtil.supportDigits(type) && sub1.contains(",")) {
            if (DBColumnFieldManager.supportDigits(DBDialect.DB2, type) && sub1.contains(",")) {
                String[] arr = sub1.split(",");
                this.setSize(Integer.parseInt(arr[0]));
                this.setDigits(Integer.parseInt(arr[1]));
            } else {
                this.setSize(Integer.parseInt(sub1));
            }
        }
        this.setType(type.toUpperCase(Locale.ROOT));
    }

    // public boolean supportDigits() {
    //     return Db2ColumnUtil.supportDigits(this.getType());
    // }
    //
    // public boolean supportEnum() {
    //     return Db2ColumnUtil.supportEnum(this.getType());
    // }

    /**
     * 设置数据库客户端
     *
     * @param dbClient 数据库客户端
     */
    public void setDbClient(ShellDb2Client dbClient) {
        if (this.dbClient != null) {
            return;
        }
        this.dbClient = dbClient;
        //ShellDb2Client dbClient = CacheHelper.get("db2:dbClient");
        if (dbClient != null) {
            // 类型变更
            this.typeProperty().addListener((observable, oldValue, newValue) -> {
                //                if (Db2ColumnUtil.supportCharset(this.getType())) {
                //                    this.getCharsetControl().enable();
                //                    this.getCollationControl().enable();
                //                } else {
                //                    this.getCharsetControl().disable();
                //                    this.getCharsetControl().clearSelection();
                //                    this.getCollationControl().disable();
                //                    this.getCollationControl().clearSelection();
                //                }
                if (DBColumnFieldManager.supportDigits(DBDialect.DB2, this.getType())) {
                    this.getDigitsControl().enable();
                } else {
                    this.getDigitsControl().disable();
                    this.getDigitsControl().clear();
                }
                if (DBColumnFieldManager.supportSize(DBDialect.DB2, this.getType())) {
                    this.getSizeControl().enable();
                } else {
                    this.getSizeControl().disable();
                    this.getSizeControl().clear();
                }
                if (DBColumnFieldManager.supportValue(DBDialect.DB2, this.getType())) {
                    this.getValueControl().enable();
                } else {
                    this.getValueControl().disable();
                    this.getValueControl().clear();
                }
            });

            //            // 字符集变更
            //            this.charsetProperty().addListener((observable, oldValue, newValue) -> {
            //                this.getCollationControl().init(newValue, dbClient);
            //                this.getCollationControl().select(this.getCollation());
            //            });
        }
    }
}
