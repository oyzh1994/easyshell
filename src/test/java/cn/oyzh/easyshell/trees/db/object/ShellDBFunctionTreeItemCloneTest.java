package cn.oyzh.easyshell.trees.db.object;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.oracle.object.OracleFunction;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.trees.db.group.ShellDBFunctionsTreeItem;
import cn.oyzh.fx.db.param.DBFunctionSelectParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.routine.DBFunction;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 函数克隆后回读必须使用完整查询，保证挂到树上的对象带返回值等详情。
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class ShellDBFunctionTreeItemCloneTest {

    @Test
    public void cloneReloadUsesFullParam() {
        JavaFxToolkitSupport.ensureStarted();
        TestClient client = new TestClient();
        OracleFunction original = new OracleFunction();
        original.setName("F1");
        TestItem item = new TestItem(original, client);

        item.doCloneFunction();

        assertNotNull(client.cloneParam);
        assertNotNull("克隆后必须重新读取函数对象", client.selectParam);
        assertTrue("克隆后回读必须是 full 查询，否则树节点缺少返回值", client.selectParam.isFull());
        assertEquals(client.cloneParam.getNewName(), client.selectParam.getFunctionName());
    }

    /**
     * 只记录调用参数的 Oracle 客户端，不访问真实数据库。
     */
    private static class TestClient extends ShellOracleClient {

        private DBRenameParam cloneParam;

        private DBFunctionSelectParam selectParam;

        TestClient() {
            super(new ShellConnect());
        }

        @Override
        public void cloneFunction(DBRenameParam entry) {
            this.cloneParam = entry;
        }

        @Override
        public OracleFunction selectFunction(DBFunctionSelectParam entry) {
            this.selectParam = entry;
            OracleFunction function = new OracleFunction();
            function.setName(entry.getFunctionName());
            function.setSchema(entry.getSchema());
            return function;
        }
    }

    /**
     * 只提供作用域信息的树节点，不依赖真实树视图。
     */
    private static class TestItem extends ShellDBFunctionTreeItem<TestClient> {

        private final TestClient client;

        TestItem(DBFunction value, TestClient client) {
            super(value, null);
            this.client = client;
        }

        @Override
        public TestClient client() {
            return this.client;
        }

        @Override
        public String dbName() {
            return "DB";
        }

        @Override
        public String schema() {
            return "DEMO";
        }

        @Override
        public ShellDBFunctionsTreeItem<TestClient> parent() {
            return null;
        }
    }
}
