package cn.oyzh.easyshell.qa.query;

import cn.oyzh.easyshell.db.query.ShellQueryTarget;
import cn.oyzh.easyshell.db.query.ShellQueryTargets;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.derby.ShellDerbyClient;
import cn.oyzh.easyshell.qa.driver.DerbyDriver;
import cn.oyzh.easyshell.qa.driver.H2Driver;
import cn.oyzh.easyshell.qa.driver.SqliteDriver;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.derby.ShellDerbyTreeView;
import cn.oyzh.easyshell.trees.derby.root.ShellDerbyRootTreeItem;
import cn.oyzh.easyshell.trees.h2.ShellH2TreeView;
import cn.oyzh.easyshell.trees.h2.root.ShellH2RootTreeItem;
import cn.oyzh.easyshell.trees.sqlite.ShellSqliteTreeView;
import cn.oyzh.easyshell.trees.sqlite.root.ShellSqliteRootTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.UUID;
import cn.oyzh.easyshell.h2.ShellH2Client;
import cn.oyzh.easyshell.hsqldb.ShellHsqldbClient;
import cn.oyzh.easyshell.qa.driver.HsqldbDriver;
import cn.oyzh.easyshell.trees.hsqldb.ShellHsqldbTreeView;
import cn.oyzh.easyshell.trees.hsqldb.root.ShellHsqldbRootTreeItem;
import cn.oyzh.easyshell.sqlite.ShellSqliteClient;

import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.runOnFx;
import static org.junit.Assert.assertFalse;

/**
 * 查询执行完整矩阵（本地 H2 / SQLite）。
 *
 * <p>从真实方言 client.executeSql 与真实查询页目标入口覆盖执行、结果 tab 判定、
 * 美化、执行计划、结果记录增删改；目标树节点按真实 UI 方式构造。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class QueryExecutionLocalMatrixTest {

    @BeforeClass
    public static void setUp() {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
    }

    @Test
    public void h2QueryExecution() throws Throwable {
        this.run(new H2Driver());
    }

    @Test
    public void hsqldbQueryExecution() throws Throwable {
        this.run(new HsqldbDriver());
    }

    @Test
    public void sqliteQueryExecution() throws Throwable {
        this.run(new SqliteDriver());
    }

    @Test
    public void derbyQueryExecution() throws Throwable {
        this.run(new DerbyDriver());
    }

    private void run(DbDriver driver) throws Throwable {
        driver.open();
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
        CoverageMatrix matrix = new CoverageMatrix();
        try {
            ShellQueryTarget target = this.buildTarget(driver);
            QueryExecutionSupport.run(driver, target, matrix, driver.schema(), suffix);
        } finally {
            System.out.println(matrix.render());
            assertFalse(matrix.failureSummary(), matrix.hasFailure());
            driver.close();
        }
    }

    /**
     * 按真实 UI 方式构造查询页目标。
     */
    private ShellQueryTarget buildTarget(DbDriver driver) throws Throwable {
        return runOnFx(() -> {
            RichTreeView treeView;
            ShellDBTreeItem root;
            if ("h2".equals(driver.id())) {
                ShellH2TreeView h2View = new ShellH2TreeView();
                h2View.setClient((ShellH2Client) driver.client());
                root = new ShellH2RootTreeItem(h2View);
                treeView = h2View;
            } else if ("hsqldb".equals(driver.id())) {
                ShellHsqldbTreeView hsqldbView = new ShellHsqldbTreeView();
                hsqldbView.setClient((ShellHsqldbClient) driver.client());
                root = new ShellHsqldbRootTreeItem(hsqldbView);
                treeView = hsqldbView;
            } else if ("derby".equals(driver.id())) {
                ShellDerbyTreeView derbyView = new ShellDerbyTreeView();
                derbyView.setClient((ShellDerbyClient) driver.client());
                root = new ShellDerbyRootTreeItem(derbyView);
                treeView = derbyView;
            } else {
                ShellSqliteTreeView sqliteView = new ShellSqliteTreeView();
                sqliteView.setClient((ShellSqliteClient) driver.client());
                root = new ShellSqliteRootTreeItem(sqliteView);
                treeView = sqliteView;
            }
            treeView.root().addChild(root);
            return ShellQueryTargets.of(root);
        });
    }
}
