package cn.oyzh.easyshell.cockroachdb.object;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.base.ShellDBRoutineParamBase;
import cn.oyzh.easyshell.cockroachdb.ShellCockroachDBClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.Locale;
import java.util.Objects;

/**
 * CockroachDB 存储程序参数
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class CockroachDBRoutineParam extends ShellDBRoutineParamBase {

    public CockroachDBRoutineParam() {
        super(DBDialect.COCKROACHDB);
    }

    @Override
    public String normalizeType(String type) {
        return StringUtil.toUpperCase(StringUtil.trim(type));
    }

    @Override
    public String normalizeMode(String mode) {
        return StringUtil.replace(StringUtil.toUpperCase(StringUtil.trim(mode)), "IN OUT", "INOUT");
    }

    @Override
    public boolean isReturnParam() {
        return StringUtil.equals(this.getName(), "V_RET") && StringUtil.equalsIgnoreCase(this.getMode(), "OUT") && Objects.equals(this.getPosition(), 0);
    }

    @Override
    public String getDefinition(boolean mode) {
        // CockroachDB 语法：模式在名称之前，且函数/过程参数类型不允许长度与小数位
        StringBuilder definition = new StringBuilder();
        if (StringUtil.isNotBlank(this.getMode())) {
            if (StringUtil.containsIgnoreCase(this.getMode(), "IN") && StringUtil.containsIgnoreCase(this.getMode(), "OUT")) {
                definition.append("INOUT ");
            } else if (StringUtil.containsIgnoreCase(this.getMode(), "IN")) {
                definition.append("IN ");
            } else if (StringUtil.containsIgnoreCase(this.getMode(), "OUT")) {
                definition.append("OUT ");
            }
        }
        if (StringUtil.isNotBlank(this.getName())) {
            definition.append(DBUtil.wrap(this.getName(), DBDialect.COCKROACHDB)).append(" ");
        }
        definition.append(this.getType());
        return definition.toString();
    }

    /**
     * 设置数据库客户端
     *
     * @param dbClient 数据库客户端
     */
    public void setDbClient(ShellCockroachDBClient dbClient) {
        this.bindDbClient(dbClient);
    }
}
