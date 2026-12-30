package cn.oyzh.easyshell.iris.object;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.base.ShellDBRoutineParamBase;
import cn.oyzh.easyshell.iris.ShellIrisClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.Locale;
import java.util.Objects;

/**
 * Iris 存储程序参数
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class IrisRoutineParam extends ShellDBRoutineParamBase {

    public IrisRoutineParam() {
        super(DBDialect.IRIS);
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
        return Objects.equals(this.getPosition(), 0) || StringUtil.equals(this.getName(), "_isc_sp_ret_val");
    }

    @Override
    public String getDefinition(boolean mode) {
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
            definition.append(DBUtil.wrap(this.getName(), DBDialect.IRIS)).append(" ");
        }
        definition.append(this.getType());
        return definition.toString();
    }

    /**
     * 设置数据库客户端
     *
     * @param dbClient 数据库客户端
     */
    public void setDbClient(ShellIrisClient dbClient) {
        this.bindDbClient(dbClient);
    }
}
