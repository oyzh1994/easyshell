package cn.oyzh.easyshell.tdengine.generator;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.tdengine.object.TdengineColumn;
import cn.oyzh.easyshell.tdengine.object.TdengineIndex;
import cn.oyzh.easyshell.tdengine.object.TdengineTable;
import cn.oyzh.easyshell.util.tdengine.ShellTdengineColumnUtil;
import cn.oyzh.easyshell.util.tdengine.ShellTdengineDataUtil;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.index.DBIndex;

import java.util.ArrayList;
import java.util.List;

/**
 * TDengine DDL 工具。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public final class TdengineDdlUtil {

    private TdengineDdlUtil() {
    }

    /**
     * 引用标识符
     *
     * @param name 名称
     * @return 引用后的名称
     */
    public static String quote(String name) {
        if (name == null) {
            return null;
        }
        return "`" + name.replace("`", "``") + "`";
    }

    /**
     * 限定对象名
     *
     * @param database 数据库
     * @param name     对象名
     * @return 限定名
     */
    public static String qualified(String database, String name) {
        if (StringUtil.isBlank(database)) {
            return quote(name);
        }
        return quote(database) + "." + quote(name);
    }

    /**
     * 生成字面量
     *
     * @param value 值
     * @return 字面量
     */
    public static String literal(Object value) {
        return ShellTdengineDataUtil.literal(value);
    }

    /**
     * 去除 SQL 结尾分号
     *
     * @param sql SQL
     * @return 结果
     */
    public static String stripSemicolon(String sql) {
        if (sql == null) {
            return null;
        }
        String value = sql.trim();
        while (value.endsWith(";")) {
            value = value.substring(0, value.length() - 1).trim();
        }
        return value;
    }

    /**
     * 字段定义
     *
     * @param column 字段
     * @return 字段定义
     */
    public static String columnDefinition(DBColumn column) {
        String type = ShellTdengineColumnUtil.canonicalType(column.getType());
        Integer size = column.getSize();
        if (size == null) {
            size = ShellTdengineColumnUtil.parseSize(column.getType());
        }
        StringBuilder builder = new StringBuilder(quote(column.getName())).append(' ').append(type);
        if (size != null && supportsSize(type)) {
            builder.append('(').append(size).append(')');
        }
        // TDengine 首列为 TIMESTAMP 时隐式作为主键，同时该版本不接受 ts TIMESTAMP PRIMARY KEY 语法
        if (column.isPrimaryKey() && !"TIMESTAMP".equals(type)) {
            builder.append(" PRIMARY KEY");
        }
        return builder.toString();
    }

    /**
     * 类型是否带长度
     *
     * @param type 类型
     * @return 结果
     */
    public static boolean supportsSize(String type) {
        String value = ShellTdengineColumnUtil.normalizeType(type);
        return "VARCHAR".equals(value) || "NCHAR".equals(value) || "BINARY".equals(value)
                || "VARBINARY".equals(value) || "GEOMETRY".equals(value);
    }

    /**
     * 生成表/超级表定义
     *
     * @param tableName 表名
     * @param table     表对象
     * @param columns   字段列表
     * @return 定义
     */
    public static String tableDefinition(String tableName, TdengineTable table, List<? extends DBColumn> columns) {
        List<DBColumn> columnList = new ArrayList<>();
        List<DBColumn> tagList = new ArrayList<>();
        if (columns != null) {
            for (DBColumn column : columns) {
                if (column == null || column.isDeleted()) {
                    continue;
                }
                if (column instanceof TdengineColumn tdengineColumn && tdengineColumn.isTag()) {
                    tagList.add(column);
                } else {
                    columnList.add(column);
                }
            }
        }
        if (columnList.isEmpty()) {
            throw new IllegalArgumentException("TDengine table requires at least one column");
        }
        String firstType = ShellTdengineColumnUtil.normalizeType(columnList.getFirst().getType());
        if (!"TIMESTAMP".equals(firstType)) {
            throw new IllegalArgumentException("TDengine table first column must be TIMESTAMP");
        }
        boolean stable = table != null && table.isStable();
        if (!stable && !tagList.isEmpty()) {
            throw new IllegalArgumentException("TDengine tags are only supported by stable");
        }
        StringBuilder builder = new StringBuilder("CREATE ").append(stable ? "STABLE " : "TABLE ")
                .append(quote(tableName)).append(" (");
        List<String> definitions = new ArrayList<>();
        for (DBColumn column : columnList) {
            definitions.add(columnDefinition(column));
        }
        builder.append(String.join(", ", definitions)).append(')');
        if (stable) {
            if (tagList.isEmpty()) {
                throw new IllegalArgumentException("TDengine stable requires at least one tag column");
            }
            List<String> tags = new ArrayList<>();
            for (DBColumn tag : tagList) {
                tags.add(columnDefinition(tag));
            }
            builder.append(" TAGS (").append(String.join(", ", tags)).append(')');
        }
        String comment = table == null ? null : table.getComment();
        if (!StringUtil.isBlank(comment)) {
            builder.append(" COMMENT ").append(ShellTdengineDataUtil.literal(comment));
        }
        return builder.toString();
    }

    /**
     * 添加索引定义
     *
     * @param database  数据库
     * @param tableName 表名
     * @param index     索引
     * @return 定义
     */
    public static String addIndexDefinition(String database, String tableName, DBIndex index) {
        if (index == null || StringUtil.isBlank(index.getName()) || CollectionUtil.isEmpty(index.getColumns())) {
            return null;
        }
        String columnName = index.getColumns().getFirst().getColumnName();
        if (StringUtil.isBlank(columnName)) {
            return null;
        }
        return "CREATE INDEX " + quote(index.getName()) + " ON " + qualified(database, tableName)
                + " (" + quote(columnName) + ")";
    }

    /**
     * 删除索引定义
     *
     * @param database  数据库
     * @param tableName 表名
     * @param indexName 索引名
     * @return 定义
     */
    public static String dropIndexDefinition(String database, String tableName, String indexName) {
        if (StringUtil.isBlank(indexName)) {
            return null;
        }
        return "DROP INDEX " + qualified(database, indexName);
    }

    /**
     * 标签类型定义
     *
     * @param column 标签字段
     * @return 定义
     */
    public static String tagTypeDefinition(DBColumn column) {
        String type = ShellTdengineColumnUtil.canonicalType(column.getType());
        Integer size = column.getSize();
        if (size == null) {
            size = ShellTdengineColumnUtil.parseSize(column.getType());
        }
        if (size != null && supportsSize(type)) {
            return type + "(" + size + ")";
        }
        return type;
    }

    /**
     * 表注释定义
     *
     * @param database  数据库
     * @param tableName 表名
     * @param comment   注释
     * @return 定义
     */
    public static String commentDefinition(String database, String tableName, String comment) {
        return commentDefinition(database, tableName, false, comment);
    }

    /**
     * 表注释定义
     *
     * @param database  数据库
     * @param tableName 表名
     * @param stable    是否超级表
     * @param comment   注释
     * @return 定义
     */
    public static String commentDefinition(String database, String tableName, boolean stable, String comment) {
        String qualified = qualified(database, tableName);
        String action = stable ? "ALTER STABLE " : "ALTER TABLE ";
        if (StringUtil.isBlank(comment)) {
            return action + qualified + " COMMENT ''";
        }
        return action + qualified + " COMMENT " + ShellTdengineDataUtil.literal(comment);
    }

    /**
     * 表类型
     *
     * @param table 表对象
     * @param name  表名
     * @return 类型
     */
    public static TdengineIndex newIndex(String name, String columnName) {
        TdengineIndex index = new TdengineIndex(name);
        index.addColumn(columnName);
        return index;
    }
}
