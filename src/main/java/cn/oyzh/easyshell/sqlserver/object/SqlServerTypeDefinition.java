package cn.oyzh.easyshell.sqlserver.object;

import cn.oyzh.fx.db.type.DBTypeBase;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.type.DBType;

/**
 * SqlServer用户自定义类型定义
 *
 * <p>公共字段与状态维护逻辑已提升至 {@link DBType}，
 * 此类仅保留 SqlServer 的对象类型常量。</p>
 *
 * @author oyzh
 * @since 2026-11-20
 */
public class SqlServerTypeDefinition extends DBTypeBase implements DBType {

    /**
     * 构造类型定义实例
     */
    public SqlServerTypeDefinition() {
        super(DBDialect.SQLSERVER);
    }

    public static final String OBJECT_TYPE_ALIAS = "ALIAS";

    public static final String OBJECT_TYPE_TABLE = "TABLE";
}
