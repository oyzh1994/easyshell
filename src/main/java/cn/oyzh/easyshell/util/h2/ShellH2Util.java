package cn.oyzh.easyshell.util.h2;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.query.h2.ShellH2ExecuteResult;
import cn.oyzh.easyshell.h2.object.H2Column;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.h2.object.H2Record;
import cn.oyzh.easyshell.h2.object.H2RecordPrimaryKey;
import cn.oyzh.easyshell.h2.ShellH2ConnConfig;
import cn.oyzh.easyshell.h2.ShellH2Helper;
import cn.oyzh.fx.db.query.DBQueryResults;

import java.util.Properties;

/**
 * H2 通用工具入口。
 *
 * @since 2026-11-29
 *
 * @author oyzh
 */
public final class ShellH2Util {

    /**
     * 构造ShellH2Util实例
     */
    private ShellH2Util() {
    }

    /**
     * 获取连接配置
     *
     * @param connect 参数
     * @return 处理结果
     */
    public static ShellH2ConnConfig connConfig(ShellConnect connect) {
        return ShellH2Helper.connConfig(connect);
    }

    /**
     * 获取默认值Environment
     *
     * @return 结果字符串
     */
    public static String defaultEnvironment() {
        return ShellH2Helper.defaultEnvironment();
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
        return ShellH2Helper.environmentBoolean(env, key, defaultValue);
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
        return ShellH2Helper.setEnvironmentValue(env, key, value);
    }

    /**
     * 解析Environment
     *
     * @param env 参数
     * @return 处理结果
     */
    public static Properties parseEnvironment(String env) {
        return ShellH2Helper.parseEnvironment(env);
    }

    /**
     * 判断是否为Transaction控件
     *
     * @param sql SQL
     * @return 是否满足条件
     */
    public static boolean isTransactionControl(String sql) {
        return ShellH2Helper.isTransactionControl(sql);
    }

    /**
     * 获取transaction命令
     *
     * @param sql SQL
     * @return 结果字符串
     */
    public static String transactionCommand(String sql) {
        return ShellH2Helper.transactionCommand(sql);
    }

    /**
     * 引用
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String quote(String name) {
        return ShellH2Helper.quote(name);
    }

    /**
     * 获取display值
     *
     * @param value 值
     * @return 结果字符串
     */
    public static String displayValue(Object value) {
        return ShellH2Helper.displayValue(value);
    }

    /**
     * 格式化结果
     *
     * @param result 结果
     * @return 结果字符串
     */
    public static String formatResult(ShellH2ExecuteResult result) {
        return ShellH2Helper.formatResult(result);
    }

    /**
     * 格式化Results
     *
     * @param results 参数
     * @return 结果字符串
     */
    public static String formatResults(DBQueryResults<ShellH2ExecuteResult> results) {
        return ShellH2Helper.formatResults(results);
    }

    /**
     * 初始化主键
     *
     * @param columns 字段列表
     * @param record  记录
     * @return 主键
     */
    public static H2RecordPrimaryKey initPrimaryKey(DBColumns<H2Column> columns, H2Record record) {
        if (CollectionUtil.isEmpty(columns)) {
            return null;
        }
        H2Column column = CollectionUtil.getFirst(columns.primaryKeys());
        if (column == null) {
            return null;
        }
        H2RecordPrimaryKey primaryKey = new H2RecordPrimaryKey();
        primaryKey.init(column, record);
        return primaryKey;
    }
}
