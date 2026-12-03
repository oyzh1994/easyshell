package cn.oyzh.easyshell.data.mongo.handler;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.file.FileUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.mongo.ShellMongoClient;
import cn.oyzh.easyshell.mongo.script.MongoScriptEngine;
import cn.oyzh.fx.db.data.handler.DBDataRunFileHandler;

import javax.script.ScriptException;
import java.io.BufferedReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Mongo执行脚本文件处理器
 *
 * @author oyzh
 * @since 2026-06-29
 */
public class ShellMongoRunScriptFileHandler extends DBDataRunFileHandler<String> {

    /**
     * mongodb客户端
     */
    protected ShellMongoClient dbClient;

    /**
     * 脚本引擎
     */
    protected MongoScriptEngine engine;

    /**
     * 构造 Mongo执行脚本文件处理器
     *
     * @param dbClient 数据库客户端
     * @param dbName   数据库名称
     */
    public ShellMongoRunScriptFileHandler(ShellMongoClient dbClient, String dbName) {
        super(DBDialect.MONGODB);
        this.dbName = dbName;
        this.dbClient = dbClient;
        this.engine = dbClient.shellEngine();
        this.engine.db(this.dbName);
    }

    @Override
    protected void doActionInternal() throws Exception {
        this.message("Run Script File Starting");
        // 文件读取
        try (BufferedReader reader = FileUtil.getReader(this.file, StandardCharsets.UTF_8)) {
            // 暂存数据拼接对象
            StringBuilder builder = new StringBuilder();
            // 多行注释标志位
            AtomicBoolean commentFlag = new AtomicBoolean(false);
            // 命令标志位
            AtomicBoolean createFlag = new AtomicBoolean(false);
            // 执行
            while (reader.ready()) {
                try {
                    // 检查中断
                    this.checkInterrupt();
                    String line = reader.readLine();
                    if (line == null) {
                        break;
                    }
                    // 单行注释
                    if (line.stripLeading().startsWith("//")) {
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
                    // 命令开始
                    if (line.stripLeading().startsWith("db.")) {
                        createFlag.set(true);
                    }
                    // 命令结束
                    if (createFlag.get() && line.stripTrailing().endsWith(";")) {
                        createFlag.set(false);
                        builder.append(line).append("\n");
                        this.addInsert(builder.toString());
                        builder.delete(0, builder.length());
                        this.processedIncr();
                        continue;
                    }
                    // 命令中间过程
                    if (createFlag.get()) {
                        builder.append(line).append("\n");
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
            this.message("Run Script File Finished");
        }
    }

    @Override
    public void doBatchInsert(List<String> list, boolean p) throws ScriptException {
        for (String s : list) {
            Object res = this.engine.eval(s);
            if (res != null) {
                this.processedIncr();
            }
        }
    }

    /**
     * 获取数据库客户端
     *
     * @return 数据库客户端
     */
    public ShellMongoClient getDbClient() {
        return dbClient;
    }

    /**
     * 设置数据库客户端
     *
     * @param dbClient 数据库客户端
     */
    public void setDbClient(ShellMongoClient dbClient) {
        this.dbClient = dbClient;
    }
}

