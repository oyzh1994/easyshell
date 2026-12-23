package cn.oyzh.easyshell.oceanbase.object;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.base.ShellDBRoutineParamBase;
import cn.oyzh.easyshell.oceanbase.ShellOceanbaseClient;
import cn.oyzh.easyshell.fx.oceanbase.ShellOceanbaseCollationComboBox;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.plus.tableview.TableViewUtil;

import java.util.Locale;
import java.util.Objects;

/**
 * Oceanbase 存储程序参数
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class OceanbaseRoutineParam extends ShellDBRoutineParamBase {

    public OceanbaseRoutineParam() {
        super(DBDialect.OCEANBASE);
    }

    // OceanBase 10.8+（MDEV-10654）起函数参数支持 IN/OUT/INOUT/IN OUT，不再覆盖为仅输入；
    // 旧代码沿用 MySQL 的「函数参数只能 IN」限制，属于过时假设，已由基类按方言判断。
    // @Override
    // protected boolean modeInputOnly() {
    //     return this.isFunctionParam();
    // }

    private ShellOceanbaseCollationComboBox collationControl;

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
            definition += DBUtil.wrap(this.getName(), DBDialect.OCEANBASE);
        }
        definition += " " + this.getType();
        definition += " (";
        // 与建表列一致：字符串/二进制类型未填长度时回退推荐长度，
        // 否则会生成 OceanBase 不接受的 VARCHAR（无长度）参数定义。
        Integer size = this.getSize();
        if (size == null && DBColumnFieldManager.supportSize(DBDialect.OCEANBASE, this.getType())
                && (DBColumnFieldManager.supportString(DBDialect.OCEANBASE, this.getType())
                || DBColumnFieldManager.supportBinary(DBDialect.OCEANBASE, this.getType()))) {
            size = DBColumnFieldManager.suggestSize(DBDialect.OCEANBASE, this.getType());
        }
        if (DBColumnFieldManager.supportSize(DBDialect.OCEANBASE, this.getType()) && size != null) {
            definition += size;
            if (DBColumnFieldManager.supportDigits(DBDialect.OCEANBASE, this.getType()) && this.getDigits() != null) {
                definition += "," + this.getDigits();
            }
        }
        if (DBColumnFieldManager.supportValue(DBDialect.OCEANBASE, this.getType()) && this.getValue() != null) {
            definition += this.getValue();
        }
        definition += ")";
        definition = definition.replaceFirst("\\(\\)", "");
        // 字符集、排序：按例程参数语法使用 CHARACTER SET/COLLATE 字符串字面量。
        if (DBColumnFieldManager.supportCharset(DBDialect.OCEANBASE, this.getType())) {
            if (StringUtil.isNotBlank(this.getCharset())) {
                definition += " CHARACTER SET " + DBUtil.wrapString(this.getCharset(), DBDialect.OCEANBASE);
            }
            if (StringUtil.isNotBlank(this.getCollation())) {
                definition += " COLLATE " + DBUtil.wrapString(this.getCollation(), DBDialect.OCEANBASE);
            }
        }
        return definition;
    }
    public ShellOceanbaseCollationComboBox getCollationControl() {
        if (this.collationControl != null) {
            return collationControl;
        }
        ShellOceanbaseCollationComboBox comboBox = new ShellOceanbaseCollationComboBox();
        this.collationControl = comboBox;
        comboBox.init(this.getCharset(), (ShellOceanbaseClient) this.dbClient);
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
        this.getCollationControl().init(charset, (ShellOceanbaseClient) this.dbClient);
        this.getCollationControl().select(this.getCollation());
    }

    /**
     * 设置数据库客户端
     *
     * @param dbClient 数据库客户端
     */
    public void setDbClient(ShellOceanbaseClient dbClient) {
        this.bindDbClient(dbClient);
    }
}
