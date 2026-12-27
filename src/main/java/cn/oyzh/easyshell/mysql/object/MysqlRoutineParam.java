package cn.oyzh.easyshell.mysql.object;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.base.ShellDBRoutineParamBase;
import cn.oyzh.easyshell.mysql.ShellMysqlClient;
import cn.oyzh.easyshell.fx.mysql.ShellMysqlCollationComboBox;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.plus.tableview.TableViewUtil;

import java.util.Locale;
import java.util.Objects;

/**
 * Mysql 存储程序参数
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class MysqlRoutineParam extends ShellDBRoutineParamBase {

    public MysqlRoutineParam() {
        super(DBDialect.MYSQL);
    }

    private ShellMysqlCollationComboBox collationControl;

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
            definition += DBUtil.wrap(this.getName(), DBDialect.MYSQL);
        }
        definition += " " + this.getType();
        definition += " (";
        // 与建表列一致：字符串/二进制类型未填长度时回退推荐长度，
        // 否则会生成 MySQL 不接受的无长度字符串参数定义。
        Integer size = this.getSize();
        if (size == null && DBColumnFieldManager.supportSize(DBDialect.MYSQL, this.getType())
                && (DBColumnFieldManager.supportString(DBDialect.MYSQL, this.getType())
                || DBColumnFieldManager.supportBinary(DBDialect.MYSQL, this.getType()))) {
            size = DBColumnFieldManager.suggestSize(DBDialect.MYSQL, this.getType());
        }
        if (DBColumnFieldManager.supportSize(DBDialect.MYSQL, this.getType()) && size != null) {
            definition += size;
            if (DBColumnFieldManager.supportDigits(DBDialect.MYSQL, this.getType()) && this.getDigits() != null) {
                definition += "," + this.getDigits();
            }
        }
        if (DBColumnFieldManager.supportValue(DBDialect.MYSQL, this.getType()) && this.getValue() != null) {
            definition += this.getValue();
        }
        definition += ")";
        definition = definition.replaceFirst("\\(\\)", "");
        // 字符集、排序：按例程参数语法使用 CHARACTER SET/COLLATE 字符串字面量。
        if (DBColumnFieldManager.supportCharset(DBDialect.MYSQL, this.getType())) {
            if (StringUtil.isNotBlank(this.getCharset())) {
                definition += " CHARACTER SET " + DBUtil.wrapString(this.getCharset(), DBDialect.MYSQL);
            }
            if (StringUtil.isNotBlank(this.getCollation())) {
                definition += " COLLATE " + DBUtil.wrapString(this.getCollation(), DBDialect.MYSQL);
            }
        }
        return definition;
    }
    /**
     * 获取排序规则Control。
     *
     * @return 处理结果。
     */
    public ShellMysqlCollationComboBox getCollationControl() {
        if (this.collationControl != null) {
            return collationControl;
        }
        ShellMysqlCollationComboBox comboBox = new ShellMysqlCollationComboBox();
        this.collationControl = comboBox;
        comboBox.init(this.getCharset(), (ShellMysqlClient) this.dbClient);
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
        this.getCollationControl().init(charset, (ShellMysqlClient) this.dbClient);
        this.getCollationControl().select(this.getCollation());
    }

    /**
     * 设置数据库客户端
     *
     * @param dbClient 数据库客户端
     */
    public void setDbClient(ShellMysqlClient dbClient) {
        this.bindDbClient(dbClient);
    }
}
