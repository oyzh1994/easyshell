package cn.oyzh.easyshell.cockroachdb.object;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.easyshell.db.base.ShellDBCheckBase;

/**
 * CockroachDB 检查约束。
 *
 * <p>公共属性、原始快照与变更判断由 {@link DBCheck} 统一维护。</p>
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class CockroachDBCheck extends ShellDBCheckBase implements DBCheck, ObjectCopier<CockroachDBCheck> {

    /**
     * 构造检查约束
     */
    public CockroachDBCheck() {
        super(DBDialect.COCKROACHDB);

    }

    /**
     * 构造检查约束
     *
     * @param name 名称
     */
    public CockroachDBCheck(String name) {
        this();
        this.setName(name);
    }

    @Override
    public void copy(CockroachDBCheck check) {
        this.copyCheck(check);
    }
}
