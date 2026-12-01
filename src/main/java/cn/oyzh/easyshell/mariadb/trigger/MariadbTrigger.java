package cn.oyzh.easyshell.mariadb.trigger;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.DBTrigger;
import cn.oyzh.fx.db.object.DBObject;

/**
 * MariaDB 触发器。
 *
 * <p>公共属性、原始快照与变更判断由 {@link DBTrigger} 统一维护。</p>
 *
 * @author oyzh
 * @since 2026-10-09
 */
public class MariadbTrigger extends DBObject implements DBTrigger, ObjectCopier<MariadbTrigger> {

    /**
     * 构造触发器
     */
    public MariadbTrigger() {
    }

    /**
     * 构造触发器
     *
     * @param name 名称
     */
    public MariadbTrigger(String name) {
        this.setName(name);
    }

    @Override
    public void copy(MariadbTrigger trigger) {
        this.copyTrigger(trigger);
    }
}
