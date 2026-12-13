package cn.oyzh.easyshell.oracle.object;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.fx.db.routine.ShellDBParamModeComboBox;
import cn.oyzh.easyshell.fx.db.ShellDBEnumTextFiled;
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
 * Oracle存储程序参数
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class OracleRoutineParam extends DBObject implements DBRoutineParam {

    /**
     * 数据库客户端
     */
    private ShellOracleClient dbClient;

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
        comboBox.setDialect(DBDialect.ORACLE);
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
//        //ShellOracleClient dbClient = CacheHelper.get("oracle:dbClient");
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
        //     if (OracleColumnUtil.supportDigits(this.getType())) {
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
        //     if (OracleColumnUtil.supportSize(this.getType())) {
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
    //        //ShellOracleClient dbClient = CacheHelper.get("oracle:dbClient");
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
        ShellDBParamModeComboBox comboBox = new ShellDBParamModeComboBox(DBDialect.ORACLE);
        comboBox.selectedItemChanged((observable, oldValue, newValue) -> this.setMode(newValue));
        comboBox.selectFirstIfNull(this.getMode());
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
        if (StringUtil.isNotBlank(this.getName())) {
            definition += DBUtil.wrap(this.getName(), DBDialect.ORACLE);
        }
        if (StringUtil.isNotBlank(this.getMode())) {
            if (StringUtil.containsIgnoreCase(this.getMode(), "IN") && StringUtil.containsIgnoreCase(this.getMode(), "OUT")) {
                definition += " IN OUT ";
            } else if (StringUtil.containsIgnoreCase(this.getMode(), "IN")) {
                definition += " IN ";
            } else if (StringUtil.containsIgnoreCase(this.getMode(), "OUT")) {
                definition += " OUT ";
            }
        }
        // 旧实现直接输出 this.getType()：设计页选 BIGINT/JSON 时 Oracle 的 DDL 能执行，
        // 但 PL/SQL 编译成 INVALID 并报 PLS-00201（必须声明标识符），保存后被
        // assertFunctionValid 判为失败。参数与返回值统一走 routineType 映射。
        // definition += " " + this.getType();
        definition += " " + routineType(this.getType());
        return definition;
    }

    /**
     * 获取类型定义（用于函数返回类型）。
     *
     * @return 类型定义
     */
    public String getTypeDefinition() {
        if (StringUtil.isBlank(this.getType())) {
            return "";
        }
        // 旧实现直接返回 this.getType()，BIGINT/JSON 在 Oracle PL/SQL 中不可编译。
        // return this.getType();
        return routineType(this.getType());
    }

    /**
     * Oracle 例程参数/返回类型映射。
     *
     * <p>设计页类型清单复用了表列类型，但 PL/SQL 与 SQL 的类型集合并不完全一致：
     * BIGINT、JSON 在 Oracle 11g/23c 里可以出现在 DDL 文本中，例程却会编译成
     * INVALID（PLS-00201: must be declared）。表列 DDL 不走这里，只修正函数/过程。</p>
     *
     * @param type 设计页类型
     * @return PL/SQL 可编译类型
     */
    static String routineType(String type) {
        if (StringUtil.isBlank(type)) {
            return type;
        }
        String upper = type.trim().toUpperCase(Locale.ROOT);
        return switch (upper) {
            // Oracle 没有 BIGINT；PL/SQL 例程签名也不接受受约束的 NUMBER(19)
            // （会报 PLS-00103: 出现符号 "("），只能用无精度 NUMBER。
            // 表列 DDL 仍按 NUMBER(19) 映射，二者不要混用。
            case "BIGINT" -> "NUMBER";
            // JSON 是 SQL 侧类型，PL/SQL 例程签名用 CLOB 承载。
            case "JSON" -> "CLOB";
            default -> type;
        };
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
            //            if (OracleColumnUtil.supportEnum(type)) {
            //                this.setValue(sub1);
            //            } else if (OracleColumnUtil.supportDigits(type) && sub1.contains(",")) {
            if (DBColumnFieldManager.supportDigits(DBDialect.ORACLE, type) && sub1.contains(",")) {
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
    //     return OracleColumnUtil.supportDigits(this.getType());
    // }
    //
    // public boolean supportEnum() {
    //     return OracleColumnUtil.supportEnum(this.getType());
    // }

    /**
     * 设置数据库客户端
     *
     * @param dbClient 数据库客户端
     */
    public void setDbClient(ShellOracleClient dbClient) {
        if (this.dbClient != null) {
            return;
        }
        this.dbClient = dbClient;
        //ShellOracleClient dbClient = CacheHelper.get("oracle:dbClient");
        if (dbClient != null) {
            // 类型变更
            this.typeProperty().addListener((observable, oldValue, newValue) -> {
                //                if (OracleColumnUtil.supportCharset(this.getType())) {
                //                    this.getCharsetControl().enable();
                //                    this.getCollationControl().enable();
                //                } else {
                //                    this.getCharsetControl().disable();
                //                    this.getCharsetControl().clearSelection();
                //                    this.getCollationControl().disable();
                //                    this.getCollationControl().clearSelection();
                //                }
                if (DBColumnFieldManager.supportDigits(DBDialect.ORACLE, this.getType())) {
                    this.getDigitsControl().enable();
                } else {
                    this.getDigitsControl().disable();
                    this.getDigitsControl().clear();
                }
                if (DBColumnFieldManager.supportSize(DBDialect.ORACLE, this.getType())) {
                    this.getSizeControl().enable();
                } else {
                    this.getSizeControl().disable();
                    this.getSizeControl().clear();
                }
                if (DBColumnFieldManager.supportValue(DBDialect.ORACLE, this.getType())) {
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
