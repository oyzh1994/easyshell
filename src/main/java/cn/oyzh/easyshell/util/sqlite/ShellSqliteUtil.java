package cn.oyzh.easyshell.util.sqlite;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.query.sqlite.ShellSQLiteExecuteResult;
import cn.oyzh.easyshell.sqlite.object.SQLiteColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.sqlite.object.SQLiteRecord;
import cn.oyzh.easyshell.sqlite.object.SQLiteRecordPrimaryKey;
import cn.oyzh.easyshell.sqlite.ShellSqliteConnConfig;
import cn.oyzh.easyshell.sqlite.ShellSqliteHelper;
import cn.oyzh.fx.db.query.DBQueryResults;

import java.util.Properties;

/**
 * SQLite 通用工具入口。
 *
 * @since 2026-11-03
 *
 * @author oyzh
 */
public final class ShellSqliteUtil {

    /**
     * 构造ShellSqliteUtil实例
     */
    private ShellSqliteUtil() {
    }

    /**
     * 获取连接配置
     *
     * @param connect 参数
     * @return 处理结果
     */
    public static ShellSqliteConnConfig connConfig(ShellConnect connect) {
        return ShellSqliteHelper.connConfig(connect);
    }

    /**
     * 获取默认值Environment
     *
     * @return 结果字符串
     */
    public static String defaultEnvironment() {
        return ShellSqliteHelper.defaultEnvironment();
    }

    /**
     * 判断是否environmentBoolean
     *
     * @param env 参数
     * @param key 键
     * @param defaultValue 默认值值
     * @return 是否满足条件
     */
    public static boolean environmentBoolean(String env, String key, boolean defaultValue) {
        return ShellSqliteHelper.environmentBoolean(env, key, defaultValue);
    }

    /**
     * 设置Environment值
     *
     * @param env 参数
     * @param key 键
     * @param value 值
     * @return 结果字符串
     */
    public static String setEnvironmentValue(String env, String key, String value) {
        return ShellSqliteHelper.setEnvironmentValue(env, key, value);
    }

    /**
     * 解析Environment
     *
     * @param env 参数
     * @return 处理结果
     */
    public static Properties parseEnvironment(String env) {
        return ShellSqliteHelper.parseEnvironment(env);
    }

    /**
     * 判断是否为Transaction控件
     *
     * @param sql SQL
     * @return 是否满足条件
     */
    public static boolean isTransactionControl(String sql) {
        return ShellSqliteHelper.isTransactionControl(sql);
    }

    /**
     * 获取transaction命令
     *
     * @param sql SQL
     * @return 结果字符串
     */
    public static String transactionCommand(String sql) {
        return ShellSqliteHelper.transactionCommand(sql);
    }

    /**
     * 引用
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String quote(String name) {
        return ShellSqliteHelper.quote(name);
    }

    /**
     * 获取display值
     *
     * @param value 值
     * @return 结果字符串
     */
    public static String displayValue(Object value) {
        return ShellSqliteHelper.displayValue(value);
    }

    /**
     * 格式化结果
     *
     * @param result 结果
     * @return 结果字符串
     */
    public static String formatResult(ShellSQLiteExecuteResult result) {
        return ShellSqliteHelper.formatResult(result);
    }

    /**
     * 格式化Results
     *
     * @param results 参数
     * @return 结果字符串
     */
    public static String formatResults(DBQueryResults<ShellSQLiteExecuteResult> results) {
        return ShellSqliteHelper.formatResults(results);
    }

    /**
     * 初始化主键
     *
     * @param columns 字段列表
     * @param record  记录
     * @return 主键
     */
    public static SQLiteRecordPrimaryKey initPrimaryKey(DBColumns<SQLiteColumn> columns, SQLiteRecord record) {
        if (CollectionUtil.isEmpty(columns)) {
            return null;
        }
        SQLiteColumn column = CollectionUtil.getFirst(columns.primaryKeys());
        if (column == null) {
            return null;
        }
        SQLiteRecordPrimaryKey primaryKey = new SQLiteRecordPrimaryKey();
        primaryKey.init(column, record);
        return primaryKey;
    }
}
