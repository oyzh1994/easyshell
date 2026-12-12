package cn.oyzh.easyshell.data.dameng.handler;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.data.ShellDataFileUtil;
import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.fx.db.data.handler.DBDataRunFileHandler;

import java.io.BufferedReader;
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Dameng执行SQL文件处理器
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellDamengDataRunSqlFileHandler extends DBDataRunFileHandler<String> {

    /**
     * 数据库客户端
     */
    private final ShellDamengClient dbClient;

    /**
     * 构造 Dameng执行SQL文件处理器
     *
     * @param dbClient 数据库客户端
     * @param schema   模式名称
     */
    public ShellDamengDataRunSqlFileHandler(ShellDamengClient dbClient, String schema) {
        super(DBDialect.DAMENG);
        this.schema = schema;
        this.dbClient = dbClient;
    }

    @Override
    protected void doActionInternal() throws Exception {
        this.message("Run Sql File Starting");
        // 文件读取
        try (BufferedReader reader = ShellDataFileUtil.getUtf8Reader(this.file)) {
            // 暂存数据拼接对象
            StringBuilder builder = new StringBuilder();
            // 跨行的 INSERT 语句，字符串字面量中的换行不能按语句截断
            StringBuilder insertBuilder = new StringBuilder();
            // 多行注释标志位
            AtomicBoolean commentFlag = new AtomicBoolean(false);
            // 创建表、视图标志位
            AtomicBoolean createFlag1 = new AtomicBoolean(false);
            // 创建触发器、函数、过程、事件标志位
            AtomicBoolean createFlag2 = new AtomicBoolean(false);
//            // 自增标志位
//            AtomicBoolean identityflag = new AtomicBoolean(false);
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
                        commentFlag.set(true);
                    }
                    // 多行注释结束
                    if (line.stripTrailing().endsWith("*/")) {
                        commentFlag.set(false);
                        continue;
                    }
                    // 多行注释开始则跳过
                    if (commentFlag.get()) {
                        continue;
                    }
                    // 跨行 INSERT 的后续行仍然属于同一条语句
                    if (insertBuilder.length() > 0) {
                        insertBuilder.append(line).append("\n");
                        if (line.stripTrailing().endsWith(";")) {
                            this.addInsert(insertBuilder.toString());
                            insertBuilder.setLength(0);
                        }
                        continue;
                    }
                    // 业务处理
                    if (!createFlag1.get() && !createFlag2.get()) {
                        // 自增开关处理
                        if (StringUtil.startWithAnyIgnoreCase(line, "SET IDENTITY_INSERT ")) {
                            if (StringUtil.endWithIgnoreCase(line, "ON;")) {
                                this.doBatchInsert();
                                this.addInsert(line);
//                                this.getInsertList().add(line);
//                                identityflag.set(true);
                            } else {
                                this.addInsert(line);
                                this.doBatchInsert();
//                                this.getInsertList().add(line);
//                                this.doBatchInsertSync();
//                                identityflag.set(false);
                            }
                        }
                        // 新增记录用批量处理，跨行语句先缓存到分号结束
                        if (StringUtil.startWithAnyIgnoreCase(line, "INSERT INTO ")) {
                            if (line.stripTrailing().endsWith(";")) {
                                this.addInsert(line);
                            } else {
                                insertBuilder.append(line).append("\n");
                            }
                            continue;
                        }
                        // 删除表、函数、过程、触发器、设置变量等
                        if (StringUtil.startWithAnyIgnoreCase(line, "SET ", "DROP ")) {
                            // 自增窗口需要把 SET 语句留在批次里，其余语句执行前先落盘插入，保证语句顺序
                            if (!StringUtil.startWithAnyIgnoreCase(line, "SET IDENTITY_INSERT ")) {
                                this.doBatchInsert();
                            }
                            this.dbClient.executeSqlSimple(null, this.schema, line);
                            this.processedIncr();
                            continue;
                        }
                        // 注释
                        if (StringUtil.startWithAnyIgnoreCase(line, "COMMENT ON ")) {
                            this.doBatchInsert();
                            this.dbClient.executeSqlSimple(null, this.schema, line);
                            this.processedIncr();
                            continue;
                        }
                    }
                    // 创建表、视图结束
                    if (!createFlag2.get() && createFlag1.get() && line.stripTrailing().endsWith(";")) {
                        createFlag1.set(false);
                        builder.append(line).append("\n");
                        this.doBatchInsert();
                        this.dbClient.executeSqlSimple(null, this.schema, builder.toString());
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
                            this.doBatchInsert();
                            this.dbClient.executeSqlSimple(null, this.schema, line);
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
                            if (builder.toString().endsWith("\n;;\n")) {
                                builder.delete(builder.length() - 4, builder.length());
                            }
                            this.doBatchInsert();
                            this.dbClient.executeSqlSimple(null, this.schema, builder.toString());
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
                            this.dbClient.executeSqlSimple(null, this.schema, statement);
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
                    insertBuilder.setLength(0);
                    this.getInsertList().clear();
                }
            }
            if (insertBuilder.length() > 0) {
                this.addInsert(insertBuilder.toString());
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
    public void doBatchInsert(List<String> list, boolean parallel) throws Exception {
        try {
            int result = this.dbClient.insertBatch(null, this.schema, list, parallel);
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

