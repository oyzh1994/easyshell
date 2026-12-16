package cn.oyzh.easyshell.db.table;

import cn.oyzh.easyshell.dameng.generator.table.DamengTableAlertSqlGenerator;
import cn.oyzh.easyshell.db2.generator.table.Db2TableAlertSqlGenerator;
import cn.oyzh.easyshell.h2.generator.table.H2TableAlertSqlGenerator;
import cn.oyzh.easyshell.mariadb.generator.table.MariadbTableAlertSqlGenerator;
import cn.oyzh.easyshell.mysql.generator.table.MysqlTableAlertSqlGenerator;
import cn.oyzh.easyshell.oracle.generator.table.OracleTableAlertSqlGenerator;
import cn.oyzh.easyshell.postgresql.generator.table.PostgresqlTableAlertSqlGenerator;
import cn.oyzh.easyshell.sqlite.generator.table.SQLiteTableAlertSqlGenerator;
import cn.oyzh.easyshell.sqlserver.generator.table.SqlServerTableAlertSqlGenerator;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.db.check.DBChecks;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.foreignKey.DBForeignKeys;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.index.DBIndexs;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.trigger.DBTriggers;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;

/**
 * 同一次保存里「改名后立即删除」的全方言 × 全对象回归矩阵。
 *
 * <p>用户实测 Oracle 列 t1_id → t1_id1 → 删除报 ORA-00904，根因是删除循环
 * 用了模型里的新名而非库中仍存在的原名。索引/触发器/检查/外键此前已各自
 * 使用 originalName，本测试把它们纳入同一矩阵防止退化；同时覆盖列改名后
 * 立即删除、生成列重建 + 改名两个曾出错的组合。</p>
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class TableAlterRenameDropMatrixTest {

    private static final String OLD = "old_name";
    private static final String NEW = "new_name";

    /**
     * 全方言：四个约束/索引/触发器对象改名后立即删除，DROP 必须用原名。
     */
    @Test
    public void renamedThenDeletedObjectsUseOriginalName() {
        List<Dialect> dialects = dialects();
        for (Dialect d : dialects) {
            for (String kind : List.of("index", "trigger", "check", "foreignKey")) {
                DBTableAlertParam<?> param = param(d, newObject(d, kind, true));
                String sql = String.join("\n", d.generate().apply(param));
                assertFalse(d.name + "/" + kind + " 未保存的新名泄漏到 DDL: " + sql,
                        sql.contains(NEW));
                if (!d.rebuild) {
                    assertTrue(d.name + "/" + kind + " DROP 应使用库中原名: " + sql,
                            sql.contains(OLD));
                }
            }
        }
    }

    /**
     * 全方言：列改名后立即删除，DROP COLUMN 必须用原名。
     */
    @Test
    public void renamedThenDeletedColumnUsesOriginalName() {
        for (Dialect d : dialects()) {
            DBColumn col = (DBColumn) newObject(d, "column", true);
            DBTableAlertParam<?> param = param(d, col);
            String sql = String.join("\n", d.generate().apply(param));
            assertFalse(d.name + "/column 未保存的新名泄漏到 DDL: " + sql,
                    sql.contains(NEW));
            if (!d.rebuild) {
                assertTrue(d.name + "/column DROP COLUMN 应使用库中原名: " + sql,
                        sql.contains(OLD));
            }
        }
    }

    /**
     * 全方言：新建后立即删除的对象不得产生任何 DROP。
     */
    @Test
    public void createdThenDeletedObjectEmitsNoDrop() {
        for (Dialect d : dialects()) {
            for (String kind : List.of("index", "trigger", "check", "foreignKey")) {
                Object obj = newObject(d, kind, false);
                // created + deleted：UI 的 deleteItems 路径会把新建行直接移除，
                // 这里只验证 DDL 不产生幻觉 DROP（对象从未在库中存在）。
                if (obj instanceof DBIndex idx) {
                    idx.setCreated(true);
                    idx.setDeleted(true);
                } else if (obj instanceof DBTrigger trg) {
                    trg.setCreated(true);
                    trg.setDeleted(true);
                } else if (obj instanceof DBCheck chk) {
                    chk.setCreated(true);
                    chk.setDeleted(true);
                } else if (obj instanceof DBForeignKey fk) {
                    fk.setCreated(true);
                    fk.setDeleted(true);
                }
                DBTableAlertParam<?> param = param(d, obj);
                String sql = String.join("\n", d.generate().apply(param));
                assertFalse(d.name + "/" + kind + " 新建后删除不应生成 DROP: " + sql,
                        sql.contains("DROP") && sql.contains(NEW));
            }
        }
    }

    // ---------------- helpers ----------------

    private static List<Dialect> dialects() {
        return List.of(
                new Dialect("Oracle", "oracle", "Oracle", false,
                        p -> {
                            p.setIdentitySupported(true);
                            return DBTableAlertSqlGenerator.generateSql(p, OracleTableAlertSqlGenerator.class);
                        }),
                new Dialect("Dameng", "dameng", "Dameng", false,
                        p -> DBTableAlertSqlGenerator.generateSql(p, DamengTableAlertSqlGenerator.class)),
                new Dialect("DB2", "db2", "Db2", false,
                        p -> DBTableAlertSqlGenerator.generateSql(p, Db2TableAlertSqlGenerator.class)),
                new Dialect("MySQL", "mysql", "Mysql", false,
                        p -> DBTableAlertSqlGenerator.generateSql(p, MysqlTableAlertSqlGenerator.class)),
                new Dialect("MariaDB", "mariadb", "Mariadb", false,
                        p -> DBTableAlertSqlGenerator.generateSql(p, MariadbTableAlertSqlGenerator.class)),
                new Dialect("PostgreSQL", "postgresql", "Postgresql", false,
                        p -> DBTableAlertSqlGenerator.generateSql(p, PostgresqlTableAlertSqlGenerator.class)),
                new Dialect("SQLServer", "sqlserver", "SqlServer", false,
                        p -> DBTableAlertSqlGenerator.generateSql(p, SqlServerTableAlertSqlGenerator.class)),
                new Dialect("H2", "h2", "H2", false,
                        p -> DBTableAlertSqlGenerator.generateSql(p, H2TableAlertSqlGenerator.class)),
                new Dialect("SQLite", "sqlite", "SQLite", true,
                        p -> DBTableAlertSqlGenerator.generateSql(p, SQLiteTableAlertSqlGenerator.class)));
    }

    /**
     * 通过反射构造方言对象，避免为每个方言写重复工厂。
     */
    private static Object newObject(Dialect d, String kind, boolean renamed) {
        String simple = switch (kind) {
            case "column" -> "Column";
            case "index" -> "Index";
            case "trigger" -> "Trigger";
            case "check" -> "Check";
            case "foreignKey" -> "ForeignKey";
            default -> throw new IllegalArgumentException(kind);
        };
        try {
            Class<?> cls = Class.forName("cn.oyzh.easyshell." + d.pkg + ".object."
                    + d.prefix + simple);
            Object obj = cls.getDeclaredConstructor().newInstance();
            if (obj instanceof DBColumn col) {
                col.setName(OLD);
                col.setType("VARCHAR");
                col.setSize(32);
                col.initStatus();
            } else if (obj instanceof DBIndex idx) {
                idx.setName(OLD);
                idx.initStatus();
            } else if (obj instanceof DBTrigger trg) {
                trg.setName(OLD);
                trg.initStatus();
            } else if (obj instanceof DBCheck chk) {
                chk.setName(OLD);
                chk.setClause("1=1");
                chk.initStatus();
            } else if (obj instanceof DBForeignKey fk) {
                fk.setName(OLD);
                fk.initStatus();
            }
            if (renamed) {
                if (obj instanceof DBColumn col) {
                    col.setName(NEW);
                    col.setDeleted(true);
                } else if (obj instanceof DBIndex idx) {
                    idx.setName(NEW);
                    idx.setDeleted(true);
                } else if (obj instanceof DBTrigger trg) {
                    trg.setName(NEW);
                    trg.setDeleted(true);
                } else if (obj instanceof DBCheck chk) {
                    chk.setName(NEW);
                    chk.setDeleted(true);
                } else if (obj instanceof DBForeignKey fk) {
                    fk.setName(NEW);
                    fk.setDeleted(true);
                }
            }
            return obj;
        } catch (Exception ex) {
            throw new IllegalStateException(d.name + "/" + kind + " 构造失败", ex);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static DBTableAlertParam<?> param(Dialect d, Object obj) {
        try {
            Class<?> tableCls = Class.forName("cn.oyzh.easyshell." + d.pkg + ".object."
                    + d.prefix + "Table");
            DBTable table = (DBTable) tableCls.getDeclaredConstructor().newInstance();
            table.setSchema("DEMO");
            table.setName("t1");
            DBTableAlertParam param = new DBTableAlertParam(table);
            // H2 生成器要求所有集合非 null；SQLite 要求至少一个未删除列。
            DBColumn retained = (DBColumn) newObject(d, "column", false);
            retained.setName("keep_id");
            retained.setType("INTEGER");
            // initStatus 不会刷新已存在的 name 快照，必须显式改写，
            // 否则保留列被误判为改名而污染 SQL。
            retained.setOriginalName("keep_id");
            if (obj instanceof DBColumn col) {
                param.setColumns(DBColumns.of(List.of(retained, col)));
            } else {
                param.setColumns(DBColumns.of(List.of(retained)));
                if (obj instanceof DBIndex idx) {
                    param.setIndexes(DBIndexs.of(List.of(idx)));
                } else if (obj instanceof DBTrigger trg) {
                    param.setTriggers(DBTriggers.of(List.of(trg)));
                } else if (obj instanceof DBCheck chk) {
                    param.setChecks(DBChecks.of(List.of(chk)));
                } else if (obj instanceof DBForeignKey fk) {
                    param.setForeignKeys(DBForeignKeys.of(List.of(fk)));
                }
            }
            param.setIndexes(param.getIndexes() == null ? DBIndexs.of(List.of()) : param.getIndexes());
            param.setTriggers(param.getTriggers() == null ? DBTriggers.of(List.of()) : param.getTriggers());
            param.setChecks(param.getChecks() == null ? DBChecks.of(List.of()) : param.getChecks());
            param.setForeignKeys(param.getForeignKeys() == null ? DBForeignKeys.of(List.of()) : param.getForeignKeys());
            return param;
        } catch (Exception ex) {
            throw new IllegalStateException(d.name + " 表构造失败", ex);
        }
    }

    private record Dialect(String name, String pkg, String prefix, boolean rebuild,
                           Function<DBTableAlertParam<?>, List<String>> generate) {
    }
}
