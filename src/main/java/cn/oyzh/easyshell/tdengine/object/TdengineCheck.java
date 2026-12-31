package cn.oyzh.easyshell.tdengine.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.base.ShellDBCheckBase;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.check.DBCheck;

/**
 * TDengine 检查约束模型（TDengine 不支持表级 CHECK 约束，保留模型以兼容设计页）。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class TdengineCheck extends ShellDBCheckBase implements DBCheck, ObjectCopier<TdengineCheck> {

    public TdengineCheck() {
        super(DBDialect.TDENGINE);
    }

    public TdengineCheck(String name) {
        this();
        this.setName(name);
    }

    @Override
    protected boolean designMarkChanged() {
        return false;
    }

    @Override
    public boolean isInvalid() {
        return StringUtil.isBlank(this.getName()) || StringUtil.isBlank(this.getClause());
    }

    @Override
    public void copy(TdengineCheck check) {
        if (check != null) {
            this.copyCheck(check);
        }
    }
}