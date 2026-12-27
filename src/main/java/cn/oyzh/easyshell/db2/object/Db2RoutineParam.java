package cn.oyzh.easyshell.db2.object;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.base.ShellDBRoutineParamBase;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.util.db2.ShellDb2ColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.Locale;
import java.util.Objects;

/**
 * Db2 存储程序参数
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class Db2RoutineParam extends ShellDBRoutineParamBase {

    public Db2RoutineParam() {
        super(DBDialect.DB2);
    }

    // DB2 编译型 SQL 标量函数支持 OUT/INOUT（实测 11.5 可创建），不再覆盖为仅输入；
    // 旧限制基于「SQL 函数只支持 IN」的过时假设，已由基类按方言判断（仅 MySQL/SQL Server 仅 IN）。
    // @Override
    // protected boolean modeInputOnly() {
    //     return this.isFunctionParam();
    // }

    @Override
    public boolean isReturnParam() {
        return Objects.equals(this.getPosition(), 0) && StringUtil.equalsIgnoreCase(this.getMode(), "OUT");
    }
    @Override
    public String getDefinition(boolean mode) {
        String definition = "";
        // DB2 的双向参数关键字是 INOUT（一个词），不是 IN OUT。
        // 编译型 SQL 标量函数支持 OUT/INOUT（需复合 BEGIN...END 体，见 ShellDb2Helper）；
        // 函数默认模式为 IN，省略 IN 关键字以保持原有 DDL，OUT/INOUT 必须输出关键字。
        boolean functionInputMode = this.isFunctionParam() && StringUtil.equalsIgnoreCase(this.getMode(), "IN");
        if (StringUtil.isNotBlank(this.getMode()) && !functionInputMode) {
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
     * 获取类型Definition。
     *
     * @return 处理结果。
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
     * 设置数据库客户端
     *
     * @param dbClient 数据库客户端
     */
    public void setDbClient(ShellDb2Client dbClient) {
        this.bindDbClient(dbClient);
    }
}
