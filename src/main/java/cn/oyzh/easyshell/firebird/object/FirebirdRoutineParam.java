package cn.oyzh.easyshell.firebird.object;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.base.ShellDBRoutineParamBase;
import cn.oyzh.easyshell.firebird.ShellFirebirdClient;
import cn.oyzh.easyshell.firebird.ShellFirebirdHelper;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.Locale;
import java.util.Objects;

/**
 * Firebird 存储程序参数
 *
 * @author oyzh
 * @since 2026-12-29
 */
public class FirebirdRoutineParam extends ShellDBRoutineParamBase {

    public FirebirdRoutineParam() {
        super(DBDialect.FIREBIRD);
    }

    @Override
    public boolean isReturnParam() {
        // 达梦 PIPELINED 函数的返回值在 ALL_ARGUMENTS 中不一定叫 V_RET，
        // 统一按 Oracle 兼容语义识别：position=0 且 OUT 即为函数返回值。
        return Objects.equals(this.getPosition(), 0) && StringUtil.equalsIgnoreCase(this.getMode(), "OUT");
    }

    @Override
    public String getDefinition(boolean mode) {
        String definition = DBUtil.wrap(this.getName(), DBDialect.FIREBIRD);
        return definition + " " + ShellFirebirdHelper.routineType(this);
    }
    /**
     * 设置数据库客户端
     *
     * @param dbClient 数据库客户端
     */
    public void setDbClient(ShellFirebirdClient dbClient) {
        this.bindDbClient(dbClient);
    }
}
