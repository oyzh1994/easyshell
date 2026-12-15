package cn.oyzh.easyshell.sqlite.generator.record;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.sqlite.generator.SQLiteGeneratorUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBSqlGenerator;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * SQLite 记录 SQL 生成器。
 *
 * @author oyzh
 * @since 2026-11-03
 */
public class SQLiteRecordSqlGenerator extends DBSqlGenerator {

    /**
     * 构造SQLiteRecordSqlGenerator实例
     */
    public SQLiteRecordSqlGenerator() {
        super(DBDialect.SQLITE);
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
        SQLiteGeneratorUtil.requireName(tableName);
        if (CollectionUtil.isEmpty(columns)) {
            throw new IllegalArgumentException("Insert columns are empty");
        }
        List<String> names = new ArrayList<>();
        List<String> data = new ArrayList<>();
        for (String column : columns) {
            names.add(SQLiteGeneratorUtil.quote(column));
            data.add(SQLiteGeneratorUtil.literal(values == null ? null : values.get(column)));
        }
        return "INSERT INTO " + SQLiteGeneratorUtil.quote(tableName) + " (" + String.join(", ", names)
                + ") VALUES (" + String.join(", ", data) + ");";
    }
}
