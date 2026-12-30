package cn.oyzh.easyshell.db;

import cn.oyzh.easyshell.dameng.object.DamengIndex;
import cn.oyzh.easyshell.iris.object.IrisIndex;
import cn.oyzh.easyshell.oracle.object.OracleIndex;
import cn.oyzh.easyshell.postgresql.object.PostgresqlIndex;
import cn.oyzh.easyshell.sqlserver.object.SqlServerIndex;
import cn.oyzh.fx.db.index.DBIndex;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 索引必填校验测试。
 *
 * @author oyzh
 * @since 2026-12-10
 */
public class IndexValidationTest {

    /**
     * 设计页不展示索引类型的方言，名称与字段齐全即通过校验
     */
    @Test
    public void indexesWithoutTypeColumnValidateByNameAndColumns() {
        assertValid(new PostgresqlIndex());
        assertValid(new OracleIndex());
        assertValid(new SqlServerIndex());
        assertValid(new DamengIndex());
        assertValid(new IrisIndex());
    }

    /**
     * 缺少字段仍应校验失败
     */
    @Test
    public void indexWithoutColumnsIsStillInvalid() {
        PostgresqlIndex index = new PostgresqlIndex();
        index.setName("idx_user_name");
        assertTrue(index.isInvalid());
    }

    /**
     * Oracle 索引目录查询必须用集合型 LEFT JOIN 过滤主键/唯一约束索引。
     * 相关子查询 NOT EXISTS 在 11g 全模式扫描会退化到数十秒，曾导致索引矩阵假卡死。
     */
    @Test
    public void oracleIndexQueriesUseSetBasedConstraintFilter() throws Exception {
        String source = Files.readString(Path.of(
                "src/main/java/cn/oyzh/easyshell/oracle/ShellOracleClient.java"));
        String[][] methods = {
                {"public List<OracleIndex> indexes(String database, String schema, String tableName)",
                        "    public void renameView(DBRenameParam entry)"},
                {"public List<OracleIndex> selectIndexes(DBIndexSelectParam param)",
                        "    public OracleIndex selectIndex(String database, String schema, String indexName)"}
        };
        for (String[] method : methods) {
            String signature = method[0];
            int start = source.indexOf(signature);
            assertTrue("未找到方法: " + signature, start >= 0);
            int end = source.indexOf(method[1], start + signature.length());
            assertTrue("未找到方法边界: " + method[1], end > start);
            String body = source.substring(start, end);
            assertTrue(signature + " 应使用 LEFT JOIN ALL_CONSTRAINTS",
                    body.contains("LEFT JOIN") && body.contains("ALL_CONSTRAINTS P"));
            assertFalse(signature + " 不应回退到相关子查询 NOT EXISTS",
                    body.contains("NOT EXISTS"));
        }
    }

    /**
     * 构造有效索引并断言通过校验
     *
     * @param index 索引
     */
    private static void assertValid(DBIndex index) {
        index.setName("idx_user_name");
        index.addColumn("user_name");
        assertFalse(index.getClass().getSimpleName(), index.isInvalid());
    }
}
