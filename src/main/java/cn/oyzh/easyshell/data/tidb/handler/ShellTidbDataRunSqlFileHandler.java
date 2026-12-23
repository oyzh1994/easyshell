package cn.oyzh.easyshell.data.tidb.handler;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.data.ShellDataFileUtil;
import cn.oyzh.easyshell.tidb.ShellTidbClient;
import cn.oyzh.fx.db.data.handler.DBDataRunFileHandler;

import java.io.BufferedReader;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Tidb执行SQL文件处理器
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellTidbDataRunSqlFileHandler extends DBDataRunFileHandler<String> {

    /**
     * 数据库客户端
     */
    private final ShellTidbClient dbClient;

    /**
     * 构造 Tidb执行SQL文件处理器
     *
     * @param dbClient 数据库客户端
     * @param dbName   数据库名称
     */
    public ShellTidbDataRunSqlFileHandler(ShellTidbClient dbClient, String dbName) {
        super(DBDialect.TIDB);
        this.dbName = dbName;
        this.dbClient = dbClient;
    }

    @Override
    protected void doActionInternal() throws Exception {
        this.message("Run Sql File Starting");
        // 文件读取
        try (BufferedReader reader = ShellDataFileUtil.getUtf8Reader(this.file)) {
            // 暂存数据拼接对象
            StringBuilder builder = new StringBuilder();
            // 多行注释标志位
            AtomicBoolean commentFlag = new AtomicBoolean(false);
            // 创建表、视图标志位
            AtomicBoolean createFlag1 = new AtomicBoolean(false);
            // 创建触发器、函数、过程、事件标志位
            AtomicBoolean createFlag2 = new AtomicBoolean(false);
            // 执行
            while (reader.ready()) {
                try {
                    // 检查中断
                    this.checkInterrupt();
                    String line = reader.readLine();
                    if (line == null) {
                        break;
                    }
                    // 单行注释1
                    if (line.stripLeading().startsWith("-- ")) {
                        continue;
                    }
                    // 单行注释2
                    if (line.stripLeading().startsWith("#")) {
                        continue;
                    }
                    // 多行注释开始
                    if (line.stripLeading().startsWith("/*")) {
                        if (!line.contains("*/")) {
                            commentFlag.set(true);
                        }
                        continue;
                    }
                    // 多行注释中间
                    if (commentFlag.get()) {
                        if (line.stripTrailing().endsWith("*/")) {
                            commentFlag.set(false);
                        }
                        continue;
                    }
                    // 业务处理
                    if (!createFlag1.get() && !createFlag2.get()) {
                        // 新增记录用批量处理
                        if (StringUtil.startWithAnyIgnoreCase(line, "INSERT INTO ")) {
                            this.addInsert(line);
                            continue;
                        }
                        // 删除表、函数、过程、触发器、设置变量等
                        if (StringUtil.startWithAnyIgnoreCase(line, "SET ", "DROP ")) {
                            this.dbClient.executeSqlSimple(this.dbName, null, line);
                            this.processedIncr();
                            continue;
                        }
                    }
                    // 创建表、视图结束
                    if (!createFlag2.get() && createFlag1.get() && line.stripTrailing().endsWith(";")) {
                        createFlag1.set(false);
                        builder.append(line).append("\n");
                        this.dbClient.executeSqlSimple(this.dbName, null, builder.toString());
                        builder.delete(0, builder.length());
                        this.processedIncr();
                        continue;
                    }
                    // 创建表、视图中间过程
                    if (createFlag1.get()) {
                        builder.append(line).append("\n");
                        continue;
                    }
                    // 创建表、视图开始
                    if (!createFlag2.get() && !createFlag1.get() && StringUtil.startWithIgnoreCase(line.stripLeading(), "CREATE ")) {
                        // 单行结束
                        if (line.stripTrailing().endsWith(";")) {
                            this.dbClient.executeSqlSimple(this.dbName, null, line);
                            this.processedIncr();
                        } else {// 多行
                            createFlag1.set(true);
                            builder.append(line).append("\n");
                        }
                        continue;
                    }
                    // 创建函数、触发器、过程、事件结束
                    if (createFlag2.get() && line.stripTrailing().startsWith("delimiter ;")) {
                        createFlag2.set(false);
                        if (!builder.isEmpty()) {
                            this.dbClient.executeSqlSimple(this.dbName, null, builder.toString());
                            builder.delete(0, builder.length());
                            this.processedIncr();
                        }
                        continue;
                    }
                    // 创建函数、触发器、过程、事件中间过程
                    if (createFlag2.get()) {
                        builder.append(line).append("\n");
                        continue;
                    }
                    // 创建函数、触发器、过程、事件开始
                    if (line.stripLeading().startsWith("delimiter ;")) {
                        createFlag2.set(true);
                    }
                    // 未归类的语句必须真正执行，不能静默忽略，否则非法 SQL 会被当成成功。
                    if (!createFlag1.get() && !createFlag2.get()) {
                        String statement = line.strip();
                        if (!statement.isEmpty()
                                && !StringUtil.startWithIgnoreCase(statement, "Source Schema")) {
                            this.doBatchInsert();
                            this.dbClient.executeSqlSimple(this.dbName, null, statement);
                            this.processedIncr();
                        }
                    }
                } catch (Exception ex) {
                    this.exception(ex);
                    this.processedDecr();
                    if (!this.continueWithErrors) {
                        break;
                    }
                    StringUtil.clear(builder);
                    this.getInsertList().clear();
                }
            }
            // 收尾批量插入
            this.doBatchInsert();
        } catch (Exception ex) {
            this.handleFailure(ex, true);
        } finally {
            this.message("Run Sql File Finished");
        }
    }

    @Override
    public void doBatchInsert(List<String> list, boolean parallel) {
        try {
            int result = this.dbClient.insertBatch(this.dbName, null, list, parallel);
            this.processedIncr(result);
        } catch (Exception ex) {
            this.processedDecr(list.size());
            throw ex;
        }
    }
}
