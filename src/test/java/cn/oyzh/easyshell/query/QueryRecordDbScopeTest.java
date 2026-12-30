package cn.oyzh.easyshell.query;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * 查询结果集编辑的库作用域测试。
 * <p>
 * 三层结构数据库（PostgreSQL / SqlServer）中，查询结果集的增删改查参数必须带上库名，
 * 否则在「非连接默认库」的模式下编辑记录会落到默认库的同名表上。
 *
 * @author oyzh
 * @since 2026-12-03
 */
public class QueryRecordDbScopeTest {

    /**
     * 查询目标定义文件
     */
    private static final Path TARGETS = Path.of("src/main/java/cn/oyzh/easyshell/db/query/ShellQueryTargets.java");

    /**
     * 读取源码
     */
    private String source() throws Exception {
        return Files.readString(TARGETS, StandardCharsets.UTF_8);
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
        Matcher matcher = Pattern.compile("(?<![A-Za-z0-9_$])" + Pattern.quote(token)).matcher(text);
        int count = 0;
        while (matcher.find()) {
            count++;
        }
        return count;
    }

    /**
     * 执行postgresql记录参数Carry数据库处理
     *
     * @throws Exception 异常
     */
    @Test
    public void postgresqlRecordParamsCarryDatabase() throws Exception {
        String branch = this.branch(this.source(),
                "if (source instanceof ShellPostgresqlSchemaTreeItem item)",
                "if (source instanceof ShellSqlServerSchemaTreeItem item)");
        // PostgreSQL、openGauss、Kingbase 三个兼容分支，每个分支的新增/修改/删除参数都必须带库名
        assertEquals("insert/update/delete 参数缺少 setDbName", 9, this.count(branch, "param.setDbName("));
        // 每个分支新增后回查、修改后回查两处查询参数同样必须带库名
        assertEquals("selectRecord 参数缺少 setDbName", 6, this.count(branch, "selectParam.setDbName("));
    }

    /**
     * 执行SQL服务端记录参数Carry数据库处理
     *
     * @throws Exception 异常
     */
    @Test
    public void sqlServerRecordParamsCarryDatabase() throws Exception {
        String branch = this.branch(this.source(),
                "if (source instanceof ShellSqlServerSchemaTreeItem item)",
                "if (source instanceof ShellIrisSchemaTreeItem item)");
        assertEquals("insert/update/delete 参数缺少 setDbName", 3, this.count(branch, "param.setDbName("));
        assertEquals("selectRecord 参数缺少 setDbName", 2, this.count(branch, "selectParam.setDbName("));
        String irisBranch = this.branch(this.source(),
                "if (source instanceof ShellIrisSchemaTreeItem item)",
                "if (source instanceof ShellMysqlDatabaseTreeItem item)");
        assertEquals("IRIS insert/update/delete 参数缺少 setDbName", 3, this.count(irisBranch, "param.setDbName("));
        assertEquals("IRIS selectRecord 参数缺少 setDbName", 2, this.count(irisBranch, "selectParam.setDbName("));
    }
}
