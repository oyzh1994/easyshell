package cn.oyzh.easyshell.data.db2.handler;

import cn.oyzh.common.db.SqlDatabase;
import cn.oyzh.common.db.SqlUtil;
import cn.oyzh.common.file.FileUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.db2.ShellDb2Helper;
import cn.oyzh.fx.db.data.handler.DBDataRunFileHandler;

import java.util.List;
import java.util.regex.Pattern;

/**
 * Db2执行SQL文件处理器
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellDb2DataRunSqlFileHandler extends DBDataRunFileHandler<String> {

    private static final Pattern CREATE_TYPE_PATTERN = Pattern.compile(
            "(?is)\\bCREATE\\s+(?:OR\\s+REPLACE\\s+)?(?:NON)?EDITIONABLE\\s+TYPE(?:\\s+BODY)?\\b");

    /**
     * 数据库客户端
     */
    private final ShellDb2Client dbClient;

    /**
     * 构造 Db2执行SQL文件处理器
     *
     * @param dbClient 数据库客户端
     * @param dbName   数据库名称
     */
    public ShellDb2DataRunSqlFileHandler(ShellDb2Client dbClient, String dbName) {
        super(dbName);
        this.dbClient = dbClient;
    }

    @Override
    protected void doActionInternal() throws Exception {
        this.message("Run Sql File Starting");
        try {
            String content = FileUtil.readUtf8String(this.file);
            List<String> statements = splitDb2Sql(content);
            if (!this.validateTargetSchema(content)) {
                return;
            }
            for (String statement : statements) {
                try {
                    this.checkInterrupt();
                    if (StringUtil.startWithIgnoreCase(ShellDb2Helper.stripLeadingComments(statement), "INSERT ")) {
                        this.addInsert(statement);
                    } else {
                        this.doBatchInsert();
                        this.dbClient.executeSqlSimple(this.dbName, statement);
                        this.processedIncr();
                    }
                } catch (Exception ex) {
                    if (ShellDb2Helper.isTablespaceUnavailable(ex)) {
                        this.getInsertList().clear();
                        String tablespaceInfo = this.dbClient.describeUserTablespaces(this.dbName);
                        this.message("Run Sql File stopped: Db2 user default or temporary tablespace is unavailable"
                                + (StringUtil.isBlank(tablespaceInfo) ? "" : ": " + tablespaceInfo));
                        break;
                    }
                    if (ShellDb2Helper.isIgnorableDropError(statement, ex)) {
                        this.processedIncr();
                        continue;
                    }
                    this.exception(ex);
                    this.processedDecr();
                    this.getInsertList().clear();
                    if (!this.continueWithErrors) {
                        break;
                    }
                }
            }
            this.doBatchInsert();
        } catch (Exception ex) {
            this.handleFailure(ex, true);
        } finally {
            this.message("Run Sql File Finished");
        }
    }

    private boolean validateTargetSchema(String content) {
        try {
            boolean exists;
            try {
                exists = this.dbClient.existSchema(this.dbName);
            } catch (Exception ex) {
                this.dbClient.resetServerConnection();
                exists = this.dbClient.existSchema(this.dbName);
            }
            if (!exists) {
                String container = this.dbClient.selectCurrentContainer();
                String message = "Target schema \"" + this.dbName + "\" does not exist in the current connection"
                        + (StringUtil.isBlank(container) ? "" : " (container: " + container + ")")
                        + ". Please check the connection Service Name (PDB) and reconnect before importing.";
                this.message(message);
                return false;
            }
        } catch (Exception ex) {
            this.message("Failed to validate target schema \"" + this.dbName + "\": " + ex.getMessage());
            return false;
        }
        // 目标用户可能已被删除重建，丢弃缓存会话，避免 ORA-23362/ORA-01129
        this.dbClient.resetSchemaConnection(this.dbName);
        if (content != null && CREATE_TYPE_PATTERN.matcher(content).find()
                && !this.dbClient.hasCreateTypePrivilege()) {
            this.message("Target schema \"" + this.dbName + "\" needs the CREATE TYPE privilege before importing"
                    + " user-defined types. Please ask a DBA to run:"
                    + " GRANT CREATE TYPE TO \"" + this.dbName + "\";");
            return false;
        }
        return true;
    }

    /**
     * 按 DB2 脚本规则拆分脚本。
     * <p>
     * 当前依赖的 base-common 版本中 SqlDatabase 还没有 DB2 枚举，
     * 这里使用 ANSI 方言按分号拆分语句，DB2 的复合语句由 SQL 客户端在
     * 执行时按 @ 或分号规则二次处理。
     */
    public static List<String> splitDb2Sql(String script) {
        return SqlUtil.split(script, SqlDatabase.ANSI);
    }

    @Override
    public void doBatchInsert(List<String> list, boolean parallel) throws Exception {
        try {
            int result = this.dbClient.insertBatch(this.dbName, list, parallel);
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

