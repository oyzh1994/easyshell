package cn.oyzh.easyshell.db2.check;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.DBCheck;
import cn.oyzh.fx.db.object.DBObject;

/**
 * Db2 检查约束。
 *
 * <p>公共属性、原始快照与变更判断由 {@link DBCheck} 统一维护。</p>
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class Db2Check extends DBObject implements DBCheck, ObjectCopier<Db2Check> {

    /**
     * 构造检查约束
     */
    public Db2Check() {

    }

    /**
     * 构造检查约束
     *
     * @param name 名称
     */
    public Db2Check(String name) {
        this.setName(name);
    }

    @Override
    public void copy(Db2Check check) {
        this.copyCheck(check);
    }
}
