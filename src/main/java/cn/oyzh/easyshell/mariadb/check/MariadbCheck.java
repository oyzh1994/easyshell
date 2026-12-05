package cn.oyzh.easyshell.mariadb.check;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.DBCheck;
import cn.oyzh.fx.db.object.DBObject;

/**
 * MariaDB 检查约束。
 *
 * <p>公共属性、原始快照与变更判断由 {@link DBCheck} 统一维护。</p>
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class MariadbCheck extends DBObject implements DBCheck, ObjectCopier<MariadbCheck> {

    /**
     * 构造检查约束
     */
    public MariadbCheck() {

    }

    /**
     * 构造检查约束
     *
     * @param name 名称
     */
    public MariadbCheck(String name) {
        this.setName(name);
    }

    @Override
    public void copy(MariadbCheck check) {
        this.copyCheck(check);
    }
}
