package cn.oyzh.easyshell.kingbase.object;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.easyshell.db.base.ShellDBCheckBase;

/**
 * Kingbase 检查约束。
 *
 * <p>公共属性、原始快照与变更判断由 {@link DBCheck} 统一维护。</p>
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class KingbaseCheck extends ShellDBCheckBase implements DBCheck, ObjectCopier<KingbaseCheck> {

    /**
     * 构造检查约束
     */
    public KingbaseCheck() {
        super(DBDialect.KINGBASE);

    }

    /**
     * 构造检查约束
     *
     * @param name 名称
     */
    public KingbaseCheck(String name) {
        this();
        this.setName(name);
    }

    @Override
    public void copy(KingbaseCheck check) {
        this.copyCheck(check);
    }
}
