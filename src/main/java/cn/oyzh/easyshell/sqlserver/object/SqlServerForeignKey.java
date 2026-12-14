package cn.oyzh.easyshell.sqlserver.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.easyshell.db.base.ShellDBForeignKeyBase;
import cn.oyzh.fx.db.DBDialect;

/**
 * SqlServer 外键。
 *
 * <p>公共属性、原始快照与变更判断由 {@link DBForeignKey} 统一维护。</p>
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class SqlServerForeignKey extends ShellDBForeignKeyBase implements DBForeignKey, ObjectCopier<SqlServerForeignKey> {

    /**
     * 构造外键
     */
    public SqlServerForeignKey() {
        super(DBDialect.SQLSERVER);
    }

    /**
     * 构造外键
     *
     * @param name 名称
     */
    public SqlServerForeignKey(String name) {
        this();
        this.setName(name);
    }

    @Override
    public void copy(SqlServerForeignKey foreignKey) {
        this.copyForeignKey(foreignKey);
    }

    /**
     * 显式记录的引用模式。
     *
     * <p>SQL Server 是「库+模式」方言，外键设计页“引用库/模式”列承载的是引用表所属模式，
     * 引用表下拉与引用字段下拉都按该模式查询。新增外键时该列在设计页可能尚未落值，
     * 因此必须能区分「用户显式选择的模式」与「按当前表模式回退出的值」，避免回退值污染原始快照。</p>
     *
     * @return 显式引用模式，未显式设置时返回 null
     */
    public String explicitReferencedSchema() {
        return super.getReferencedDatabase();
    }

    @Override
    public String getReferencedDatabase() {
        // 旧实现：super.getReferencedDatabase() == null ? this.getSchema() : super.getReferencedDatabase();
        // 【已取代】仅回退到外键自身 schema，新增外键时 schema 也为空，导致下拉落到系统默认模式。
        String schema = this.explicitReferencedSchema();
        if (StringUtil.isNotBlank(schema)) {
            return schema;
        }
        // SQL Server 的 getDbName() 是库名而非模式名，不能当引用模式回退；
        // 当前表所在模式由 initDesignForeignKey 补写到 schema，这里只回退到 schema 即可。
        return this.getSchema();
    }
}
