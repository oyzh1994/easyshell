package cn.oyzh.easyshell.util.hsqldb;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.query.hsqldb.ShellHsqldbExecuteResult;
import cn.oyzh.easyshell.hsqldb.object.HsqldbColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.hsqldb.object.HsqldbRecord;
import cn.oyzh.easyshell.hsqldb.object.HsqldbRecordPrimaryKey;
import cn.oyzh.easyshell.hsqldb.ShellHsqldbConnConfig;
import cn.oyzh.easyshell.hsqldb.ShellHsqldbHelper;
import cn.oyzh.fx.db.query.DBQueryResults;

import java.util.Properties;

/**
 * Hsqldb 通用工具入口。
 *
 * @since 2026-12-31
 *
 * @author oyzh
 */
public final class ShellHsqldbUtil {

    /**
     * 构造ShellHsqldbUtil实例
     */
    private ShellHsqldbUtil() {
    }

    /**
     * 获取连接配置
     *
     * @param connect 参数
     * @return 处理结果
     */
    public static ShellHsqldbConnConfig connConfig(ShellConnect connect) {
        return ShellHsqldbHelper.connConfig(connect);
    }

    /**
     * 获取默认值Environment
     *
     * @return 结果字符串
     */
    public static String defaultEnvironment() {
        return ShellHsqldbHelper.defaultEnvironment();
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
        return ShellHsqldbHelper.environmentBoolean(env, key, defaultValue);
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
        return ShellHsqldbHelper.setEnvironmentValue(env, key, value);
    }

    /**
     * 解析Environment
     *
     * @param env 参数
     * @return 处理结果
     */
    public static Properties parseEnvironment(String env) {
        return ShellHsqldbHelper.parseEnvironment(env);
    }

    /**
     * 判断是否为Transaction控件
     *
     * @param sql SQL
     * @return 是否满足条件
     */
    public static boolean isTransactionControl(String sql) {
        return ShellHsqldbHelper.isTransactionControl(sql);
    }

    /**
     * 获取transaction命令
     *
     * @param sql SQL
     * @return 结果字符串
     */
    public static String transactionCommand(String sql) {
        return ShellHsqldbHelper.transactionCommand(sql);
    }

    /**
     * 引用
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String quote(String name) {
        return ShellHsqldbHelper.quote(name);
    }

    /**
     * 获取display值
     *
     * @param value 值
     * @return 结果字符串
     */
    public static String displayValue(Object value) {
        return ShellHsqldbHelper.displayValue(value);
    }

    /**
     * 格式化结果
     *
     * @param result 结果
     * @return 结果字符串
     */
    public static String formatResult(ShellHsqldbExecuteResult result) {
        return ShellHsqldbHelper.formatResult(result);
    }

    /**
     * 格式化Results
     *
     * @param results 参数
     * @return 结果字符串
     */
    public static String formatResults(DBQueryResults<ShellHsqldbExecuteResult> results) {
        return ShellHsqldbHelper.formatResults(results);
    }

    /**
     * 初始化主键
     *
     * @param columns 字段列表
     * @param record  记录
     * @return 主键
     */
    public static HsqldbRecordPrimaryKey initPrimaryKey(DBColumns<HsqldbColumn> columns, HsqldbRecord record) {
        if (CollectionUtil.isEmpty(columns)) {
            return null;
        }
        HsqldbColumn column = CollectionUtil.getFirst(columns.primaryKeys());
        if (column == null) {
            return null;
        }
        HsqldbRecordPrimaryKey primaryKey = new HsqldbRecordPrimaryKey();
        primaryKey.init(column, record);
        return primaryKey;
    }
}
