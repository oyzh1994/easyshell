package cn.oyzh.easyshell.hive.object;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.index.DBIndexBase;

/**
 * Hive 索引占位模型。
 * <p>
 * Hive 不提供命名二级索引（仅表级 BITMAP/索引表等有限能力），对象树不展示索引分组；
 * 该模型仅满足公共模板创建节点的兜底需要。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class HiveIndex extends DBIndexBase {

    /**
     * 构造 Hive 索引占位模型
     */
    public HiveIndex() {
        super(DBDialect.HIVE);
    }
}
