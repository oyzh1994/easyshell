package cn.oyzh.easyshell.data.firebird.file;

import cn.oyzh.common.date.DateUtil;
import cn.oyzh.easyshell.firebird.object.FirebirdColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.firebird.object.FirebirdRecord;
import cn.oyzh.easyshell.util.firebird.ShellFirebirdDataUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.data.dto.DBDataImportConfig;
import cn.oyzh.fx.db.util.DBUtil;

import java.text.ParseException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Firebird数据导入助手
 *
 * @author oyzh
 * @since 2026-12-29
 */
public class ShellFirebirdDataImportHelper {
    /**
     * 私有构造，禁止实例化
     */
    private ShellFirebirdDataImportHelper() {
    }

    /**
     * 参数化
     *
     * @param column 字段
     * @param value  值
     * @param config 导入配置
     * @return 参数化后的值
     * @throws ParseException 解析异常
     */
    public static Object parameterized(FirebirdColumn column, Object value, DBDataImportConfig config) throws ParseException {
        if (value == null) {
            return null;
        }
        if (value.toString().isEmpty() && !column.supportString() && !column.supportText()) {
            return null;
        }
        if (column.isDateType()) {
            if (value instanceof CharSequence date) {
                Date date1 = DateUtil.parse(date, config.getDateFormat());
                return DateUtil.format(date1, "yyyy-MM-dd HH:mm:ss");
            }
        }
        if (column.supportTimestamp()) {
            if (value instanceof CharSequence date) {
                LocalDateTime date1 = DateUtil.parseLocalDateTime(date, config.getDateFormat());
                return DateUtil.format(date1, "yyyy-MM-dd HH:mm:ss");
            }
            if (value instanceof Date date) {
                return DateUtil.format(date, "yyyy-MM-dd HH:mm:ss");
            }
        }
        if (column.supportString()) {
            // 导出端 JSON/CSV/TXT 均写入原始文本，这里再转义会把 \n、\" 等字面量写进库。
            return value.toString();
        }
        return value;
    }

    /**
     * 转换为插入sql
     *
     * @param columns 字段列表
     * @param records 记录
     * @param config  配置
     * @return 插入sql
     * @throws Exception 异常
     */
    public static List<String> toInsertSql(DBColumns<FirebirdColumn> columns, List<FirebirdRecord> records, DBDataImportConfig config) throws Exception {
        List<String> insertSql = new ArrayList<>();
        for (FirebirdRecord record : records) {
            StringBuilder sql = new StringBuilder("INSERT INTO ");
            sql.append(DBUtil.wrap(columns.tableName(), DBDialect.FIREBIRD));
            sql.append("(");
            for (FirebirdColumn column : columns) {
                if (column.isGenerated()) {
                    continue;
                }
                sql.append(DBUtil.wrap(column.getName(), DBDialect.FIREBIRD)).append(", ");
            }
            sql.deleteCharAt(sql.length() - 2);
            sql.append(") VALUES (");
            for (FirebirdColumn column : columns) {
                if (column.isGenerated()) {
                    continue;
                }
                Object val = record.getValue(column.getName());
                String complexLiteral = ShellFirebirdDataUtil.complexLiteral(column, val);
                if (complexLiteral != null) {
                    sql.append(complexLiteral).append(", ");
                    continue;
                }
                if (!(val instanceof CharSequence text && text.isEmpty()
                        && (column.supportString() || column.supportText()))) {
                    val = DBUtil.unwrapData(val, DBDialect.FIREBIRD);
                }
                val = parameterized(column, val, config);
                sql.append(DBUtil.wrapData(val, DBDialect.FIREBIRD)).append(", ");
            }
            sql.deleteCharAt(sql.length() - 2);
            sql.append(")");
            insertSql.add(sql.toString());
        }
        return insertSql;
    }
}
