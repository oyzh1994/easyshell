package cn.oyzh.easyshell.firebird.object;

import cn.oyzh.easyshell.db.base.ShellDBRoutineParamBase;
import cn.oyzh.easyshell.firebird.ShellFirebirdClient;
import cn.oyzh.easyshell.firebird.ShellFirebirdHelper;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.Locale;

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

    private boolean returnParam;

    @Override
    public boolean isReturnParam() {
        return this.returnParam;
    }

    /**
     * 设置是否为函数返回值参数
     *
     * @param returnParam 是否为函数返回值
     */
    public void setReturnParam(boolean returnParam) {
        this.returnParam = returnParam;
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
