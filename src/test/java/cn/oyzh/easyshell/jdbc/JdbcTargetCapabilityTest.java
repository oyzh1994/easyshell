package cn.oyzh.easyshell.jdbc;

import cn.oyzh.easyshell.db.query.ShellQueryTarget;
import cn.oyzh.easyshell.db.query.ShellQueryTargets;
import cn.oyzh.easyshell.db.record.ShellRecordTarget;
import cn.oyzh.easyshell.db.record.ShellRecordTargets;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.jdbc.object.JdbcSchema;
import cn.oyzh.easyshell.trees.jdbc.ShellJdbcTreeView;
import cn.oyzh.easyshell.trees.jdbc.schema.ShellJdbcSchemaTreeItem;
import cn.oyzh.easyshell.trees.jdbc.table.ShellJdbcTableTreeItem;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.table.DBTableBase;
import org.junit.BeforeClass;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 通用 JDBC 目标能力位测试。
 * <p>
 * 通用 JDBC 兼容模式已提供通用导入/导出适配器：记录页导入/导出按钮与查询结果导出按钮应可见，
 * 点击后由 JdbcDataAdapter 的通用处理器完成导出/导入。
 *
 * @author oyzh
 * @since 2026-12-20
 */
public class JdbcTargetCapabilityTest {

    /**
     * 树视图依赖 JavaFX 控件，先启动 toolkit
     */
    @BeforeClass
    public static void startToolkit() {
        JavaFxToolkitSupport.ensureStarted();
    }

    /**
     * 查询结果目标提供导出能力。
     */
    @Test
    public void queryTargetSupportsExport() {
        JdbcSchema schema = new JdbcSchema("demo", "public");
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.JDBC);
        ShellJdbcTreeView treeView = new ShellJdbcTreeView();
        treeView.setClient(new ShellJdbcClient(connect));
        ShellJdbcSchemaTreeItem item = new ShellJdbcSchemaTreeItem(schema, treeView);
        ShellQueryTarget target = ShellQueryTargets.of(item);
        assertNotNull("JDBC 模式节点应生成查询目标", target);
        assertTrue("通用 JDBC 查询结果应显示导出入口", target.exportable());
    }

    /**
     * 记录页目标提供导入/导出能力。
     */
    @Test
    public void recordTargetSupportsImportExport() {
        DBTable table = new DBTableBase(DBDialect.JDBC);
        table.setDbName("demo");
        table.setSchema("public");
        table.setName("t_user");
        // 树节点的方言从树视图客户端解析，这里挂一个未连接的通用 JDBC 客户端即可
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.JDBC);
        ShellJdbcTreeView treeView = new ShellJdbcTreeView();
        treeView.setClient(new ShellJdbcClient(connect));
        ShellJdbcTableTreeItem item = new ShellJdbcTableTreeItem(table, treeView);
        ShellRecordTarget target = ShellRecordTargets.of(item);
        assertNotNull("JDBC 表节点应生成记录目标", target);
        assertTrue("通用 JDBC 记录页应显示导入/导出入口", target.importExport());
    }
}
