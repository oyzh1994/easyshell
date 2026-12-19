package cn.oyzh.easyshell.access.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.base.ShellDBColumnBase;
import cn.oyzh.easyshell.util.access.ShellAccessColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;

import java.util.ArrayList;
import java.util.List;

/**
 * Microsoft Access 字段。
 * <p>
 * 类型沿用 Access/Jet 的标准类型名（COUNTER/LONG/TEXT/MEMO/DATETIME 等），
 * 自增强制绑定在主键上（COUNTER PRIMARY KEY），因此自增能力由模型显式放开。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class AccessColumn extends ShellDBColumnBase implements DBColumn, ObjectCopier<AccessColumn> {

    /**
     * 构造 Access 字段
     */
    public AccessColumn() {
        super(DBDialect.ACCESS);
    }

    /**
     * 构造 Access 字段
     *
     * @param name 字段名称
     */
    public AccessColumn(String name) {
        this();
        this.setName(name);
    }

    @Override
    protected boolean designMarkChanged() {
        return true;
    }

    @Override
    protected String defaultColumnType() {
        return "TEXT";
    }

    @Override
    protected boolean autoSuggestSize() {
        return true;
    }

    @Override
    public boolean supportAutoIncrement() {
        if (this.isGenerated()) {
            return false;
        }
        String type = this.getType() == null ? "" : this.getType().trim().toUpperCase();
        return type.isEmpty() || type.equals("COUNTER") || type.equals("LONG")
                || type.equals("INTEGER") || type.equals("INT") || type.equals("BIGINT");
    }

    @Override
    public boolean supportDefaultValue() {
        if (this.isGenerated()) {
            return false;
        }
        String type = this.getType() == null ? "" : this.getType().trim().toUpperCase();
        if (type.contains("COUNTER")) {
            return false;
        }
        return super.supportDefaultValue();
    }

    @Override
    public boolean supportText() {
        String type = this.getType() == null ? "" : this.getType().trim().toUpperCase();
        if (type.equals("BINARY") || type.equals("VARBINARY") || type.equals("OLE")
                || type.equals("BLOB") || type.equals("LONGVARBINARY")) {
            return false;
        }
        // COUNTER 是整数自增主键，不是文本；MEMO 属于长文本
        return super.supportText() || type.equals("MEMO");
    }

    @Override
    public boolean supportString() {
        String type = this.getType() == null ? "" : this.getType().trim().toUpperCase();
        if (type.equals("BINARY") || type.equals("VARBINARY") || type.equals("OLE")
                || type.equals("BLOB") || type.equals("LONGVARBINARY")) {
            return false;
        }
        // COUNTER 是整数自增主键，不是字符串；MEMO 属于长文本
        return super.supportString() || type.equals("MEMO");
    }

    @Override
    public boolean supportSize() {
        String type = this.getType() == null ? "" : this.getType().trim().toUpperCase();
        if (type.equals("TEXT") || type.equals("VARCHAR") || type.equals("NVARCHAR")
                || type.equals("CHAR") || type.equals("NCHAR") || type.equals("BINARY")
                || type.equals("VARBINARY")) {
            return true;
        }
        return super.supportSize();
    }

    @Override
    public void copy(AccessColumn column) {
        if (column != null) {
            this.copyColumn(column);
            this.setType(ShellAccessColumnUtil.normalizeType(column.getType()));
            if (column.getSize() == null) {
                Integer size = ShellAccessColumnUtil.parseSize(column.getType());
                if (size != null) {
                    this.setSize(size);
                }
            }
        }
    }

    /**
     * 设置字段列表
     *
     * @param columns 字段列表
     * @return 字段集合
     */
    public static DBColumns<AccessColumn> toColumns(List<AccessColumn> columns) {
        return columns == null ? null : new DBColumns<>(new ArrayList<>(columns));
    }

    /**
     * 判断类型是否可带长度
     *
     * @param type 类型名
     * @return 结果
     */
    public static boolean isSizedType(String type) {
        String value = StringUtil.blankToDefault(type, "").trim().toUpperCase();
        return value.equals("TEXT") || value.equals("VARCHAR") || value.equals("NVARCHAR")
                || value.equals("CHAR") || value.equals("NCHAR") || value.equals("BINARY")
                || value.equals("VARBINARY");
    }
}
