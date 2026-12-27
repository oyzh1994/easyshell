package cn.oyzh.easyshell.db.type;

import cn.oyzh.easyshell.db.ShellTargetTestClient;
import cn.oyzh.fx.db.DBException;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.type.DBType;
import cn.oyzh.fx.db.type.DBTypeBase;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * 重命名类型失败时的保护测试。
 *
 * @author oyzh
 * @since 2026-11-30
 */
public class ShellTypeRenameSafetyTest {

    /**
     * 改名创建新类型失败时，旧类型不能被删除。
     */
    @Test
    public void renameKeepsOriginalTypeWhenCreateFails() {
        List<List<String>> executions = new ArrayList<>();
        List<String> drops = new ArrayList<>();
        ShellTargetTestClient client = new ShellTargetTestClient(DBDialect.ORACLE);
        client.typeDefinition = object -> "CREATE TYPE OLD_TYPE AS OBJECT (CITY VARCHAR2(100))";
        client.typeDropper = type -> drops.add("DROP " + type.getName());
        client.sqlExecutor = (database, schema, sqlList) -> {
            executions.add(sqlList);
            throw new IllegalStateException("create new type failed");
        };
        ShellTypeTarget target = new ShellTypeTarget() {
            @Override
            public DBDialect getDialect() {
                return DBDialect.ORACLE;
            }

            @Override
            public ShellTargetTestClient client() {
                return client;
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
            public String typeDbName() {
                return null;
            }

            @Override
            public List<? extends DBType> selectTypes() {
                return List.of();
            }

            @Override
            public String showCreateType(String typeName) {
                return "CREATE TYPE OLD_TYPE AS OBJECT (CITY VARCHAR2(100))";
            }

            @Override
            public void executeTypeSql(List<String> sqlList) {
            }

            @Override
            public boolean existType(String typeName) {
                return false;
            }

            @Override
            public void dropType(String typeName, String objectType) {
            }

            @Override
            public DBType newType() {
                return new DBTypeBase(DBDialect.ORACLE);
            }

            @Override
            public void reloadTypes() {
            }
        };

        try {
            target.renameType("OLD_TYPE", "NEW_TYPE", "OBJECT");
            fail("rename should fail");
        } catch (DBException ex) {
            assertTrue(ex.getMessage(), ex.getMessage().contains("original object is untouched"));
        }

        assertEquals(1, executions.size());
        assertTrue(executions.get(0).get(0).contains("NEW_TYPE"));
        assertTrue("创建失败时不能删除原类型", drops.isEmpty());
    }
}
