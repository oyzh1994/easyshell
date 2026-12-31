package cn.oyzh.easyshell.cratedb.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.cratedb.generator.CrateDBDdlUtil;
import cn.oyzh.easyshell.db.ShellDBIndexControlHelper;
import cn.oyzh.easyshell.db.base.ShellDBIndexBase;
import cn.oyzh.easyshell.fx.db.table.ShellDBIndexFieldTextFiled;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.index.DBIndex;

import java.util.List;

/**
 * CrateDB 索引。
 * <p>
 * CrateDB 索引（PLAIN / FULLTEXT）只以内联子句保存在建表语句中：
 * {@code INDEX "name" USING FULLTEXT ("col") [WITH (analyzer = 'standard')]}，
 * 索引源列只支持无长度限制的字符串列（TEXT 或无长度 VARCHAR），
 * 不支持 UNIQUE 约束索引、部分索引（WHERE）、索引注释，也不支持独立的 CREATE/DROP INDEX。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class CrateDBIndex extends ShellDBIndexBase implements DBIndex, ObjectCopier<CrateDBIndex> {

    /**
     * 构造 CrateDBIndex 实例
     */
    public CrateDBIndex() {
        super(DBDialect.CRATEDB);
        this.setType(DBIndex.TYPE_NORMAL);
    }

    /**
     * 构造 CrateDBIndex 实例
     *
     * @param name 名称
     */
    public CrateDBIndex(String name) {
        this();
        this.setName(name);
    }

    @Override
    protected boolean designMarkChanged() {
        return true;
    }

    @Override
    public ShellDBIndexFieldTextFiled getColumnControl() {
        List<DBColumn> columns = CrateDBDdlUtil.indexableColumns(this.columnList(), this.getColumns());
        return ShellDBIndexControlHelper.columnControl(this, columns);
    }

    /**
     * 获取 WITH 子句（如 {@code WITH (analyzer = 'standard')}）
     *
     * @return WITH 子句
     */
    public String getWithClause() {
        return this.getDataString("withClause");
    }

    /**
     * 设置 WITH 子句
     *
     * @param withClause WITH 子句
     */
    public void setWithClause(String withClause) {
        this.putData("withClause", withClause);
    }

    @Override
    public boolean supportIndexWhere() {
        return false;
    }

    @Override
    public boolean isInvalid() {
        return StringUtil.isBlank(this.getName()) || CollectionUtil.isEmpty(this.getColumns());
    }

    @Override
    public void copy(CrateDBIndex index) {
        if (index != null) {
            this.copyIndex(index);
            this.setWithClause(index.getWithClause());
        }
    }
}
