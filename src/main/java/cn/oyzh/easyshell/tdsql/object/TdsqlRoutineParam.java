package cn.oyzh.easyshell.tdsql.object;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.base.ShellDBRoutineParamBase;
import cn.oyzh.easyshell.tdsql.ShellTdsqlClient;
import cn.oyzh.easyshell.fx.tdsql.ShellTdsqlCollationComboBox;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.plus.tableview.TableViewUtil;

import java.util.Locale;
import java.util.Objects;

/**
 * Tdsql 存储程序参数
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class TdsqlRoutineParam extends ShellDBRoutineParamBase {

    public TdsqlRoutineParam() {
        super(DBDialect.TDSQL);
    }

    private ShellTdsqlCollationComboBox collationControl;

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
            definition += DBUtil.wrap(this.getName(), DBDialect.TDSQL);
        }
        definition += " " + this.getType();
        definition += " (";
        // 与建表列一致：字符串/二进制类型未填长度时回退推荐长度，
        // 否则会生成 TDSQL 不接受的无长度字符串参数定义。
        Integer size = this.getSize();
        if (size == null && DBColumnFieldManager.supportSize(DBDialect.TDSQL, this.getType())
                && (DBColumnFieldManager.supportString(DBDialect.TDSQL, this.getType())
                || DBColumnFieldManager.supportBinary(DBDialect.TDSQL, this.getType()))) {
            size = DBColumnFieldManager.suggestSize(DBDialect.TDSQL, this.getType());
        }
        if (DBColumnFieldManager.supportSize(DBDialect.TDSQL, this.getType()) && size != null) {
            definition += size;
            if (DBColumnFieldManager.supportDigits(DBDialect.TDSQL, this.getType()) && this.getDigits() != null) {
                definition += "," + this.getDigits();
            }
        }
        if (DBColumnFieldManager.supportValue(DBDialect.TDSQL, this.getType()) && this.getValue() != null) {
            definition += this.getValue();
        }
        definition += ")";
        definition = definition.replaceFirst("\\(\\)", "");
        // 字符集、排序：按例程参数语法使用 CHARACTER SET/COLLATE 字符串字面量。
        if (DBColumnFieldManager.supportCharset(DBDialect.TDSQL, this.getType())) {
            if (StringUtil.isNotBlank(this.getCharset())) {
                definition += " CHARACTER SET " + DBUtil.wrapString(this.getCharset(), DBDialect.TDSQL);
            }
            if (StringUtil.isNotBlank(this.getCollation())) {
                definition += " COLLATE " + DBUtil.wrapString(this.getCollation(), DBDialect.TDSQL);
            }
        }
        return definition;
    }
    public ShellTdsqlCollationComboBox getCollationControl() {
        if (this.collationControl != null) {
            return collationControl;
        }
        ShellTdsqlCollationComboBox comboBox = new ShellTdsqlCollationComboBox();
        this.collationControl = comboBox;
        comboBox.init(this.getCharset(), (ShellTdsqlClient) this.dbClient);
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
        this.getCollationControl().init(charset, (ShellTdsqlClient) this.dbClient);
        this.getCollationControl().select(this.getCollation());
    }

    /**
     * 设置数据库客户端
     *
     * @param dbClient 数据库客户端
     */
    public void setDbClient(ShellTdsqlClient dbClient) {
        this.bindDbClient(dbClient);
    }
}
