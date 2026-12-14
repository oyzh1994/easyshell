package cn.oyzh.easyshell.qa.info;

import cn.oyzh.easyshell.db.info.ShellInfoDatabase;
import cn.oyzh.easyshell.db.info.ShellInfoDefinition;
import cn.oyzh.easyshell.db.info.ShellInfoIndex;
import cn.oyzh.easyshell.db.info.ShellInfoSequence;
import cn.oyzh.easyshell.db.info.ShellInfoTable;
import cn.oyzh.easyshell.db.info.ShellInfoTrigger;
import cn.oyzh.easyshell.db.info.ShellInfoType;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import cn.oyzh.fx.db.DBDialect;

import java.util.function.Supplier;
import cn.oyzh.easyshell.qa.component.ComponentTestSupport;

import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.runOnFx;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 对象信息页冒烟测试公共脚手架。
 * <p>
 * 通过真实树节点反射调用 {@code loadXxxInfo}（信息窗口的数据源），
 * 在真实客户端连库的前提下验证各类型信息数据能被正确装配，
 * 而不是只做结构/数据形状的静态断言。信息加载是只读操作，不改变库状态。
 *
 * @author oyzh
 * @since 2026-12-13
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public final class InfoSmokeSupport {

    private InfoSmokeSupport() {
    }

    /** 在 FX 线程反射加载信息数据（节点方法可能是 protected/private）。 */
    public static <T> T loadInfo(Object treeItem, String method) throws Exception {
        AtomicRef<T> ref = new AtomicRef<>();
        runOnFx(() -> {
            ref.value = loadInfoDirect(treeItem, method);
            return null;
        });
        return ref.value;
    }

    /** 调用方已在 FX 线程时直接反射加载，避免嵌套 runOnFx 造成死锁。 */
    public static <T> T loadInfoDirect(Object treeItem, String method) throws Exception {
        return (T) ComponentTestSupport.invoke(treeItem, method);
    }

    private static final class AtomicRef<T> {
        T value;
    }

    /** 断言定义类信息数据（视图/函数/过程/事件）合理。 */
    public static void assertDefinition(DbDriver d, CoverageMatrix matrix, String id,
                                        String scenario, String title, String expectedName,
                                        Supplier<ShellInfoDefinition> loader) {
        ScenarioAssert.check(d, matrix, scenario, title, () -> {
            ShellInfoDefinition data = loader.get();
            assertNotNull("信息数据不应为 null", data);
            assertTrue("信息名称应为 " + expectedName + "，实际=" + data.getName(),
                    expectedName.equalsIgnoreCase(data.getName()));
            assertTrue("方言应正确: " + data.getDialect(), data.getDialect() != null);
            // 定义类对象至少应有定义或 DDL 之一，冒烟验证信息非空壳
            assertTrue("定义与 DDL 不应同时为空: " + expectedName,
                    data.hasDefinition() || data.hasCreateDefinition());
        });
    }

    /** 断言表信息数据合理。 */
    public static void assertTable(DbDriver d, CoverageMatrix matrix, String id,
                                   String scenario, String title, String expectedName,
                                   Supplier<ShellInfoTable> loader) {
        ScenarioAssert.check(d, matrix, scenario, title, () -> {
            ShellInfoTable data = loader.get();
            assertNotNull("表信息不应为 null", data);
            assertTrue("表名应为 " + expectedName + "，实际=" + data.getName(),
                    expectedName.equalsIgnoreCase(data.getName()));
            assertTrue("方言应正确", data.getDialect() != null);
            assertTrue("表信息应含 DDL 或注释等实际内容: " + expectedName,
                    data.hasCreateDefinition() || data.hasComment() || data.hasEngine()
                            || data.hasType() || data.hasTableSpace());
        });
    }

    /** 断言序列信息数据合理。 */
    public static void assertSequence(DbDriver d, CoverageMatrix matrix, String id,
                                      String scenario, String title, String expectedName,
                                      Supplier<ShellInfoSequence> loader) {
        ScenarioAssert.check(d, matrix, scenario, title, () -> {
            ShellInfoSequence data = loader.get();
            assertNotNull("序列信息不应为 null", data);
            assertTrue("序列名应为 " + expectedName + "，实际=" + data.getName(),
                    expectedName.equalsIgnoreCase(data.getName()));
            assertTrue("序列应含 DDL 或范围信息: " + expectedName,
                    data.hasCreateDefinition() || data.hasMinVal() || data.hasMaxVal()
                            || data.hasIncrementBy() || data.hasCurrentVal());
        });
    }

    /** 断言索引信息数据合理。 */
    public static void assertIndex(DbDriver d, CoverageMatrix matrix, String id,
                                   String scenario, String title, String expectedName,
                                   Supplier<ShellInfoIndex> loader) {
        ScenarioAssert.check(d, matrix, scenario, title, () -> {
            ShellInfoIndex data = loader.get();
            assertNotNull("索引信息不应为 null", data);
            assertTrue("索引名应为 " + expectedName + "，实际=" + data.getName(),
                    expectedName.equalsIgnoreCase(data.getName()));
            assertTrue("索引应含表名或列等实际内容: " + expectedName,
                    data.hasTableName() || data.hasColumns() || data.hasType()
                            || data.hasCreateDefinition());
        });
    }

    /** 断言触发器信息数据合理。 */
    public static void assertTrigger(DbDriver d, CoverageMatrix matrix, String id,
                                     String scenario, String title, String expectedName,
                                     Supplier<ShellInfoTrigger> loader) {
        ScenarioAssert.check(d, matrix, scenario, title, () -> {
            ShellInfoTrigger data = loader.get();
            assertNotNull("触发器信息不应为 null", data);
            assertTrue("触发器名应为 " + expectedName + "，实际=" + data.getName(),
                    expectedName.equalsIgnoreCase(data.getName()));
            assertTrue("触发器应含定义等实际内容: " + expectedName,
                    data.hasDefinition() || data.hasCreateDefinition() || data.hasPolicy());
        });
    }

    /** 断言类型信息数据合理。 */
    public static void assertType(DbDriver d, CoverageMatrix matrix, String id,
                                  String scenario, String title, String expectedName,
                                  Supplier<ShellInfoType> loader) {
        ScenarioAssert.check(d, matrix, scenario, title, () -> {
            ShellInfoType data = loader.get();
            assertNotNull("类型信息不应为 null", data);
            assertTrue("类型名应为 " + expectedName + "，实际=" + data.getName(),
                    expectedName.equalsIgnoreCase(data.getName()));
            assertTrue("类型应含定义等实际内容: " + expectedName,
                    data.hasDefinition() || data.hasCreateDefinition() || data.hasObjectType());
        });
    }

    /** 断言数据库信息数据合理。 */
    public static void assertDatabase(DbDriver d, CoverageMatrix matrix, String id,
                                      String scenario, String title, String expectedName,
                                      Supplier<ShellInfoDatabase> loader) {
        ScenarioAssert.check(d, matrix, scenario, title, () -> {
            ShellInfoDatabase data = loader.get();
            assertNotNull("数据库信息不应为 null", data);
            assertTrue("数据库名应为 " + expectedName + "，实际=" + data.getName(),
                    expectedName.equalsIgnoreCase(data.getName()));
            assertTrue("方言应正确", data.getDialect() != null);
        });
    }

    public static void finish(CoverageMatrix matrix) {
        System.out.println(matrix.render());
        org.junit.Assert.assertFalse("对象信息冒烟存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
    }
}
