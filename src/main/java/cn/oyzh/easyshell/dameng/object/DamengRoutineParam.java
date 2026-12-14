package cn.oyzh.easyshell.dameng.object;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.base.ShellDBRoutineParamBase;
import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.Locale;
import java.util.Objects;

/**
 * Dameng 存储程序参数
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class DamengRoutineParam extends ShellDBRoutineParamBase {

    public DamengRoutineParam() {
        super(DBDialect.DAMENG);
    }

    @Override
    public boolean isReturnParam() {
        // 达梦 PIPELINED 函数的返回值在 ALL_ARGUMENTS 中不一定叫 V_RET，
        // 统一按 Oracle 兼容语义识别：position=0 且 OUT 即为函数返回值。
        return Objects.equals(this.getPosition(), 0) && StringUtil.equalsIgnoreCase(this.getMode(), "OUT");
    }

    @Override
    public String getDefinition(boolean mode) {
        String definition = "";
        if (StringUtil.isNotBlank(this.getName())) {
            definition += DBUtil.wrap(this.getName(), DBDialect.DAMENG);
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
        definition += " " + this.getType();
        definition += " (";
        if (DBColumnFieldManager.supportSize(DBDialect.DAMENG, this.getType()) && this.getSize() != null) {
            definition += this.getSize();
            if (DBColumnFieldManager.supportDigits(DBDialect.DAMENG, this.getType()) && this.getDigits() != null) {
                definition += "," + this.getDigits();
            }
        }
        if (DBColumnFieldManager.supportValue(DBDialect.DAMENG, this.getType()) && this.getValue() != null) {
            definition += this.getValue();
        }
        definition += ")";
        definition = definition.replaceFirst("\\(\\)", "");
        return definition;
    }

    /**
     * 设置数据库客户端
     *
     * @param dbClient 数据库客户端
     */
    public void setDbClient(ShellDamengClient dbClient) {
        this.bindDbClient(dbClient);
    }
}
