package cn.oyzh.easyshell.db.param;

import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 查询参数架构测试。
 * <p>
 * 各数据库的 *Select*Param 统一收敛到 {@code cn.oyzh.easyshell.db.param} 下的
 * {@code Shell<类型>SelectParam}，统一同时提供库名称与模式名称字段；旧参数类整体保留为注释。
 *
 * @author oyzh
 * @since 2026-12-02
 */
public class ShellDBParamArchitectureTest {

    /**
     * 统一参数类
     */
    private static final List<String> PARAMS = List.of(
            "ShellTableSelectParam", "ShellViewSelectParam", "ShellColumnSelectParam",
            "ShellFunctionSelectParam", "ShellProcedureSelectParam", "ShellEventSelectParam",
            "ShellSequenceSelectParam", "ShellTriggerSelectParam", "ShellIndexSelectParam",
            "ShellTypeSelectParam", "ShellRecordSelectParam");

    /**
     * 旧参数类的类型后缀
     */
    private static final List<String> OLD_SUFFIXES = List.of(
            "SelectTableParam", "SelectViewParam", "SelectColumnParam", "SelectFunctionParam",
            "SelectProcedureParam", "SelectEventParam", "SelectSequenceParam", "SelectTriggerParam",
            "SelectRecordParam");

    /**
     * 统一参数类目录
     */
    private static final Path PARAM_DIR = Path.of("src/main/java/cn/oyzh/easyshell/db/param");

    /**
     * 收集旧参数类文件
     *
     * @return 文件列表
     */
    private List<Path> oldParamFiles() {
        List<Path> files = new ArrayList<>();
        Path root = Path.of("src/main/java/cn/oyzh/easyshell");
        try (Stream<Path> stream = Files.walk(root, 3)) {
            for (Path item : stream.filter(Files::isRegularFile).toList()) {
                String name = item.getFileName().toString();
                if (!name.endsWith("Param.java") || item.getParent().equals(PARAM_DIR)) {
                    continue;
                }
                if (name.startsWith("ShellSelect")) {
                    files.add(item);
                    continue;
                }
                for (String suffix : OLD_SUFFIXES) {
                    if (name.endsWith(suffix + ".java")) {
                        files.add(item);
                        break;
                    }
                }
            }
        } catch (Exception ex) {
            throw new RuntimeException(ex);
        }
        return files;
    }

    /**
     * 统一参数类齐备，且同时包含库名称与模式名称
     */
    @Test
    public void paramsAreUnified() throws Exception {
        for (String param : PARAMS) {
            Path file = PARAM_DIR.resolve(param + ".java");
            assertTrue(file.toString(), Files.exists(file));
            String content = Files.readString(file);
            assertTrue(param + " 缺少 dbName", content.contains("private String dbName;"));
            assertTrue(param + " 缺少 schema", content.contains("private String schema;"));
        }
    }

    /**
     * 旧参数类已全文注释
     */
    @Test
    public void oldParamsAreCommented() {
        List<Path> files = oldParamFiles();
        assertTrue("未找到旧参数类", files.size() >= 71);
        for (Path file : files) {
            List<String> lines;
            try {
                lines = Files.readAllLines(file);
            } catch (Exception ex) {
                throw new RuntimeException(ex);
            }
            assertFalse(file.toString(), lines.isEmpty());
            for (String line : lines) {
                if (!line.isBlank()) {
                    assertTrue(file + " 未注释：" + line, line.trim().startsWith("//"));
                }
            }
        }
    }

    /**
     * 业务代码不再引用旧参数类
     */
    @Test
    public void noOldParamReferences() throws Exception {
        List<Path> olds = oldParamFiles();
        List<String> names = new ArrayList<>();
        for (Path file : olds) {
            names.add(file.getFileName().toString().replace(".java", ""));
        }
        Path root = Path.of("src");
        try (Stream<Path> stream = Files.walk(root)) {
            for (Path item : stream.filter(Files::isRegularFile)
                    .filter(p -> p.toString().endsWith(".java"))
                    .filter(p -> !olds.contains(p))
                    .toList()) {
                for (String line : Files.readAllLines(item)) {
                    String trimmed = line.trim();
                    if (trimmed.startsWith("//") || trimmed.startsWith("*")) {
                        continue;
                    }
                    for (String name : names) {
                        assertFalse(item + " 仍引用旧参数类：" + name, trimmed.contains(name));
                    }
                }
            }
        }
    }

    /**
     * 记录查询参数按方言保留字段与主键类型
     */
    @Test
    public void recordParamKeepsDialectTypes() throws Exception {
        String content = Files.readString(PARAM_DIR.resolve("ShellRecordSelectParam.java"));
        assertTrue(content.contains("class ShellRecordSelectParam<C extends DBColumn, K>"));
        assertTrue(content.contains("List<C> getColumns()"));
        assertTrue(content.contains("K getPrimaryKey()"));
    }

    /**
     * 索引、触发器、类型参数保留作用域访问器，兼容既有调用
     */
    @Test
    public void scopeAccessorsAreKept() throws Exception {
        for (String param : List.of("ShellIndexSelectParam", "ShellTriggerSelectParam", "ShellTypeSelectParam")) {
            String content = Files.readString(PARAM_DIR.resolve(param + ".java"));
            assertTrue(param + " 缺少 getScope", content.contains("public String getScope()"));
            assertTrue(param + " 缺少 setScope", content.contains("public void setScope(String scope)"));
        }
    }

    /**
     * 各方言 RecordPrimaryKey 均继承公共主键基类
     */
    @Test
    public void recordPrimaryKeysExtendUnifiedBase() throws Exception {
        List<String> dialects = List.of("dameng", "db2", "h2", "mariadb", "mysql",
                "oracle", "postgresql", "sqlite", "sqlserver");
        for (String dialect : dialects) {
            String prefix = dialect.equals("db2") ? "Db2" : dialect.equals("dameng") ? "Dameng"
                    : dialect.equals("sqlite") ? "SQLite" : dialect.substring(0, 1).toUpperCase() + dialect.substring(1);
            Path file = Path.of("src/main/java/cn/oyzh/easyshell", dialect, "record",
                    prefix + "RecordPrimaryKey.java");
            assertTrue(file.toString(), Files.exists(file));
            String content = Files.readString(file);
            assertTrue(file + " 未继承 DBRecordPrimaryKey",
                    content.contains("extends DBRecordPrimaryKey<"));
        }
    }

    /**
     * 各方言 create/alert 参数保留类名并继承统一基类
     */
    @Test
    public void createAlertParamsExtendUnifiedBase() throws Exception {
        // 对象类型 -> (统一基类前缀, 涉及的方言前缀列表)
        List<String> dialects = List.of("dameng", "db2", "h2", "mariadb", "mysql",
                "oracle", "postgresql", "sqlite", "sqlserver");
        // 简单参数：方言 -> 类型
        List<String[]> simples = List.of(
                new String[]{"function", "Function", "dameng,db2,mariadb,mysql,oracle,postgresql,sqlite,sqlserver"},
                new String[]{"procedure", "Procedure", "dameng,db2,mariadb,mysql,oracle,postgresql,sqlserver"},
                new String[]{"view", "View", String.join(",", dialects)},
                new String[]{"sequence", "Sequence", "dameng,db2,oracle,postgresql,sqlserver"});
        for (String[] simple : simples) {
            String kind = simple[0];
            String suffix = simple[1];
            for (String dialect : simple[2].split(",")) {
                String prefix = dialectPrefix(dialect);
                for (String op : List.of("Create", "Alert")) {
                    Path file = Path.of("src/main/java/cn/oyzh/easyshell", dialect, kind,
                            prefix + op + suffix + "Param.java");
                    assertTrue(file.toString(), Files.exists(file));
                    String content = Files.readString(file);
                    assertTrue(file + " 未继承统一基类",
                            content.contains("extends Shell" + suffix + op + "Param<"));
                }
            }
        }
        // 表参数：9 个方言均有 create 与 alert
        for (String dialect : dialects) {
            String prefix = dialectPrefix(dialect);
            for (String op : List.of("Create", "Alert")) {
                Path file = Path.of("src/main/java/cn/oyzh/easyshell", dialect, "table",
                        prefix + op + "TableParam.java");
                assertTrue(file.toString(), Files.exists(file));
                String content = Files.readString(file);
                assertTrue(file + " 未继承统一基类",
                        content.contains("extends ShellTable" + op + "Param<"));
            }
        }
        // 统一基类齐备
        for (String base : List.of("ShellTableCreateParam", "ShellTableAlertParam",
                "ShellFunctionCreateParam", "ShellFunctionAlertParam",
                "ShellProcedureCreateParam", "ShellProcedureAlertParam",
                "ShellViewCreateParam", "ShellViewAlertParam",
                "ShellSequenceCreateParam", "ShellSequenceAlertParam")) {
            assertTrue(PARAM_DIR.resolve(base + ".java").toString(), Files.exists(PARAM_DIR.resolve(base + ".java")));
        }
    }

    /**
     * 各方言记录操作参数保留类名并继承统一基类，H2/SQLite 保留默认库名
     */
    @Test
    public void recordParamsExtendUnifiedBase() throws Exception {
        List<String> dialects = List.of("dameng", "db2", "h2", "mariadb", "mysql",
                "oracle", "postgresql", "sqlite", "sqlserver");
        for (String dialect : dialects) {
            String prefix = dialectPrefix(dialect);
            for (String op : List.of("Delete", "Insert", "Update")) {
                Path file = Path.of("src/main/java/cn/oyzh/easyshell", dialect, "record",
                        prefix + op + "RecordParam.java");
                assertTrue(file.toString(), Files.exists(file));
                String content = Files.readString(file);
                assertTrue(file + " 未继承统一基类",
                        content.contains("extends ShellRecord" + op + "Param<"));
                if (List.of("h2", "sqlite").contains(dialect)) {
                    assertTrue(file + " 缺少默认库名 main", content.contains("setDbName(\"main\")"));
                }
            }
        }
        for (String base : List.of("ShellRecordDeleteParam", "ShellRecordInsertParam", "ShellRecordUpdateParam")) {
            assertTrue(PARAM_DIR.resolve(base + ".java").toString(), Files.exists(PARAM_DIR.resolve(base + ".java")));
        }
    }

    /**
     * 方言对应的类名前缀
     *
     * @param dialect 方言
     * @return 前缀
     */
    private String dialectPrefix(String dialect) {
        return switch (dialect) {
            case "dameng" -> "Dameng";
            case "db2" -> "Db2";
            case "sqlite" -> "SQLite";
            default -> dialect.substring(0, 1).toUpperCase() + dialect.substring(1);
        };
    }
}
