package cn.oyzh.easyshell.polardbx.object;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.base.ShellDBRoutineParamBase;
import cn.oyzh.easyshell.polardbx.ShellPolardbxClient;
import cn.oyzh.easyshell.fx.polardbx.ShellPolardbxCollationComboBox;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.plus.tableview.TableViewUtil;

import java.util.Locale;
import java.util.Objects;

/**
 * Polardbx 存储程序参数
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class PolardbxRoutineParam extends ShellDBRoutineParamBase {

    public PolardbxRoutineParam() {
        super(DBDialect.POLARDBX);
    }

    // 函数参数模式由基类按方言判断，不再沿用「函数参数只能 IN」的旧假设。
    // @Override
    // protected boolean modeInputOnly() {
    //     return this.isFunctionParam();
    // }

    private ShellPolardbxCollationComboBox collationControl;

    @Override
    public boolean isReturnParam() {
        return StringUtil.isBlank(this.getName()) && StringUtil.isBlank(this.getMode());
    }

    @Override
    public String getDefinition(boolean mode) {
        String definition = "";
        if (mode && this.getMode() != null) {
            definition += this.getMode() + " ";
        }
        if (StringUtil.isNotBlank(this.getName())) {
            definition += DBUtil.wrap(this.getName(), DBDialect.POLARDBX);
        }
        definition += " " + this.getType();
        definition += " (";
        // 与建表列一致：字符串/二进制类型未填长度时回退推荐长度，
        // 否则会生成 PolarDB-X 不接受的 VARCHAR（无长度）参数定义。
        Integer size = this.getSize();
        if (size == null && DBColumnFieldManager.supportSize(DBDialect.POLARDBX, this.getType())
                && (DBColumnFieldManager.supportString(DBDialect.POLARDBX, this.getType())
                || DBColumnFieldManager.supportBinary(DBDialect.POLARDBX, this.getType()))) {
            size = DBColumnFieldManager.suggestSize(DBDialect.POLARDBX, this.getType());
        }
        if (DBColumnFieldManager.supportSize(DBDialect.POLARDBX, this.getType()) && size != null) {
            definition += size;
            if (DBColumnFieldManager.supportDigits(DBDialect.POLARDBX, this.getType()) && this.getDigits() != null) {
                definition += "," + this.getDigits();
            }
        }
        if (DBColumnFieldManager.supportValue(DBDialect.POLARDBX, this.getType()) && this.getValue() != null) {
            definition += this.getValue();
        }
        definition += ")";
        definition = definition.replaceFirst("\\(\\)", "");
        // 字符集、排序：按例程参数语法使用 CHARACTER SET/COLLATE 字符串字面量。
        if (DBColumnFieldManager.supportCharset(DBDialect.POLARDBX, this.getType())) {
            if (StringUtil.isNotBlank(this.getCharset())) {
                definition += " CHARACTER SET " + DBUtil.wrapString(this.getCharset(), DBDialect.POLARDBX);
            }
            if (StringUtil.isNotBlank(this.getCollation())) {
                definition += " COLLATE " + DBUtil.wrapString(this.getCollation(), DBDialect.POLARDBX);
            }
        }
        return definition;
    }
    /**
     * 获取排序规则Control。
     *
     * @return 处理结果。
     */
    public ShellPolardbxCollationComboBox getCollationControl() {
        if (this.collationControl != null) {
            return collationControl;
        }
        ShellPolardbxCollationComboBox comboBox = new ShellPolardbxCollationComboBox();
        this.collationControl = comboBox;
        comboBox.init(this.getCharset(), (ShellPolardbxClient) this.dbClient);
        comboBox.selectedItemChanged((observable, oldValue, newValue) -> this.setCollation(newValue));
        comboBox.select(this.getCollation());
        TableViewUtil.selectRowOnMouseClicked(comboBox);
        return comboBox;
    }

    @Override
    protected void onCharsetSupport(boolean support) {
        if (support) {
            this.getCharsetControl().enable();
            this.getCollationControl().enable();
        } else {
            this.getCharsetControl().disable();
            this.getCharsetControl().clearSelection();
            this.getCollationControl().disable();
            this.getCollationControl().clearSelection();
        }
    }

    @Override
    protected void onCharsetChanged(String charset) {
        this.getCollationControl().init(charset, (ShellPolardbxClient) this.dbClient);
        this.getCollationControl().select(this.getCollation());
    }

    /**
     * 设置数据库客户端
     *
     * @param dbClient 数据库客户端
     */
    public void setDbClient(ShellPolardbxClient dbClient) {
        this.bindDbClient(dbClient);
    }
}
