package cn.oyzh.easyshell.llm.tool;

import dev.langchain4j.agent.tool.ToolSpecification;
import dev.langchain4j.agent.tool.ToolSpecifications;
import org.junit.Test;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * 验证 9 个 JDBC LLMTools 薄壳类经抽象基类改造后，
 * langchain4j 仍能扫描到继承链上标注 @Tool 的全部方法，
 * 且工具名前缀与工具集合保持稳定。
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class JdbcLLMToolsAbstractionTest {

    /**
     * 各薄壳类 -> 期望的工具名前缀与最小工具数量
     */
    private static final Object[][] CASES = {
            {"cn.oyzh.easyshell.mysql.ShellMysqlLLMTools", "mysql", 12},
            {"cn.oyzh.easyshell.mariadb.ShellMariadbLLMTools", "mariadb", 12},
            {"cn.oyzh.easyshell.postgresql.ShellPostgresqlLLMTools", "postgresql", 12},
            {"cn.oyzh.easyshell.oracle.ShellOracleLLMTools", "oracle", 12},
            {"cn.oyzh.easyshell.sqlserver.ShellSqlServerLLMTools", "sqlserver", 12},
            {"cn.oyzh.easyshell.db2.ShellDb2LLMTools", "db2", 12},
            {"cn.oyzh.easyshell.dameng.ShellDamengLLMTools", "dameng", 12},
            {"cn.oyzh.easyshell.sqlite.ShellSqliteLLMTools", "sqlite", 10},
            {"cn.oyzh.easyshell.h2.ShellH2LLMTools", "h2", 10},
            {"cn.oyzh.easyshell.hsqldb.ShellHsqldbLLMTools", "hsqldb", 10},
    };

    /**
     * 执行inheritedToolAnnotationsAreDiscovered处理
     */
    @Test
    public void inheritedToolAnnotationsAreDiscovered() throws Exception {
        for (Object[] item : CASES) {
            String className = (String) item[0];
            String prefix = (String) item[1];
            int minCount = (Integer) item[2];
            Object tools = Class.forName(className).getDeclaredConstructor().newInstance();

            List<ToolSpecification> specs = ToolSpecifications.toolSpecificationsFrom(tools);
            ToolSpecifications.validateSpecifications(specs);
            assertTrue(className + " 扫描到的工具数不足: " + specs.size(), specs.size() >= minCount);

            Set<String> names = specs.stream().map(ToolSpecification::name).collect(Collectors.toSet());
            assertEquals(className + " 存在重复工具名", specs.size(), names.size());
            for (String name : names) {
                assertTrue(className + " 工具名前缀异常: " + name, name.startsWith(prefix + "_"));
            }
        }
    }

    /**
     * 执行thinShellsInheritAbstractBase处理
     */
    @Test
    public void thinShellsInheritAbstractBase() throws Exception {
        Class<?> base = AbstractJdbcLLMTools.class;
        for (Object[] item : CASES) {
            Class<?> clazz = Class.forName((String) item[0]);
            assertTrue(clazz.getSimpleName() + " 未继承 AbstractJdbcLLMTools", base.isAssignableFrom(clazz));
        }
    }
}
