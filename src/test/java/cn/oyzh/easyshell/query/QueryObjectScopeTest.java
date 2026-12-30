package cn.oyzh.easyshell.query;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * 查询对象的库与模式作用域测试。
 * <p>
 * 查询对象保存时记录数据库与模式两个字段，查询时按两者匹配；
 * 两层结构数据库（MySQL / Oracle 等）没有库维度，数据库名称即模式名称。
 *
 * @author oyzh
 * @since 2026-12-03
 */
public class QueryObjectScopeTest {

    /**
     * 查询对象定义文件
     */
    private static final Path QUERY = Path.of("src/main/java/cn/oyzh/easyshell/domain/ShellQuery.java");

    /**
     * 查询存储定义文件
     */
    private static final Path STORE = Path.of("src/main/java/cn/oyzh/easyshell/store/ShellQueryStore.java");

    /**
     * 查询目标定义文件
     */
    private static final Path TARGETS = Path.of("src/main/java/cn/oyzh/easyshell/db/query/ShellQueryTargets.java");

    /**
     * 查询分组节点定义文件
     */
    private static final Path GROUP = Path.of("src/main/java/cn/oyzh/easyshell/trees/db/object/ShellDBQueriesTreeItem.java");

    /**
     * 读取源码
     *
     * @param path 路径
     */
    private String source(Path path) throws Exception {
        return Files.readString(path, StandardCharsets.UTF_8);
    }

    /**
     * 截取指定分支的代码片段
     *
     * @param source 源码
     * @param start  分支起始标记
     * @param end    下一个分支起始标记
     * @return 分支代码
     */
    private String branch(String source, String start, String end) {
        int from = source.indexOf(start);
        int to = source.indexOf(end, from + start.length());
        assertTrue("未找到分支: " + start, from >= 0);
        assertTrue("未找到分支结束标记: " + end, to > from);
        return source.substring(from, to);
    }

    /**
     * 统计出现次数
     *
     * @param text 文本
     * @param token 令牌
     */
    private int count(String text, String token) {
        // 架构断言只看有效代码：整段保留的旧实现注释不参与计数。
        String active = text.replaceAll("(?m)^\\s*//.*$", "");
        int count = 0;
        int index = 0;
        while ((index = active.indexOf(token, index)) >= 0) {
            count++;
            index += token.length();
        }
        return count;
    }

    /**
     * 查询对象CarriesSchema字段
     *
     * @throws Exception 异常
     */
    @Test
    public void queryObjectCarriesSchemaField() throws Exception {
        String source = this.source(QUERY);
        assertTrue("查询对象缺少模式字段", source.contains("private String schema;"));
        assertTrue("查询对象缺少模式读写方法", source.contains("getSchema()") && source.contains("setSchema("));
    }

    /**
     * 执行storeQueriesBy数据库Schema处理
     *
     * @throws Exception 异常
     */
    @Test
    public void storeQueriesByDatabaseAndSchema() throws Exception {
        String source = this.source(STORE);
        assertTrue("存储缺少库+模式查询方法", source.contains("list(String iid, String dbName, String schema)"));
        String method = this.branch(source, "public List<ShellQuery> list(String iid, String dbName, String schema)",
                "public boolean replace(ShellQuery model)");
        // 模式为空时按两层结构处理，只按库名过滤
        assertTrue("库+模式查询缺少模式条件", method.contains("QueryParam.of(\"schema\", schema)"));
        assertTrue("库+模式查询缺少库条件", method.contains("QueryParam.of(\"dbName\", dbName)"));
    }

    /**
     * 执行组节点LoadsQueriesBy作用域处理
     *
     * @throws Exception 异常
     */
    @Test
    public void groupNodeLoadsQueriesByScope() throws Exception {
        String source = this.source(GROUP);
        assertTrue("查询分组节点未按作用域查询", source.contains("this.queryDatabase(), this.querySchema()"));
        // 两层结构默认没有模式：querySchema 沿父链取模式维度，库节点的 schema() 返回 null
        assertTrue("两层结构应默认无模式", source.contains("return parent == null ? null : parent.schema();")
                || source.contains("return null;"));
        assertTrue("Firebird 等单作用域节点应回退模式名作为库名",
                source.contains("String dbName = parent.dbName();"));
        assertTrue("单作用域节点应以作用域名作为库名查询",
                source.contains("return dbName != null ? dbName : parent.schema();"));
        assertTrue("Firebird 等单作用域节点查询时不应再按模式字段过滤",
                source.contains("if (parent == null || parent.dbName() == null) {"));
    }

    /**
     * 执行three级别Dialects保存数据库Schema处理
     *
     * @throws Exception 异常
     */
    @Test
    public void threeLevelDialectsSaveDatabaseAndSchema() throws Exception {
        String source = this.source(TARGETS);
        String pg = this.branch(source,
                "if (source instanceof ShellPostgresqlSchemaTreeItem item)",
                "if (source instanceof ShellSqlServerSchemaTreeItem item)");
        assertTrue("PostgreSQL保存查询缺少库名", pg.contains("query.setDbName(item.dbName());"));
        assertTrue("PostgreSQL保存查询缺少模式名", pg.contains("query.setSchema(item.schema());"));
        String sqlServer = this.branch(source,
                "if (source instanceof ShellSqlServerSchemaTreeItem item)",
                "if (source instanceof ShellMysqlDatabaseTreeItem item)");
        assertTrue("SqlServer保存查询缺少库名", sqlServer.contains("query.setDbName(item.dbName());"));
        assertTrue("SqlServer保存查询缺少模式名", sqlServer.contains("query.setSchema(item.schema());"));
    }

    /**
     * 执行two级别DialectsTreat数据库名称AsSchema处理
     *
     * @throws Exception 异常
     */
    @Test
    public void twoLevelDialectsTreatDatabaseNameAsSchema() throws Exception {
        String source = this.source(TARGETS);
        // 两层结构的方言不单独记录模式；H2 单库多模式，查询已改为按「库+模式」存储。
        assertEquals("不单设模式的方言调用数量不符（含 Dolt、Firebird、Access）", 14, this.count(source, "query.setSchema(null);"));
        String h2 = this.branch(source,
                "if (source instanceof ShellH2SchemaTreeItem item)",
                "if (source instanceof ShellSqliteRootTreeItem item)");
        assertTrue("H2 模式节点应直接构建查询目标",
                h2.contains("h2Target(item, item.parent(), item.dbName(), item.schema())"));
        assertTrue("H2 根节点应复用同一查询目标构建逻辑",
                h2.contains("h2Target(item, item, item.dbName(), item.schema())"));
        assertTrue("H2保存查询缺少库名", source.contains("query.setDbName(dbName);"));
        assertTrue("H2保存查询缺少模式名", source.contains("query.setSchema(schema);"));
        String mysql = this.branch(source,
                "if (source instanceof ShellMysqlDatabaseTreeItem item)",
                "if (source instanceof ShellMariadbDatabaseTreeItem item)");
        assertTrue("MySQL保存查询缺少库名", mysql.contains("query.setDbName(item.dbName());"));
        String firebird = this.branch(source,
                "if (source instanceof ShellFirebirdSchemaTreeItem item)",
                "if (source instanceof ShellSqliteRootTreeItem item)");
        assertTrue("Firebird保存查询缺少库名", firebird.contains("query.setDbName(item.schema());"));
        assertTrue("Firebird为两级结构，不应单独保存模式", firebird.contains("query.setSchema(null);"));
    }
}
