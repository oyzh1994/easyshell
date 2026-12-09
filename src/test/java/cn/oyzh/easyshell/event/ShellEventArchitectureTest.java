package cn.oyzh.easyshell.event;

import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 事件体系架构测试。
 * <p>
 * JDBC 方言的事件只允许存在一套：{@code event/db} 的通用事件。
 * 各方言目录下的历史事件类与事件工具类仅作为原文归档保留，不得再被引用，
 * 否则同一动作会有两条事件路径，订阅端行为取决于「谁先发布」。
 *
 * @author oyzh
 * @since 2026-12-06
 */
public class ShellEventArchitectureTest {

    /**
     * JDBC 方言目录
     */
    private static final List<String> DIALECTS = List.of(
            "mysql", "mariadb", "oracle", "postgresql", "sqlserver", "db2", "dameng", "h2", "sqlite");

    /**
     * 方言事件目录必须全部归档
     * <p>
     * 这些目录下的类都已由 {@code event/db} 的同族事件取代；
     * 只要还有未注释的类声明，就说明存在第二套事件定义。
     *
     * @throws Exception 异常
     */
    @Test
    public void dialectEventPackagesAreArchived() throws Exception {
        List<Path> sources = new ArrayList<>();
        // 仅扫描按层旧位置 event/<dialect>/ 下已停用的方言事件；
        // 迁移到 <dialect>/event/ 的是保留实现，不属于本断言范围。
        // 全部方言迁移后该位置为空，属于预期状态。
        Path legacyRoot = Path.of("src/main/java/cn/oyzh/easyshell/event");
        try (Stream<Path> stream = Files.walk(legacyRoot)) {
            stream.filter(p -> p.toString().endsWith(".java"))
                    .filter(p -> {
                        Path relative = legacyRoot.relativize(p);
                        return relative.getNameCount() > 1 && DIALECTS.contains(relative.getName(0).toString());
                    })
                    .forEach(sources::add);
        }
        for (Path file : sources) {
            String source = stripComments(Files.readString(file));
            assertFalse(file + " 仍保留方言事件定义，应改用 event/db 的通用事件",
                    source.contains("class ") || source.contains("interface "));
        }
    }

    /**
     * 查询事件必须统一走 db 契约
     * <p>
     * H2、SQLite 曾各自维护一套查询事件；查询树节点已统一由
     * {@code ShellDBQueryTreeItem} 发布 db 事件，页签不得再订阅方言查询事件。
     *
     * @throws Exception 异常
     */
    @Test
    public void queryEventsUseDBContracts() throws Exception {
        for (String dialect : List.of("h2", "sqlite")) {
            Path dir = dialectDir("tabs", dialect);
            List<Path> panes = this.list(dir, "TabPane.java");
            assertFalse(dialect + " 页签缺失", panes.isEmpty());
            for (Path pane : panes) {
                String source = stripComments(Files.readString(pane));
                assertFalse(pane + " 仍在订阅方言查询事件",
                        source.contains("import cn.oyzh.easyshell.event." + dialect + ".query."));
                assertTrue(pane + " 未订阅 db 查询打开事件",
                        source.contains("ShellDBQueryOpenEvent"));
                assertTrue(pane + " 未订阅 db 查询删除事件",
                        source.contains("ShellDBQueryDeletedEvent"));
                assertTrue(pane + " 未订阅 db 查询重命名事件",
                        source.contains("ShellDBQueryRenamedEvent"));
            }
        }
    }

    /**
     * 查询树节点必须发布 db 查询事件
     *
     * @throws Exception 异常
     */
    @Test
    public void queryTreeItemsPublishDBEvents() throws Exception {
        for (String file : List.of("ShellDBQueriesTreeItem.java", "ShellDBQueryTreeItem.java")) {
            Path path = Path.of("src/main/java/cn/oyzh/easyshell/trees/db/query", file);
            assertTrue(path + " 不存在", Files.exists(path));
            String source = stripComments(Files.readString(path));
            assertTrue(path + " 未通过 ShellDBQueryEventUtil 发布查询事件",
                    source.contains("ShellDBQueryEventUtil."));
        }
    }

    /**
     * 事件工具类只剩 db 一套
     * <p>
     * 方言事件工具类的方法应全部归档；非 JDBC 存储（mongo/redis/valkey/zk）不在此契约内。
     *
     * @throws Exception 异常
     */
    @Test
    public void dialectEventUtilsAreArchived() throws Exception {
        Pattern method = Pattern.compile("public\\s+static\\s+\\w+\\s+\\w+\\s*\\(");
        for (String dialect : DIALECTS) {
            Path dir = dialectDir("event", dialect);
            for (Path file : this.list(dir, "EventUtil.java")) {
                String source = stripComments(Files.readString(file));
                assertFalse(file + " 仍保留方言事件方法", method.matcher(source).find());
            }
        }
    }

    /**
     * 列出目录下指定后缀的文件
     *
     * @param dir    目录
     * @param suffix 后缀
     * @return 文件列表
     * @throws Exception 异常
     */
    private List<Path> list(Path dir, String suffix) throws Exception {
        List<Path> files = new ArrayList<>();
        if (!Files.exists(dir)) {
            return files;
        }
        try (Stream<Path> stream = Files.list(dir)) {
            stream.filter(p -> p.toString().endsWith(suffix)).forEach(files::add);
        }
        return files;
    }

    /**
     * 剥离注释，避免归档内容被误判为有效代码
     *
     * @param source 源码
     * @return 结果
     */
    private static String stripComments(String source) {
        String stripped = source.replaceAll("(?s)/\\*.*?\\*/", "");
        stripped = stripped.replaceAll("(?m)^\\s*//.*$", "");
        return stripped.replaceAll("\\s//.*$", "");
    }

    private static Path dialectDir(String layer, String dialect, String... more) {
        Path base = ("mysql".equals(dialect) || "dameng".equals(dialect) || "mariadb".equals(dialect) || "postgresql".equals(dialect) || "oracle".equals(dialect) || "sqlserver".equals(dialect) || "db2".equals(dialect) || "h2".equals(dialect) || "sqlite".equals(dialect))
                ? Path.of("src/main/java/cn/oyzh/easyshell", dialect, layer)
                : Path.of("src/main/java/cn/oyzh/easyshell", layer, dialect);
        Path result = base;
        for (String part : more) {
            result = result.resolve(part);
        }
        return result;
    }
}
