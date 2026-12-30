package cn.oyzh.easyshell.hsqldb.generator.record;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.hsqldb.object.HsqldbColumn;
import cn.oyzh.easyshell.hsqldb.generator.HsqldbGeneratorUtil;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Hsqldb 记录 SQL 生成器。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public final class HsqldbRecordSqlGenerator {

    /**
     * 构造HsqldbRecordSqlGenerator实例
     */
    private HsqldbRecordSqlGenerator() {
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
        HsqldbGeneratorUtil.requireName(tableName);
        if (CollectionUtil.isEmpty(columns)) {
            throw new IllegalArgumentException("Insert columns are empty");
        }
        List<String> names = new ArrayList<>();
        List<String> data = new ArrayList<>();
        for (String column : columns) {
            names.add(HsqldbGeneratorUtil.quote(column));
            data.add(HsqldbGeneratorUtil.literal(values == null ? null : values.get(column)));
        }
        return "INSERT INTO " + HsqldbGeneratorUtil.quote(tableName) + " (" + String.join(", ", names)
                + ") VALUES (" + String.join(", ", data) + ");";
    }

    /**
     * 按字段类型生成 INSERT，UUID 等类型直接使用 HSQLDB 可隐式转换的字符串字面量。
     *
     * @param tableName 表名称
     * @param columns 参数
     * @param values 值列表
     */
    public static String insertWithTypes(String tableName, List<HsqldbColumn> columns, Map<String, Object> values) {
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
                                         List<HsqldbColumn> columns, Map<String, Object> values) {
        HsqldbGeneratorUtil.requireName(tableName);
        if (CollectionUtil.isEmpty(columns)) {
            throw new IllegalArgumentException("Insert columns are empty");
        }
        List<String> names = new ArrayList<>();
        List<String> data = new ArrayList<>();
        for (HsqldbColumn column : columns) {
            names.add(HsqldbGeneratorUtil.quote(column.getName()));
            Object value = values == null ? null : values.get(column.getName());
            data.add(literal(column, value));
        }
        return "INSERT INTO " + HsqldbGeneratorUtil.qualified(schema, tableName)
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
    private static String literal(HsqldbColumn column, Object value) {
        if (value == null) {
            return "NULL";
        }
        return HsqldbGeneratorUtil.literal(value);
    }
}
