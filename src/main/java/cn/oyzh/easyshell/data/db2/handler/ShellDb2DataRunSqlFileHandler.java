package cn.oyzh.easyshell.data.db2.handler;

import cn.oyzh.common.db.SqlDatabase;
import cn.oyzh.common.db.SqlUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.data.ShellDataFileUtil;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.db2.ShellDb2Helper;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.data.handler.DBDataRunFileHandler;

import java.util.List;
import java.util.regex.Pattern;

/**
 * Db2执行SQL文件处理器
 *
 * @author oyzh
 * @since 2026-11-18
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
     * @param schema   模式名称
     */
    public ShellDb2DataRunSqlFileHandler(ShellDb2Client dbClient, String schema) {
        super(DBDialect.DB2);
        this.schema = schema;
        this.dbClient = dbClient;
    }

    @Override
    protected void doActionInternal() throws Exception {
        this.message("Run Sql File Starting");
        try {
            String content = ShellDataFileUtil.readUtf8String(this.file);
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
                        this.dbClient.executeSqlSimple(null, this.schema, statement);
                        this.processedIncr();
                    }
                } catch (Exception ex) {
                    if (ShellDb2Helper.isTablespaceUnavailable(ex)) {
                        this.getInsertList().clear();
                        String tablespaceInfo = this.dbClient.describeUserTablespaces(this.schema);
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

    /**
     * 校验目标Schema
     *
     * @param content 参数
     * @return 是否满足条件
     */
    private boolean validateTargetSchema(String content) {
        try {
            boolean exists;
            try {
                exists = this.dbClient.existSchema(this.schema);
            } catch (Exception ex) {
                this.dbClient.resetServerConnection();
                exists = this.dbClient.existSchema(this.schema);
            }
            if (!exists) {
                String container = this.dbClient.selectCurrentContainer();
                String message = "Target schema \"" + this.schema + "\" does not exist in the current connection"
                        + (StringUtil.isBlank(container) ? "" : " (container: " + container + ")")
                        + ". Please check the connection Service Name (PDB) and reconnect before importing.";
                this.message(message);
                return false;
            }
        } catch (Exception ex) {
            this.message("Failed to validate target schema \"" + this.schema + "\": " + ex.getMessage());
            return false;
        }
        // 目标用户可能已被删除重建，丢弃缓存会话，避免 ORA-23362/ORA-01129
        this.dbClient.resetSchemaConnection(this.schema);
        if (content != null && CREATE_TYPE_PATTERN.matcher(content).find()
                && !this.dbClient.hasCreateTypePrivilege()) {
            this.message("Target schema \"" + this.schema + "\" needs the CREATE TYPE privilege before importing"
                    + " user-defined types. Please ask a DBA to run:"
                    + " GRANT CREATE TYPE TO \"" + this.schema + "\";");
            return false;
        }
        return true;
    }

    /**
     * 按 DB2 脚本规则拆分脚本。
     *
     * @param script 参数
     */
    public static List<String> splitDb2Sql(String script) {
        return SqlUtil.split(script, SqlDatabase.DB2);
    }

    @Override
    public void doBatchInsert(List<String> list, boolean parallel) throws Exception {
        try {
            int result = this.dbClient.insertBatch(this.getDbName(), this.getSchema(), list, parallel);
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

