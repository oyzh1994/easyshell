package cn.oyzh.easyshell.derby.object;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.base.ShellDBRoutineParamBase;
import cn.oyzh.easyshell.derby.ShellDerbyClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.Locale;
import java.util.Objects;

/**
 * Derby 存储例程参数。
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class DerbyRoutineParam extends ShellDBRoutineParamBase {

    public DerbyRoutineParam() {
        super(DBDialect.DERBY);
    }

    @Override
    public boolean isReturnParam() {
        return Objects.equals(this.getPosition(), 0) && StringUtil.equalsIgnoreCase(this.getMode(), "OUT");
    }

    @Override
    public String getDefinition(boolean mode) {
        StringBuilder definition = new StringBuilder();
        if (mode && StringUtil.isNotBlank(this.getMode())) {
            definition.append(this.getMode().trim().toUpperCase(Locale.ROOT)).append(' ');
        }
        if (StringUtil.isNotBlank(this.getName())) {
            definition.append(DBUtil.wrap(this.getName(), DBDialect.DERBY)).append(' ');
        }
        definition.append(this.getTypeDefinition());
        return definition.toString();
    }

    @Override
    public String getTypeDefinition() {
        if (StringUtil.isBlank(this.getType())) {
            return "";
        }
        StringBuilder definition = new StringBuilder(this.getType().trim());
        boolean supportSize = DBColumnFieldManager.supportSize(DBDialect.DERBY, this.getType());
        Integer size = this.getSize();
        if (size == null && supportSize) {
            size = 255;
        }
        if (size != null && supportSize) {
            definition.append('(').append(size);
            if (DBColumnFieldManager.supportDigits(DBDialect.DERBY, this.getType()) && this.getDigits() != null) {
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
    public void setDbClient(ShellDerbyClient dbClient) {
        this.bindDbClient(dbClient);
    }
}
