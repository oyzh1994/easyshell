package cn.oyzh.easyshell.mariadb.object;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.easyshell.db.base.ShellDBCheckBase;

/**
 * MariaDB 检查约束。
 *
 * <p>公共属性、原始快照与变更判断由 {@link DBCheck} 统一维护。</p>
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class MariadbCheck extends ShellDBCheckBase implements DBCheck, ObjectCopier<MariadbCheck> {

    /**
     * 构造检查约束
     */
    public MariadbCheck() {
        super(DBDialect.MARIADB);

    }

    /**
     * 构造检查约束
     *
     * @param name 名称
     */
    public MariadbCheck(String name) {
        this();
        this.setName(name);
    }

    @Override
    public void copy(MariadbCheck check) {
        this.copyCheck(check);
    }
}
