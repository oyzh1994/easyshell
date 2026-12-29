package cn.oyzh.easyshell.data.firebird.handler;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.data.ShellDataFileUtil;
import cn.oyzh.easyshell.firebird.ShellFirebirdClient;
import cn.oyzh.easyshell.firebird.object.FirebirdForeignKey;
import cn.oyzh.easyshell.util.firebird.ShellFirebirdUtil;
import cn.oyzh.fx.db.data.handler.DBDataRunFileHandler;

import java.io.BufferedReader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Firebird执行SQL文件处理器
 *
 * @author oyzh
 * @since 2026-12-29
 */
public class ShellFirebirdDataRunSqlFileHandler extends DBDataRunFileHandler<String> {

    /**
     * 数据库客户端
     */
    private final ShellFirebirdClient dbClient;

    /**
     * 【修复】本次运行已检查自引用约束的表名，避免每条 INSERT 都查库。
     */
    private final Set<String> checkedSelfRefTables = new LinkedHashSet<>();

    /**
     * 【修复】本次运行已禁用自引用外键的表名 -> 约束名，文件执行完毕后统一恢复。
     */
    private final Map<String, List<FirebirdForeignKey>> disabledSelfRefConstraints = new LinkedHashMap<>();

    /**
     * 构造 Firebird执行SQL文件处理器
     *
     * @param dbClient 数据库客户端
     * @param schema   模式名称
     */
    public ShellFirebirdDataRunSqlFileHandler(ShellFirebirdClient dbClient, String schema) {
        super(DBDialect.FIREBIRD);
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
            // 【修复】位图索引内部对象（BM$_<数字>）的多行 DDL 块标志：累积后丢弃不执行
            AtomicBoolean bitmapBlock = new AtomicBoolean(false);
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
                    // 【修复】位图索引内部对象（BM$_<数字>，达梦禁止单独 CREATE/INSERT）跳过。
                    // 多行 DDL/DML 块：首行识别后累积到分号结束整块丢弃；单行语句直接跳过。
                    if (bitmapBlock.get()) {
                        if (line.stripTrailing().endsWith(";")) {
                            bitmapBlock.set(false);
                        }
                        continue;
                    }
                    if (ShellFirebirdUtil.containsBitmapInternalObject(line)) {
                        // 多行 CREATE/COMMENT/INSERT：首行未以分号结束时，后续行直到分号整块丢弃
                        if (!line.stripTrailing().endsWith(";")) {
                            bitmapBlock.set(true);
                        }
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
                            // 【修复】达梦位图索引内部辅助表（BM$_<数字>）禁止 INSERT，
                            // 旧转储文件若含这类语句直接跳过，避免级联报错。
                            if (ShellFirebirdUtil.containsBitmapInternalObject(line)) {
                                continue;
                            }
                            // 【修复】首次 INSERT 某表时禁用其自引用外键约束，避免批量插入时
                            // 子行先于父行落入触发 SREF_CON_TRIG..._AS「违反引用约束 -2672」。
                            // 不能按单批次禁用/启用：批次的子行可能引用后批次的父行。
                            this.disableSelfRefForInsert(line);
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
            // 【修复】无论成功失败都恢复本次禁用的自引用约束，避免约束停留在 DISABLED。
            // 恢复失败单独上报，不遮蔽主流程异常。
            try {
                this.restoreSelfRefConstraints();
            } catch (Exception ex) {
                this.exception(ex);
            }
            this.message("Run Sql File Finished");
        }
    }

    /**
     * 【修复】首次 INSERT 某表时检查并禁用其自引用外键约束。
     * <p>达梦为自引用外键建立语句级内部触发器 {@code SREF_CON_TRIG..._AS}，
     * 批量插入时若子行先于其引用的父行落入，会报 -2672「违反引用约束」。
     * 运行 SQL 文件的 INSERT 顺序由转储决定、无法保证父行优先，因此临时禁用这类约束，
     * 待全部数据落盘后在 {@link #restoreSelfRefConstraints()} 统一启用（数据完整时校验通过）。
     * 非自引用外键由转储表顺序保证，不在此列。</p>
     *
     * @param insertSql INSERT 语句
     */
    private void disableSelfRefForInsert(String insertSql) throws Exception {
        String tableName = ShellFirebirdUtil.extractInsertTableName(insertSql);
        if (StringUtil.isEmpty(tableName) || !this.checkedSelfRefTables.add(tableName)) {
            return;
        }
        List<FirebirdForeignKey> constraints = ShellFirebirdUtil.selectSelfReferenceConstraints(this.dbClient, this.schema, tableName);
        if (CollectionUtil.isEmpty(constraints)) {
            return;
        }
        this.dbClient.executeSqlList(null, this.schema,
                ShellFirebirdUtil.dropForeignKeysDdl(this.schema, tableName, constraints));
        this.disabledSelfRefConstraints.put(tableName, constraints);
    }

    /**
     * 【修复】恢复本次运行禁用的所有自引用外键约束。
     */
    private void restoreSelfRefConstraints() throws Exception {
        Exception failure = null;
        for (Map.Entry<String, List<FirebirdForeignKey>> entry : this.disabledSelfRefConstraints.entrySet()) {
            try {
                this.dbClient.executeSqlList(null, this.schema,
                        ShellFirebirdUtil.addForeignKeysDdl(this.schema, entry.getKey(), entry.getValue()));
            } catch (Exception ex) {
                // 逐表恢复：某表启用失败（如数据确有孤立引用）不阻断其余约束恢复，最后统一上报
                if (failure == null) {
                    failure = ex;
                } else {
                    failure.addSuppressed(ex);
                }
            }
        }
        this.disabledSelfRefConstraints.clear();
        this.checkedSelfRefTables.clear();
        if (failure != null) {
            throw failure;
        }
    }

    @Override
    public void doBatchInsert() throws Exception {
        if (CollectionUtil.isEmpty(this.getInsertList())) {
            return;
        }
        List<String> list = new ArrayList<>(this.getInsertList());
        this.getInsertList().clear();
        try {
            this.doBatchInsert(list, false);
        } catch (Exception ex) {
            // 继续执行模式下，插入批次失败只上报并跳过该批，不能中断后续建表/建索引等语句执行
            if (this.continueWithErrors) {
                this.exception(ex);
            } else {
                throw ex;
            }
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
