package cn.oyzh.easyshell.data.influxdb.handler;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.influxdb.ShellInfluxdbClient;
import cn.oyzh.easyshell.db.data.ShellDataFileUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.data.handler.DBDataRunFileHandler;
import cn.oyzh.fx.db.sql.DBSqlParser;

import java.util.List;
import java.util.Locale;

/**
 * InfluxDB SQL 文件执行处理器。
 * <p>
 * 文件可同时包含 InfluxQL（以分号结束）与行协议数据行（转储文件格式）。
 * 行协议行不以 SQL 关键字开头，直接交给批量写入接口；InfluxQL 按语句顺序执行。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellInfluxdbDataRunSqlFileHandler extends DBDataRunFileHandler<String> {

    private final ShellInfluxdbClient client;

    /**
     * 构造 ShellInfluxdbDataRunSqlFileHandler 实例
     *
     * @param client 客户端
     * @param dbName 数据库名称
     */
    public ShellInfluxdbDataRunSqlFileHandler(ShellInfluxdbClient client, String dbName) {
        super(DBDialect.INFLUXDB);
        this.dbName = dbName;
        this.client = client;
    }

    @Override
    protected void doActionInternal() throws Exception {
        this.message("Run SQL File Starting");
        try {
            String content = ShellDataFileUtil.readUtf8String(this.file);
            StringBuilder sqlBuffer = new StringBuilder();
            for (String rawLine : content.split("\\r?\\n")) {
                this.checkInterrupt();
                String line = rawLine.trim();
                if (StringUtil.isBlank(line)) {
                    continue;
                }
                if (sqlBuffer.length() == 0 && (line.startsWith("--") || line.startsWith("#") || line.startsWith("//"))) {
                    continue;
                }
                if (sqlBuffer.length() == 0 && !this.isSqlStatement(line)) {
                    this.addInsert(line);
                    continue;
                }
                sqlBuffer.append(line).append('\n');
                if (line.endsWith(";")) {
                    this.flushSql(sqlBuffer.toString());
                    sqlBuffer.setLength(0);
                }
            }
            if (sqlBuffer.length() > 0) {
                this.flushSql(sqlBuffer.toString());
            }
            this.doBatchInsert();
        } catch (Exception ex) {
            this.handleFailure(ex, true);
        } finally {
            this.message("Run SQL File Finished");
        }
    }

    /**
     * 判断行是否以 InfluxQL 语句开头
     *
     * @param line 行文本
     * @return 是 SQL 返回 true
     */
    private boolean isSqlStatement(String line) {
        String upper = line.toUpperCase(Locale.ROOT);
        return upper.startsWith("SELECT ") || upper.startsWith("SHOW ") || upper.startsWith("CREATE ")
                || upper.startsWith("DROP ") || upper.startsWith("DELETE ") || upper.startsWith("ALTER ")
                || upper.startsWith("EXPLAIN ") || upper.startsWith("GRANT ") || upper.startsWith("REVOKE ")
                || upper.startsWith("INSERT ") || upper.startsWith("UPDATE ");
    }

    /**
     * 执行 SQL 缓冲
     *
     * @param sql SQL 文本
     * @throws Exception 异常
     */
    private void flushSql(String sql) throws Exception {
        this.doBatchInsert();
        List<String> sqlList = DBSqlParser.parseSql(sql, DBDialect.INFLUXDB);
        for (String item : sqlList) {
            if (StringUtil.isBlank(item)) {
                continue;
            }
            this.client.executeSqlSimple(this.dbName, null, item);
            this.processedIncr();
        }
    }

    @Override
    public void doBatchInsert(List<String> list, boolean parallel) throws Exception {
        try {
            int result = this.client.insertBatch(this.dbName, null, list, false);
            this.processedIncr(result);
        } catch (Exception ex) {
            this.processedDecr(list.size());
            throw ex;
        }
    }

    @Override
    public boolean enableParallel() {
        return false;
    }
}
