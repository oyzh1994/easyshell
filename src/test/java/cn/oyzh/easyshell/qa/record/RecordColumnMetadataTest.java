package cn.oyzh.easyshell.qa.record;

import cn.oyzh.easyshell.dameng.object.DamengColumn;
import cn.oyzh.easyshell.db2.object.Db2Column;
import cn.oyzh.easyshell.hsqldb.object.HsqldbColumn;
import cn.oyzh.easyshell.h2.object.H2Column;
import cn.oyzh.easyshell.kingbase.object.KingbaseColumn;
import cn.oyzh.easyshell.mariadb.object.MariadbColumn;
import cn.oyzh.easyshell.mysql.object.MysqlColumn;
import cn.oyzh.easyshell.oracle.object.OracleColumn;
import cn.oyzh.easyshell.opengauss.object.OpenGaussColumn;
import cn.oyzh.easyshell.postgresql.object.PostgresqlColumn;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.sqlite.object.SQLiteColumn;
import cn.oyzh.easyshell.sqlserver.object.SqlServerColumn;
import cn.oyzh.easyshell.util.db.ShellDBNodeUtil;
import cn.oyzh.fx.db.column.DBColumn;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 9 个 SQL 方言字段对象的元数据标记与字段信息标签一致性测试。
 *
 * <p>记录页字段信息弹窗直接消费这些标记；主键、自增、生成列、虚拟列任一漏标都会
 * 让用户看到错误列信息，或让生成列被误当成可写普通列。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class RecordColumnMetadataTest {

    @BeforeClass
    public static void startJavaFx() {
        JavaFxToolkitSupport.ensureStarted();
    }

    /**
     * 所有方言字段对象的标记必须一致。
     */
    @Test
    public void allSqlDialectColumnsExposeCorrectMetadata() {
        Map<String, DBColumn> columns = new LinkedHashMap<>();
        columns.put("mysql", new MysqlColumn());
        columns.put("mariadb", new MariadbColumn());
        columns.put("dameng", new DamengColumn());
        columns.put("db2", new Db2Column());
        columns.put("oracle", new OracleColumn());
        columns.put("postgresql", new PostgresqlColumn());
        columns.put("opengauss", new OpenGaussColumn());
        columns.put("kingbase", new KingbaseColumn());
        columns.put("sqlserver", new SqlServerColumn());
        columns.put("h2", new H2Column());
        columns.put("hsqldb", new HsqldbColumn());
        columns.put("sqlite", new SQLiteColumn());

        for (Map.Entry<String, DBColumn> entry : columns.entrySet()) {
            DBColumn column = entry.getValue();
            String dialect = entry.getKey();
            column.setName("QA_FLAG");
            column.setPrimaryKey(true);
            column.setAutoIncrement(true);
            column.setGenerated(true);
            column.setGeneratedExpression("1 + 1");
            column.setGeneratedStorage("VIRTUAL");
            column.setVirtual(true);

            assertTrue(dialect + " 主键标记丢失", column.isPrimaryKey());
            assertTrue(dialect + " 自增标记丢失", column.isAutoIncrement());
            assertTrue(dialect + " 生成列标记丢失", column.isGenerated());
            assertTrue(dialect + " 虚拟列标记丢失", column.isVirtual());
            assertFalse(dialect + " 生成列不应可写", column.isDmlWritable());

            List<String> styles = RecordFx.onFx(() -> ShellDBNodeUtil.generateTags(column).stream()
                    .flatMap(label -> label.getStyleClass().stream())
                    .toList());
            assertTrue(dialect + " 缺少主键标签", styles.contains("tag_primaryKey"));
            assertTrue(dialect + " 缺少自增标签", styles.contains("tag_autoIncrement"));
            assertTrue(dialect + " 缺少生成列标签", styles.contains("tag_generated"));
            assertTrue(dialect + " 缺少虚拟列标签", styles.contains("tag_virtual"));
        }
    }
}
