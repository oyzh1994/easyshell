package cn.oyzh.easyshell.sqlite.object;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.sqlite.generator.SQLiteGeneratorUtil;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.easyshell.db.base.ShellDBCheckBase;

/**
 * SQLite 表检查约束。
 *
 * <p>公共属性、原始快照与变更判断由 {@link DBCheck} 统一维护。</p>
 *
 * @since 2026-11-03
 *
 * @author oyzh
 */
public class SQLiteCheck extends ShellDBCheckBase implements DBCheck, ObjectCopier<SQLiteCheck> {

    @Override
    protected boolean designMarkChanged() {
        return true;
    }

    /**
     * 构造检查约束
     */
    public SQLiteCheck() {
        super(DBDialect.SQLITE);
    }

    /**
     * 构造检查约束
     *
     * @param name 名称
     */
    public SQLiteCheck(String name) {
        this();
        this.setName(name);
    }

    @Override
    public void copy(SQLiteCheck check) {
        this.copyCheck(check);
    }

    /**
     * 生成约束定义 SQL。
     *
     * @return 约束定义 SQL
     */
    public String toConstraintSql() {
        String sql = "CHECK (" + StringUtil.blankToDefault(this.getClause(), "").trim() + ")";
        return StringUtil.isBlank(this.getName()) ? sql
                : "CONSTRAINT " + SQLiteGeneratorUtil.quote(this.getName()) + " " + sql;
    }
}
