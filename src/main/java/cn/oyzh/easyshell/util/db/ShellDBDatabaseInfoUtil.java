package cn.oyzh.easyshell.util.db;

import cn.oyzh.easyshell.db.info.ShellInfoDatabase;
import cn.oyzh.easyshell.db2.object.Db2Database;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseDatabase;
import cn.oyzh.easyshell.tdengine.object.TdengineDatabase;
import cn.oyzh.easyshell.duckdb.object.DuckdbDatabase;
import cn.oyzh.easyshell.h2.object.H2Database;
import cn.oyzh.easyshell.hsqldb.object.HsqldbDatabase;
import cn.oyzh.easyshell.derby.object.DerbyDatabase;
import cn.oyzh.easyshell.mariadb.object.MariadbDatabase;
import cn.oyzh.easyshell.polardbx.object.PolardbxDatabase;
import cn.oyzh.easyshell.mysql.object.MysqlDatabase;
import cn.oyzh.easyshell.postgresql.object.PostgresqlDatabase;
import cn.oyzh.easyshell.opengauss.object.OpenGaussDatabase;
import cn.oyzh.easyshell.kingbase.object.KingbaseDatabase;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBDatabase;
import cn.oyzh.easyshell.sqlite.object.SQLiteDatabase;
import cn.oyzh.easyshell.sqlserver.object.SqlServerDatabase;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.object.DBObject;

import java.util.ArrayList;
import java.util.List;

/**
 * 数据库信息数据组装
 * <p>
 * 库节点创建时已经加载了方言数据库对象，信息页只做字段映射，
 * 不重复查询元数据；方言专有字段统一收进“其它属性”文本。
 *
 * @author oyzh
 * @since 2026-12-09
 */
public final class ShellDBDatabaseInfoUtil {

    /**
     * 由库节点对象组装信息数据
     *
     * @param dialect 数据库方言
     * @param name    数据库名称
     * @param object  库节点对象，允许为 null
     * @return 信息数据
     */
    public static ShellInfoDatabase of(DBDialect dialect, String name, DBObject object) {
        ShellInfoDatabase info = ShellInfoDatabase.of(dialect, name);
        if (object == null) {
            return info;
        }
        if (object instanceof MysqlDatabase mysql) {
            info.charset(mysql.getCharset()).collation(mysql.getCollation());
        } else if (object instanceof MariadbDatabase mariadb) {
            info.charset(mariadb.getCharset()).collation(mariadb.getCollation());
        } else if (object instanceof PolardbxDatabase polardbx) {
            info.charset(polardbx.getCharset()).collation(polardbx.getCollation());
        } else if (object instanceof PostgresqlDatabase postgres) {
            List<String> details = new ArrayList<>();
            append(details, "collate", postgres.getCollate());
            append(details, "ctype", postgres.getCtype());
            append(details, "template", postgres.isTemplate() ? "true" : null);
            info.owner(postgres.getOwner())
                    .encoding(postgres.getEncoding())
                    .comment(postgres.getComment())
                    .details(join(details));
        } else if (object instanceof OpenGaussDatabase opengauss) {
            List<String> details = new ArrayList<>();
            append(details, "collate", opengauss.getCollate());
            append(details, "ctype", opengauss.getCtype());
            append(details, "template", opengauss.isTemplate() ? "true" : null);
            info.owner(opengauss.getOwner())
                    .encoding(opengauss.getEncoding())
                    .comment(opengauss.getComment())
                    .details(join(details));
        } else if (object instanceof KingbaseDatabase kingbase) {
            List<String> details = new ArrayList<>();
            append(details, "collate", kingbase.getCollate());
            append(details, "ctype", kingbase.getCtype());
            append(details, "template", kingbase.isTemplate() ? "true" : null);
            info.owner(kingbase.getOwner())
                    .encoding(kingbase.getEncoding())
                    .comment(kingbase.getComment())
                    .details(join(details));
        } else if (object instanceof CockroachDBDatabase cockroachDB) {
            List<String> details = new ArrayList<>();
            append(details, "collate", cockroachDB.getCollate());
            append(details, "ctype", cockroachDB.getCtype());
            append(details, "template", cockroachDB.isTemplate() ? "true" : null);
            info.owner(cockroachDB.getOwner())
                    .encoding(cockroachDB.getEncoding())
                    .comment(cockroachDB.getComment())
                    .details(join(details));
        } else if (object instanceof SqlServerDatabase sqlServer) {
            info.owner(sqlServer.getOwner())
                    .collation(sqlServer.getCollation())
                    .comment(sqlServer.getComment());
        } else if (object instanceof Db2Database db2) {
            info.comment(db2.getComment()).details(join(detailsOf("instance", db2.getInstance())));
        } else if (object instanceof H2Database h2) {
            List<String> details = new ArrayList<>();
            append(details, "schema", h2.getSchema());
            append(details, "readOnly", h2.isReadOnly() ? "true" : null);
            append(details, "isolationLevel", h2.getIsolationLevel());
            info.version(h2.getVersion())
                    .product(h2.getProduct())
                    .filePath(h2.getFilePath())
                    .size(fileSize(h2.getFileSize()))
                    .user(h2.getUser())
                    .details(join(details));
        } else if (object instanceof HsqldbDatabase hsqldb) {
            List<String> details = new ArrayList<>();
            append(details, "schema", hsqldb.getSchema());
            append(details, "readOnly", hsqldb.isReadOnly() ? "true" : null);
            append(details, "isolationLevel", hsqldb.getIsolationLevel());
            info.version(hsqldb.getVersion())
                    .product(hsqldb.getProduct())
                    .filePath(hsqldb.getFilePath())
                    .size(fileSize(hsqldb.getFileSize()))
                    .user(hsqldb.getUser())
                    .details(join(details));
        } else if (object instanceof DerbyDatabase derby) {
            List<String> details = new ArrayList<>();
            append(details, "schema", derby.getSchema());
            append(details, "readOnly", derby.isReadOnly() ? "true" : null);
            append(details, "isolationLevel", derby.getIsolationLevel());
            info.version(derby.getVersion())
                    .product(derby.getProduct())
                    .filePath(derby.getFilePath())
                    .size(fileSize(derby.getFileSize()))
                    .user(derby.getUser())
                    .details(join(details));
        } else if (object instanceof SQLiteDatabase sqlite) {
            List<String> details = new ArrayList<>();
            append(details, "pageSize", sqlite.getPageSize() > 0 ? String.valueOf(sqlite.getPageSize()) : null);
            append(details, "pageCount", sqlite.getPageCount() > 0 ? String.valueOf(sqlite.getPageCount()) : null);
            append(details, "journalMode", sqlite.getJournalMode());
            append(details, "foreignKeys", sqlite.isForeignKeys() ? "true" : null);
            append(details, "synchronous", sqlite.getSynchronous());
            append(details, "readOnly", sqlite.isReadOnly() ? "true" : null);
            info.version(sqlite.getVersion())
                    .encoding(sqlite.getEncoding())
                    .filePath(sqlite.getFilePath())
                    .size(fileSize(sqlite.getFileSize()))
                    .details(join(details));
        } else if (object instanceof ClickhouseDatabase clickhouse) {
            List<String> details = new ArrayList<>();
            append(details, "comment", clickhouse.getComment());
            info.version(clickhouse.getVersion())
                    .details(join(details));
        } else if (object instanceof TdengineDatabase tdengine) {
            List<String> details = new ArrayList<>();
            append(details, "createTime", tdengine.getCreateTime());
            append(details, "keep", tdengine.getKeep());
            append(details, "duration", tdengine.getDuration());
            append(details, "vgroups", tdengine.getVgroups());
            append(details, "replica", tdengine.getReplica());
            append(details, "precision", tdengine.getPrecision());
            append(details, "status", tdengine.getStatus());
            info.details(join(details));
        } else if (object instanceof DuckdbDatabase duckdb) {
            List<String> details = new ArrayList<>();
            append(details, "readOnly", duckdb.isReadOnly() ? "true" : null);
            append(details, "memory", duckdb.isMemory() ? "true" : null);
            append(details, "timeZone", duckdb.getTimeZone());
            info.version(duckdb.getVersion())
                    .encoding(duckdb.getEncoding())
                    .filePath(duckdb.getFilePath())
                    .size(fileSize(duckdb.getFileSize()))
                    .details(join(details));
        }
        return info;
    }

    /**
     * 追加非空属性
     *
     * @param details 属性列表
     * @param key     属性名
     * @param value   属性值
     */
    private static void append(List<String> details, String key, String value) {
        if (value != null && !value.isBlank()) {
            details.add(key + ": " + value);
        }
    }

    /**
     * 单个属性列表
     *
     * @param key   属性名
     * @param value 属性值
     * @return 属性列表
     */
    private static List<String> detailsOf(String key, String value) {
        List<String> details = new ArrayList<>();
        append(details, key, value);
        return details;
    }

    /**
     * 拼接属性文本
     *
     * @param details 属性列表
     * @return 属性文本，无属性时返回 null
     */
    private static String join(List<String> details) {
        return details.isEmpty() ? null : String.join("\n", details);
    }

    /**
     * 文件大小转文本
     *
     * @param size 字节数
     * @return 文件大小，零值时返回 null
     */
    private static String fileSize(long size) {
        return size > 0 ? String.valueOf(size) : null;
    }

    /**
     * 私有构造
     */
    private ShellDBDatabaseInfoUtil() {
    }
}
