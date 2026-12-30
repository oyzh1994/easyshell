package cn.oyzh.easyshell.qa;

import cn.oyzh.easyshell.db.ShellDdlHelper;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.util.DBUtil;
import org.junit.AfterClass;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static cn.oyzh.easyshell.qa.scenario.ScenarioAssert.check;
import static cn.oyzh.easyshell.qa.scenario.ScenarioAssert.skip;
import static org.junit.Assert.assertFalse;

/**
 * 克隆名称边界矩阵。
 *
 * <p>UI 过去直接用 {@code name + DBUtil.genCloneName()} 生成克隆名，Oracle 11g 上
 * 长表名/触发器名会 ORA-00972。这里对全部架构在设计的 SQL 方言锁定长度与唯一性，
 * 并断言树节点确实改用方言安全命名。</p>
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class CloneNameBoundaryMatrixTest {

    private static final CoverageMatrix MATRIX = new CoverageMatrix();

    @AfterClass
    public static void finish() {
        System.out.println(MATRIX.render("克隆名称边界矩阵"));
        assertFalse("存在失败: " + MATRIX.failureSummary(), MATRIX.hasFailure());
    }

    @Test
    public void allDialectsKeepCloneNameWithinIdentifierLimit() {
        // 期望值独立于被测实现硬编码，避免实现把上限改大后测试自证全绿。
        Map<DBDialect, Integer> limits = Map.ofEntries(
                Map.entry(DBDialect.ORACLE, 30), Map.entry(DBDialect.POSTGRESQL, 63),
                Map.entry(DBDialect.MYSQL, 64), Map.entry(DBDialect.MARIADB, 64),
                Map.entry(DBDialect.TIDB, 64), Map.entry(DBDialect.GREATSQL, 64), Map.entry(DBDialect.DOLT, 64),
                Map.entry(DBDialect.SQLSERVER, 128), Map.entry(DBDialect.DB2, 128),
                Map.entry(DBDialect.DAMENG, 128), Map.entry(DBDialect.IRIS, 128), Map.entry(DBDialect.H2, 255),
                Map.entry(DBDialect.SQLITE, 255));
        for (Map.Entry<DBDialect, Integer> entry : limits.entrySet()) {
            DBDialect dialect = entry.getKey();
            int expectedLimit = entry.getValue();
            check(dialect.name(), MATRIX, "clone-name-length", "长对象名克隆后不超过方言上限", () -> {
                String suffix = DBUtil.genCloneName();
                String name = "QA_" + "LONG_OBJECT_NAME_".repeat(20);
                String cloneName = ShellDdlHelper.cloneObjectName(name, suffix, dialect);
                org.junit.Assert.assertEquals("方言上限被意外修改: " + dialect,
                        expectedLimit, ShellDdlHelper.maxIdentifierLength(dialect));
                org.junit.Assert.assertTrue("克隆名超限: " + cloneName,
                        cloneName.length() <= expectedLimit);
                org.junit.Assert.assertFalse("克隆名不应等于原名", cloneName.equalsIgnoreCase(name));
            });
        }
    }

    @Test
    public void truncatedNamesKeepDistinctHash() {
        check("GLOBAL", MATRIX, "clone-name-uniqueness", "长名截断后仍能区分不同对象", () -> {
            String suffix = DBUtil.genCloneName();
            String first = "QA_" + "SAME_PREFIX_".repeat(20) + "_AAA";
            String second = "QA_" + "SAME_PREFIX_".repeat(20) + "_BBB";
            String firstClone = ShellDdlHelper.cloneObjectName(first, suffix, DBDialect.ORACLE);
            String secondClone = ShellDdlHelper.cloneObjectName(second, suffix, DBDialect.ORACLE);
            org.junit.Assert.assertFalse("不同长对象截成了相同克隆名: " + firstClone,
                    firstClone.equalsIgnoreCase(secondClone));
        });
    }

    @Test
    public void treeItemsUseDialectAwareCloneNames() {
        List<String> files = List.of(
                "ShellDBTriggerTreeItem.java", "ShellDBTypeTreeItem.java", "ShellDBIndexTreeItem.java",
                "ShellDBFunctionTreeItem.java", "ShellDBProcedureTreeItem.java",
                "ShellDBSequenceTreeItem.java", "ShellDBEventTreeItem.java",
                "ShellDBViewTreeItem.java", "ShellDBTableTreeItem.java");
        for (String file : files) {
            Path path = Path.of("src", "main", "java", "cn", "oyzh", "easyshell",
                    "trees", "db", "object", file);
            if (!Files.exists(path)) {
                skip(file, MATRIX, "ui-clone-wiring", "源码不存在，无法静态断言", "工作目录不含源码树");
                continue;
            }
            check(file, MATRIX, "ui-clone-wiring", "克隆入口使用方言安全命名", () -> {
                try {
                    String source = Files.readString(path);
                    org.junit.Assert.assertTrue("未接入方言安全克隆命名: " + file,
                            source.contains("ShellDdlHelper.cloneObjectName"));
                    org.junit.Assert.assertFalse("仍保留无长度约束的裸拼接: " + file,
                            source.contains("+ DBUtil.genCloneName()"));
                } catch (Exception ex) {
                    throw new AssertionError("读取源码失败: " + file, ex);
                }
            });
        }
    }
}
