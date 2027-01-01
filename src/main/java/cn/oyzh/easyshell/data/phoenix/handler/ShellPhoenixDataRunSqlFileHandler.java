package cn.oyzh.easyshell.data.phoenix.handler;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.phoenix.ShellPhoenixClient;
import cn.oyzh.easyshell.db.data.ShellDataFileUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.data.handler.DBDataRunFileHandler;
import cn.oyzh.fx.db.sql.DBSqlParser;

import java.util.List;

/**
 * Phoenix SQL 文件执行处理器。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellPhoenixDataRunSqlFileHandler extends DBDataRunFileHandler<String> {

    private final ShellPhoenixClient client;

    private final String schema;

    /**
     * 构造 ShellPhoenixDataRunSqlFileHandler 实例
     *
     * @param client 客户端
     * @param dbName 模式作用域（为空时使用 DEFAULT 模式）
     */
    public ShellPhoenixDataRunSqlFileHandler(ShellPhoenixClient client, String dbName) {
        super(DBDialect.PHOENIX);
        this.dbName = dbName;
        this.schema = StringUtil.isBlank(dbName) ? client.schema() : dbName;
        this.client = client;
    }

    @Override
    protected void doActionInternal() throws Exception {
        this.message("Run SQL File Starting");
        try {
            String content = ShellDataFileUtil.readUtf8String(this.file);
            List<String> sqlList = DBSqlParser.parseSql(content, DBDialect.PHOENIX);
            for (String sql : sqlList) {
                this.checkInterrupt();
                if (StringUtil.isBlank(sql)) {
                    continue;
                }
                try {
                    // 新增记录用批量处理，避免逐条事务提交
                    String head = sql.stripLeading();
                    if (StringUtil.startWithIgnoreCase(head, "INSERT INTO ") || StringUtil.startWithIgnoreCase(head, "UPSERT INTO ")) {
                        this.addInsert(sql);
                    } else {
                        // 先执行已缓存的插入，保证 SQL 文件的执行顺序
                        this.doBatchInsert();
                        this.client.executeSqlSimple(null, this.schema, sql);
                        this.processedIncr();
                    }
                } catch (Exception ex) {
                    this.processedDecr();
                    this.exception(ex);
                    if (!this.isContinueWithErrors()) {
                        break;
                    }
                    this.getInsertList().clear();
                }
            }
            // 收尾批量插入
            this.doBatchInsert();
        } catch (Exception ex) {
            this.handleFailure(ex, true);
        } finally {
            this.message("Run SQL File Finished");
        }
    }

    @Override
    public void doBatchInsert(List<String> list, boolean parallel) throws Exception {
        try {
            int result = this.client.insertBatch(null, this.schema, list, false);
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
