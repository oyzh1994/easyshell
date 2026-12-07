package cn.oyzh.easyshell.postgresql.type;

import cn.oyzh.fx.db.type.DBTypeDefinitionBase;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.type.DBTypeDefinition;

/**
 * PostgreSQL用户自定义类型定义
 *
 * <p>公共字段与状态维护逻辑已提升至 {@link DBTypeDefinition}，
 * 此类仅保留 PostgreSQL 的对象类型常量。</p>
 *
 * @author oyzh
 * @since 2026-11-20
 */
public class PostgresqlTypeDefinition extends DBTypeDefinitionBase implements DBTypeDefinition {

    /**
     * 构造类型定义实例
     */
    public PostgresqlTypeDefinition() {
        super(DBDialect.POSTGRESQL);
    }

    public static final String OBJECT_TYPE_ENUM = "ENUM";

    public static final String OBJECT_TYPE_DOMAIN = "DOMAIN";

    public static final String OBJECT_TYPE_COMPOSITE = "COMPOSITE";

    public static final String OBJECT_TYPE_RANGE = "RANGE";
}
