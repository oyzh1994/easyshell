package cn.oyzh.easyshell.postgresql.object;
import java.util.Locale;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.easyshell.db.base.ShellDBIndexBase;
import cn.oyzh.fx.db.DBDialect;

/**
 * PostgreSQL索引
 *
 * <p>公共字段、字段列表与状态维护逻辑已提升至 {@link DBIndex}，
 * 此类仅保留 PostgreSQL 特有的类型/方式解析规则。</p>
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class PostgresqlIndex extends ShellDBIndexBase implements DBIndex, ObjectCopier<PostgresqlIndex> {

    /**
     * 构造PostgresqlIndex实例
     */
    public PostgresqlIndex() {
        super(DBDialect.POSTGRESQL);
    }

    /**
     * 根据索引类型与唯一性设置类型和方式
     *
     * @param type       索引类型
     * @param noneUnique 非唯一标识
     */
    public void type(String type, int noneUnique) {
        this.setUnique(noneUnique == 0);
        this.setType("NORMAL");
        this.setMethod(StringUtil.equalsAnyIgnoreCase(type, "HASH", "BTREE")
                ? type.toUpperCase(Locale.ROOT) : "BTREE");
    }

    @Override
    public boolean isInvalid() {
        // 设计页不展示索引类型，类型由方言固定，不参与必填校验
        return StringUtil.isBlank(this.getName()) || !this.hasColumns();
    }

    @Override
    public void copy(PostgresqlIndex index) {
        this.copyIndex(index);
    }
}
