package cn.oyzh.easyshell.db.type;

import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.type.DBTypeDefinition;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * 重命名类型失败时的回滚保护测试。
 */
public class ShellTypeRenameSafetyTest {

    /**
     * 创建新类型失败后必须用原定义恢复旧类型，避免类型丢失。
     */
    @Test
    public void renameRestoresOriginalTypeWhenCreateFails() {
        List<List<String>> executions = new ArrayList<>();
        int[] callCount = {0};
        ShellTypeTarget target = new ShellTypeTarget() {
            @Override
            public DBDialect getDialect() {
                return DBDialect.ORACLE;
            }

            @Override
            public String connectName() {
                return "local";
            }

            @Override
            public String typeScope() {
                return "DEMO";
            }

            @Override
            public List<? extends DBTypeDefinition> selectTypes() {
                return List.of();
            }

            @Override
            public String showCreateType(String typeName) {
                return "CREATE TYPE OLD_TYPE AS OBJECT (CITY VARCHAR2(100))";
            }

            @Override
            public void executeTypeSql(List<String> sqlList) {
                executions.add(sqlList);
                if (callCount[0]++ == 0) {
                    throw new IllegalStateException("create new type failed");
                }
            }

            @Override
            public boolean existType(String typeName) {
                return false;
            }

            @Override
            public void dropType(String typeName, String objectType) {
            }

            @Override
            public DBTypeDefinition newType() {
                return null;
            }

            @Override
            public void reloadTypes() {
            }
        };

        try {
            target.renameType("OLD_TYPE", "NEW_TYPE", "OBJECT");
            fail("rename should fail");
        } catch (ShellException ex) {
            assertTrue(ex.getMessage(), ex.getMessage().contains("OLD_TYPE -> NEW_TYPE"));
        }

        assertEquals(2, executions.size());
        assertTrue(executions.get(0).get(0).contains("NEW_TYPE"));
        assertEquals("CREATE TYPE OLD_TYPE AS OBJECT (CITY VARCHAR2(100))", executions.get(1).get(0));
    }
}
