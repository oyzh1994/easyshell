package cn.oyzh.easyshell.derby.generator.record;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.derby.object.DerbyColumn;
import cn.oyzh.easyshell.derby.generator.DerbyGeneratorUtil;
import cn.oyzh.easyshell.util.derby.ShellDerbyColumnUtil;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Derby 记录 SQL 生成器。
 *
 * @author oyzh
 * @since 2026-11-29
 */
public final class DerbyRecordSqlGenerator {

    /**
     * 构造DerbyRecordSqlGenerator实例
     */
    private DerbyRecordSqlGenerator() {
    }

    /**
     * 插入
     *
     * @param tableName 表名称
     * @param columns 参数
     * @param values 值列表
     * @return 结果字符串
     */
    public static String insert(String tableName, Collection<String> columns, Map<String, Object> values) {
        DerbyGeneratorUtil.requireName(tableName);
        if (CollectionUtil.isEmpty(columns)) {
            throw new IllegalArgumentException("Insert columns are empty");
        }
        List<String> names = new ArrayList<>();
        List<String> data = new ArrayList<>();
        for (String column : columns) {
            names.add(DerbyGeneratorUtil.quote(column));
            data.add(DerbyGeneratorUtil.literal(values == null ? null : values.get(column)));
        }
        return "INSERT INTO " + DerbyGeneratorUtil.quote(tableName) + " (" + String.join(", ", names)
                + ") VALUES (" + String.join(", ", data) + ");";
    }

    /**
     * 按字段类型生成 INSERT，正确处理 JSON、UUID 等 Derby 专用字面量。
     *
     * @param tableName 表名称
     * @param columns 参数
     * @param values 值列表
     */
    public static String insertWithTypes(String tableName, List<DerbyColumn> columns, Map<String, Object> values) {
        return insertWithTypes(null, tableName, columns, values);
    }

    /**
     * 按字段类型生成指定模式中的 INSERT。
     *
     * @param schema    模式名称
     * @param tableName 表名称
     * @param columns   字段
     * @param values    数据
     * @return INSERT 语句
     */
    public static String insertWithTypes(String schema, String tableName,
                                         List<DerbyColumn> columns, Map<String, Object> values) {
        DerbyGeneratorUtil.requireName(tableName);
        if (CollectionUtil.isEmpty(columns)) {
            throw new IllegalArgumentException("Insert columns are empty");
        }
        List<String> names = new ArrayList<>();
        List<String> data = new ArrayList<>();
        for (DerbyColumn column : columns) {
            names.add(DerbyGeneratorUtil.quote(column.getName()));
            Object value = values == null ? null : values.get(column.getName());
            data.add(literal(column, value));
        }
        return "INSERT INTO " + DerbyGeneratorUtil.qualified(schema, tableName)
                + " (" + String.join(", ", names)
                + ") VALUES (" + String.join(", ", data) + ");";
    }

    /**
     * 获取literal
     *
     * @param column 列
     * @param value 值
     * @return 结果字符串
     */
    private static String literal(DerbyColumn column, Object value) {
        if (value == null) {
            return "NULL";
        }
        if (ShellDerbyColumnUtil.isJsonType(column.getType())) {
            if (String.valueOf(value).isBlank()) {
                return "NULL";
            }
            return "JSON " + DerbyGeneratorUtil.literal(String.valueOf(value));
        }
        String type = ShellDerbyColumnUtil.normalizeType(column.getType());
        if ("UUID".equals(type)) {
            return "UUID " + DerbyGeneratorUtil.literal(String.valueOf(value));
        }
        // Derby 的 BLOB 不能直接接收位串字面量，需要显式 CAST
        if (("BLOB".equals(type) || "BINARY LARGE OBJECT".equals(type)) && value instanceof byte[] bytes) {
            return "CAST(" + DerbyGeneratorUtil.literal(bytes) + " AS BLOB)";
        }
        return DerbyGeneratorUtil.literal(value);
    }
}
