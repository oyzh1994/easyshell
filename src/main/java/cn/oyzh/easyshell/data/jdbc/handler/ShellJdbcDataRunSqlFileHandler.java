package cn.oyzh.easyshell.data.jdbc.handler;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.data.ShellDataFileUtil;
import cn.oyzh.easyshell.jdbc.ShellJdbcClient;
import cn.oyzh.easyshell.jdbc.ShellJdbcHelper;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.data.handler.DBDataRunFileHandler;
import cn.oyzh.fx.db.sql.DBSqlParser;

import java.util.List;

/**
 * 通用 JDBC SQL 文件执行处理器。
 * <p>
 * 运行 SQL 文件本身与具体数据库类型关系不大：读取 UTF-8 文本，按通用 JDBC 作用域逐条执行，
 * 单条失败按「遇到错误继续」开关决定是否继续，并汇总消息与进度。
 *
 * @author oyzh
 * @since 2026-12-20
 */
public class ShellJdbcDataRunSqlFileHandler extends DBDataRunFileHandler<String> {

    /**
     * 客户端
     */
    private final ShellJdbcClient client;

    /**
     * 目标库名称，可为空
     */
    private final String database;

    /**
     * 目标模式名称，可为空
     */
    private final String schema;

    /**
     * 构造ShellJdbcDataRunSqlFileHandler实例
     *
     * @param client 客户端
     * @param scope  作用域名称（库名或「库.模式」），可为空
     */
    public ShellJdbcDataRunSqlFileHandler(ShellJdbcClient client, String scope) {
        super(DBDialect.JDBC);
        this.client = client;
        String[] parts = ShellJdbcHelper.scopeParts(client, scope);
        this.database = parts[0];
        this.schema = parts[1];
    }

    @Override
    protected void doActionInternal() throws Exception {
        this.message("Run SQL File Starting");
        try {
            String content = ShellDataFileUtil.readUtf8String(this.file);
            List<String> sqlList = DBSqlParser.parseSql(content, DBDialect.JDBC);
            for (String sql : sqlList) {
                this.checkInterrupt();
                if (StringUtil.isBlank(sql)) {
                    continue;
                }
                try {
                    this.client.executeSqlSimple(this.database, this.schema, sql);
                    this.processedIncr();
                } catch (Exception ex) {
                    this.processedDecr();
                    this.exception(ex);
                    if (!this.isContinueWithErrors()) {
                        break;
                    }
                }
            }
        } catch (Exception ex) {
            this.handleFailure(ex, false);
        } finally {
            this.message("Run SQL File Finished");
        }
    }

    @Override
    public void doBatchInsert(List<String> list, boolean parallel) throws Exception {
        for (String sql : list) {
            this.client.executeSqlSimple(this.database, this.schema, sql);
        }
        this.processedIncr(list.size());
    }

    @Override
    public boolean enableParallel() {
        return false;
    }
}
