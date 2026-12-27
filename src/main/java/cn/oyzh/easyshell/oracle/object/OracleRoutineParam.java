package cn.oyzh.easyshell.oracle.object;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.base.ShellDBRoutineParamBase;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.Locale;
import java.util.Objects;

/**
 * Oracle 存储程序参数
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class OracleRoutineParam extends ShellDBRoutineParamBase {

    public OracleRoutineParam() {
        super(DBDialect.ORACLE);
    }

    @Override
    public boolean isReturnParam() {
        return Objects.equals(this.getPosition(), 0) && StringUtil.equalsIgnoreCase(this.getMode(), "OUT");
    }

    @Override
    public String getDefinition(boolean mode) {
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
     * 获取类型Definition。
     *
     * @return 处理结果。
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
     * BIGINT、JSON 在 DDL 文本中可执行，例程却会编译成 INVALID。</p>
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
            case "BIGINT" -> "NUMBER";
            case "JSON" -> "CLOB";
            default -> type;
        };
    }

    /**
     * 设置数据库客户端
     *
     * @param dbClient 数据库客户端
     */
    public void setDbClient(ShellOracleClient dbClient) {
        this.bindDbClient(dbClient);
    }
}
