package cn.oyzh.easyshell.phoenix.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.phoenix.generator.PhoenixDdlUtil;
import cn.oyzh.easyshell.db.ShellDBIndexControlHelper;
import cn.oyzh.easyshell.db.base.ShellDBIndexBase;
import cn.oyzh.easyshell.fx.db.table.ShellDBIndexFieldTextFiled;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.index.DBIndex;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Phoenix 索引。
 * <p>
 * Phoenix 索引是独立的 HBase 表，可以是 GLOBAL（默认）或 LOCAL，支持 INCLUDE 覆盖列、
 * ASYNC 异步构建以及部分索引 WHERE 条件。索引通过 {@code CREATE INDEX ... ON table (...)}
 * 与 {@code DROP INDEX name ON table} 独立维护，不内联在 CREATE TABLE 中。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class PhoenixIndex extends ShellDBIndexBase implements DBIndex, ObjectCopier<PhoenixIndex> {

    /**
     * 构造 PhoenixIndex 实例
     */
    public PhoenixIndex() {
        super(DBDialect.PHOENIX);
        this.setType(DBIndex.TYPE_NORMAL);
    }

    /**
     * 构造 PhoenixIndex 实例
     *
     * @param name 名称
     */
    public PhoenixIndex(String name) {
        this();
        this.setName(name);
    }

    @Override
    protected boolean designMarkChanged() {
        return true;
    }

    @Override
    public ShellDBIndexFieldTextFiled getColumnControl() {
        List<DBColumn> columns = PhoenixDdlUtil.indexableColumns(this.columnList(), this.getColumns());
        return ShellDBIndexControlHelper.columnControl(this, columns);
    }

    /**
     * 获取 INCLUDE 覆盖列
     *
     * @return 覆盖列列表
     */
    @SuppressWarnings("unchecked")
    public List<String> getIncludeColumns() {
        Object value = this.getData("includeColumns");
        return value instanceof List ? (List<String>) value : null;
    }

    /**
     * 设置 INCLUDE 覆盖列
     *
     * @param includeColumns 覆盖列列表
     */
    public void setIncludeColumns(List<String> includeColumns) {
        this.putData("includeColumns", includeColumns);
    }

    /**
     * 获取索引状态（a=active、b=building、d=disabled、x=unusable）
     *
     * @return 索引状态
     */
    public String getIndexState() {
        return this.getDataString("indexState");
    }

    /**
     * 设置索引状态
     *
     * @param indexState 索引状态
     */
    public void setIndexState(String indexState) {
        this.putData("indexState", indexState);
    }

    /**
     * 获取数据表名
     *
     * @return 数据表名
     */
    public String getDataTableName() {
        return this.getDataString("dataTableName");
    }

    /**
     * 设置数据表名
     *
     * @param dataTableName 数据表名
     */
    public void setDataTableName(String dataTableName) {
        this.putData("dataTableName", dataTableName);
    }

    /**
     * 获取是否 ASYNC 索引
     *
     * @return 结果
     */
    public boolean isAsync() {
        String method = this.getMethod();
        return method != null && method.toUpperCase(Locale.ROOT).contains("ASYNC");
    }

    @Override
    public boolean supportIndexWhere() {
        return true;
    }

    @Override
    public boolean isInvalid() {
        return StringUtil.isBlank(this.getName()) || CollectionUtil.isEmpty(this.getColumns());
    }

    @Override
    public void copy(PhoenixIndex index) {
        if (index != null) {
            this.copyIndex(index);
            List<String> includeColumns = index.getIncludeColumns();
            this.setIncludeColumns(includeColumns == null ? null : new ArrayList<>(includeColumns));
            this.setIndexState(index.getIndexState());
            this.setDataTableName(index.getDataTableName());
        }
    }
}
