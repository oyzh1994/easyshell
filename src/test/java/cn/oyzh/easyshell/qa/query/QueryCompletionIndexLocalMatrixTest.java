package cn.oyzh.easyshell.qa.query;

import cn.oyzh.easyshell.derby.ShellDerbyClient;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.h2.ShellH2Client;
import cn.oyzh.easyshell.hsqldb.ShellHsqldbClient;
import cn.oyzh.easyshell.query.hsqldb.ShellHsqldbQueryUtil;
import cn.oyzh.easyshell.qa.driver.HsqldbDriver;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.qa.driver.DerbyDriver;
import cn.oyzh.easyshell.qa.driver.H2Driver;
import cn.oyzh.easyshell.qa.driver.SqliteDriver;
import cn.oyzh.easyshell.query.h2.ShellH2QueryUtil;
import cn.oyzh.easyshell.query.derby.ShellDerbyQueryUtil;
import cn.oyzh.easyshell.query.sqlite.ShellSqliteQueryUtil;
import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.Set;
import java.util.UUID;

import static org.junit.Assert.assertFalse;

/**
 * 查询补全索引组合矩阵（本地 H2 / SQLite）。
 *
 * <p>从真实方言 client 执行 DDL、调用真实 QueryUtil 的加载/刷新入口，回读索引断言对象出现/消失，
 * 覆盖新增删除表/视图、SQL DDL 全量刷新、重复激活幂等、特殊字符名、连接隔离与并发刷新压力。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class QueryCompletionIndexLocalMatrixTest {

    @BeforeClass
    public static void setUp() {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
    }

    @Test
    public void h2CompletionIndex() throws Throwable {
        this.run(new H2Driver());
    }

    @Test
    public void hsqldbCompletionIndex() throws Throwable {
        this.run(new HsqldbDriver());
    }

    @Test
    public void sqliteCompletionIndex() throws Throwable {
        this.run(new SqliteDriver());
    }

    @Test
    public void derbyCompletionIndex() throws Throwable {
        this.run(new DerbyDriver());
    }

    private void run(DbDriver driver) throws Throwable {
        driver.open();
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
        String seedTable = "qa_qci_" + suffix;
        String seedView = "qa_qci_v_" + suffix;
        CoverageMatrix matrix = new CoverageMatrix();
        try {
            QueryCompletionIndexSupport.Lane lane = this.lane(driver);
            QueryCompletionIndexSupport.run(driver, lane, matrix, suffix, seedTable, seedView);
        } finally {
            System.out.println(matrix.render());
            assertFalse(matrix.failureSummary(), matrix.hasFailure());
            driver.close();
        }
    }

    private QueryCompletionIndexSupport.Lane lane(DbDriver driver) {
        if ("h2".equals(driver.id())) {
            ShellH2Client client = (ShellH2Client) driver.client();
            String connectId = client.iid();
            return new QueryCompletionIndexSupport.Lane() {
                @Override
                public String id() {
                    return driver.id();
                }

                @Override
                public void activate() {
                    ShellH2QueryUtil.activateIndex(client);
                }

                @Override
                public void refreshIndex() {
                    ShellH2QueryUtil.refreshIndex(client);
                }

                @Override
                public void refreshTables() {
                    ShellH2QueryUtil.refreshTables(client);
                }

                @Override
                public void refreshViews() {
                    ShellH2QueryUtil.refreshViews(client);
                }

                @Override
                public void invalidateOtherScopes() {
                    ShellH2QueryUtil.invalidateOtherScopes(client);
                }

                @Override
                public boolean loaded() {
                    return ShellH2QueryUtil.index(connectId).isDatabasesLoaded()
                            && ShellH2QueryUtil.index(connectId).scopeOf(null).isLoaded();
                }

                @Override
                public Set<String> tables() {
                    return ShellH2QueryUtil.getTables(connectId);
                }

                @Override
                public Set<String> views() {
                    return ShellH2QueryUtil.getViews(connectId);
                }

                @Override
                public void execute(String sql) {
                    driver.execute(sql);
                }

                @Override
                public String qname(String name) {
                    return driver.quote(name);
                }

                @Override
                public Set<String> tablesForIsolatedConnect() {
                    // 用未使用的连接 id 读取，必然为空（连接隔离）
                    return ShellH2QueryUtil.getTables("qa-isolated-" + connectId);
                }
            };
        }
        if ("hsqldb".equals(driver.id())) {
            ShellHsqldbClient client = (ShellHsqldbClient) driver.client();
            String connectId = client.iid();
            return new QueryCompletionIndexSupport.Lane() {
                @Override
                public String id() {
                    return driver.id();
                }

                @Override
                public void activate() {
                    ShellHsqldbQueryUtil.activateIndex(client);
                }

                @Override
                public void refreshIndex() {
                    ShellHsqldbQueryUtil.refreshIndex(client);
                }

                @Override
                public void refreshTables() {
                    ShellHsqldbQueryUtil.refreshTables(client);
                }

                @Override
                public void refreshViews() {
                    ShellHsqldbQueryUtil.refreshViews(client);
                }

                @Override
                public void invalidateOtherScopes() {
                    ShellHsqldbQueryUtil.invalidateOtherScopes(client);
                }

                @Override
                public boolean loaded() {
                    return ShellHsqldbQueryUtil.index(connectId).isDatabasesLoaded()
                            && ShellHsqldbQueryUtil.index(connectId).scopeOf(null).isLoaded();
                }

                @Override
                public Set<String> tables() {
                    return ShellHsqldbQueryUtil.getTables(connectId);
                }

                @Override
                public Set<String> views() {
                    return ShellHsqldbQueryUtil.getViews(connectId);
                }

                @Override
                public void execute(String sql) {
                    driver.execute(sql);
                }

                @Override
                public String qname(String name) {
                    return driver.quote(name);
                }

                @Override
                public Set<String> tablesForIsolatedConnect() {
                    return ShellHsqldbQueryUtil.getTables("qa-isolated-" + connectId);
                }
            };
        }
        if ("derby".equals(driver.id())) {
            ShellDerbyClient client = (ShellDerbyClient) driver.client();
            String connectId = client.iid();
            return new QueryCompletionIndexSupport.Lane() {
                @Override
                public String id() {
                    return driver.id();
                }

                @Override
                public void activate() {
                    ShellDerbyQueryUtil.activateIndex(client);
                }

                @Override
                public void refreshIndex() {
                    ShellDerbyQueryUtil.refreshIndex(client);
                }

                @Override
                public void refreshTables() {
                    ShellDerbyQueryUtil.refreshTables(client);
                }

                @Override
                public void refreshViews() {
                    ShellDerbyQueryUtil.refreshViews(client);
                }

                @Override
                public void invalidateOtherScopes() {
                    ShellDerbyQueryUtil.invalidateOtherScopes(client);
                }

                @Override
                public boolean loaded() {
                    return ShellDerbyQueryUtil.index(connectId).isDatabasesLoaded()
                            && ShellDerbyQueryUtil.index(connectId).scopeOf(null).isLoaded();
                }

                @Override
                public Set<String> tables() {
                    return ShellDerbyQueryUtil.getTables(connectId);
                }

                @Override
                public Set<String> views() {
                    return ShellDerbyQueryUtil.getViews(connectId);
                }

                @Override
                public void execute(String sql) {
                    driver.execute(sql);
                }

                @Override
                public String qname(String name) {
                    return driver.quote(name);
                }

                @Override
                public Set<String> tablesForIsolatedConnect() {
                    return ShellDerbyQueryUtil.getTables("qa-isolated-" + connectId);
                }
            };
        }
        ShellSqliteClient client = (ShellSqliteClient) driver.client();
        String connectId = client.iid();
        return new QueryCompletionIndexSupport.Lane() {
            @Override
            public String id() {
                return driver.id();
            }

            @Override
            public void activate() {
                ShellSqliteQueryUtil.activateIndex(client);
            }

            @Override
            public void refreshIndex() {
                ShellSqliteQueryUtil.refreshIndex(client);
            }

            @Override
            public void refreshTables() {
                ShellSqliteQueryUtil.refreshTables(client);
            }

            @Override
            public void refreshViews() {
                ShellSqliteQueryUtil.refreshViews(client);
            }

            @Override
            public void invalidateOtherScopes() {
                ShellSqliteQueryUtil.invalidateOtherScopes(client);
            }

            @Override
            public boolean loaded() {
                return ShellSqliteQueryUtil.index(connectId).isDatabasesLoaded()
                        && ShellSqliteQueryUtil.index(connectId).scopeOf(null).isLoaded();
            }

            @Override
            public Set<String> tables() {
                return ShellSqliteQueryUtil.getTables(connectId);
            }

            @Override
            public Set<String> views() {
                return ShellSqliteQueryUtil.getViews(connectId);
            }

            @Override
            public void execute(String sql) {
                driver.execute(sql);
            }

            @Override
            public String qname(String name) {
                return driver.quote(name);
            }

            @Override
            public Set<String> tablesForIsolatedConnect() {
                return ShellSqliteQueryUtil.getTables("qa-isolated-" + connectId);
            }
        };
    }
}
