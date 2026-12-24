package cn.oyzh.easyshell.db;

import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.db.event.DBEvent;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.fx.db.sequence.DBSequence;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.object.DBDialectObject;
import org.junit.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.Assert.assertTrue;

/**
 * 数据库对象方言契约测试。
 * <p>
 * 方言已抽为独立接口 {@link DBDialectObject}，表、视图、索引、字段、外键、检查、
 * 触发器、事件、序列、函数、过程等对象接口统一继承，调用方无需强转到具体方言类型。
 * 各方言模型必须给出真实方言，不能依赖 {@code DBObject} 的 {@code null} 兜底。
 *
 * @author oyzh
 * @since 2026-12-07
 */
public class DBDialectContractTest {

    /**
     * 方言目录与方言常量
     */
    private static final Map<String, String> DIALECTS = new LinkedHashMap<>();

    static {
        DIALECTS.put("mysql", "MYSQL");
        DIALECTS.put("mariadb", "MARIADB");
        DIALECTS.put("oracle", "ORACLE");
        DIALECTS.put("postgresql", "POSTGRESQL");
        DIALECTS.put("opengauss", "OPENGAUSS");
        DIALECTS.put("kingbase", "KINGBASE");
        DIALECTS.put("sqlserver", "SQLSERVER");
        DIALECTS.put("db2", "DB2");
        DIALECTS.put("dameng", "DAMENG");
        DIALECTS.put("h2", "H2");
        DIALECTS.put("sqlite", "SQLITE");
    }

    /**
     * 模型类自身声明方言的类别：目录、模型后缀
     */
    private static final List<String[]> CONSTRUCTOR_INJECTED = List.of(
            new String[]{"column", "Column"},
            new String[]{"index", "Index"},
            new String[]{"trigger", "Trigger"},
            new String[]{"check", "Check"},
            new String[]{"foreignKey", "ForeignKey"},
            new String[]{"type", "TypeDefinition"});

    private static final List<String[]> GETTER_BASED = List.of(
            new String[]{"view", "View"},
            new String[]{"table", "Table"},
            new String[]{"event", "Event"},
            new String[]{"sequence", "Sequence"});

    /**
     * 由同方言 routine 基类统一声明方言的类别：目录、模型后缀
     */
    private static final List<String[]> INHERITED = List.of(
            new String[]{"function", "Function"},
            new String[]{"procedure", "Procedure"});

    /**
     * 对象接口均已继承方言契约
     */
    @Test
    public void interfacesExtendDialectContract() {
        List<Class<?>> types = List.of(DBIndex.class, DBTrigger.class, DBColumn.class,
                DBEvent.class, DBForeignKey.class, DBCheck.class, DBView.class,
                DBTable.class, DBSequence.class, DBFunction.class, DBProcedure.class);
        for (Class<?> type : types) {
            assertTrue(type.getName() + " 未继承 DBDialectObject",
                    DBDialectObject.class.isAssignableFrom(type));
        }
    }

    /**
     * 方言模型通过父类构造器注入真实方言，不再覆写 getDialect()
     */
    @Test
    public void dialectModelsDeclareOwnDialect() throws Exception {
        for (Map.Entry<String, String> entry : DIALECTS.entrySet()) {
            for (String[] category : CONSTRUCTOR_INJECTED) {
                for (Path file : this.models(entry.getKey(), category)) {
                    String content = Files.readString(file);
                    assertTrue(file + " 未通过 super 构造器注入方言",
                            content.contains("super(DBDialect." + entry.getValue() + ")"));
                    assertTrue(file + " 仍覆写 getDialect()", !content.contains("public DBDialect getDialect()"));
                }
            }
            for (String[] category : GETTER_BASED) {
                for (Path file : this.models(entry.getKey(), category)) {
                    String content = Files.readString(file);
                    assertTrue(file + " 未声明 getDialect()", content.contains("public DBDialect getDialect()"));
                    assertTrue(file + " 方言与目录不一致，应为 " + entry.getValue(),
                            content.contains("DBDialect." + entry.getValue()));
                }
            }
        }
    }

    /**
     * 函数、过程由同方言 routine 基类提供方言
     */
    @Test
    public void routineModelsInheritDialect() throws Exception {
        for (Map.Entry<String, String> entry : DIALECTS.entrySet()) {
            Path routineDir = Path.of("src/main/java/cn/oyzh/easyshell", entry.getKey(), "routine");
            if (!Files.isDirectory(routineDir)) {
                continue;
            }
            for (String[] category : INHERITED) {
                for (Path file : this.models(entry.getKey(), category)) {
                    String content = Files.readString(file);
                    if (content.contains("public DBDialect getDialect()")) {
                        assertTrue(file + " 方言与目录不一致，应为 " + entry.getValue(),
                                content.contains("DBDialect." + entry.getValue()));
                        continue;
                    }
                    Matcher matcher = Pattern.compile("extends\\s+(\\w+)").matcher(content);
                    assertTrue(file + " 未声明 getDialect() 且无父类", matcher.find());
                    Path parent = routineDir.resolve(matcher.group(1) + ".java");
                    assertTrue(file + " 的父类文件不存在：" + parent, Files.exists(parent));
                    String parentContent = Files.readString(parent);
                    assertTrue(parent + " 未提供方言契约", parentContent.contains("public DBDialect getDialect()"));
                    assertTrue(parent + " 方言与目录不一致，应为 " + entry.getValue(),
                            parentContent.contains("DBDialect." + entry.getValue()));
                }
            }
        }
    }

    /**
     * 模型基类通过构造器接收方言并交给 fx-db 的 Base 类，
     * 自身不得再声明 getDialect() 钩子；需要方言时直接调用继承自 Base 的访问器。
     */
    @Test
    public void basesPassDialectToSuper() throws Exception {
        for (String name : List.of("ShellDBColumnBase", "ShellDBCheckBase", "ShellDBIndexBase",
                "ShellDBTriggerBase", "ShellDBForeignKeyBase")) {
            Path file = Path.of("src/main/java/cn/oyzh/easyshell/db/base", name + ".java");
            String content = Files.readString(file);
            assertTrue(file + " 未声明方言构造器",
                    content.contains("public " + name + "(DBDialect dialect)"));
            assertTrue(file + " 未把方言交给父类", content.contains("super(dialect)"));
            assertTrue(file + " 仍保留方言钩子 getDialect()", !content.contains("DBDialect getDialect()"));
        }
    }

    /**
     * fx-db 的 Base 对象构造入口必须显式传入方言
     */
    @Test
    public void baseObjectsCarryDialectAtCallSites() throws Exception {
        Pattern noArg = Pattern.compile("\\bnew\\s+DB(?:Index|Table|View|Trigger|Sequence|Function|Procedure|Event)Base\\s*\\(\\s*\\)");
        for (Path root : List.of(Path.of("src/main/java"), Path.of("src/test/java"))) {
            try (Stream<Path> stream = Files.walk(root)) {
                for (Path file : stream.filter(Files::isRegularFile)
                        .filter(item -> item.toString().endsWith(".java")).toList()) {
                    String content = Files.readString(file)
                            .replaceAll("/\\*[\\s\\S]*?\\*/", "")
                            .replaceAll("(?m)^\\s*//.*$", "");
                    assertTrue(file + " 存在未传方言的 Base 构造", !noArg.matcher(content).find());
                }
            }
        }
    }

    /**
     * 列出指定方言、类别的模型文件，排除已停用的控件类
     *
     * @param dialect  方言
     * @param category 类别
     * @return 文件列表
     * @throws IOException 异常
     */
    private List<Path> models(String dialect, String[] category) throws IOException {
        Path dir = Path.of("src/main/java/cn/oyzh/easyshell", dialect, category[0]);
        List<Path> files = new ArrayList<>();
        if (!Files.isDirectory(dir)) {
            return files;
        }
        try (Stream<Path> stream = Files.list(dir)) {
            for (Path item : stream.filter(Files::isRegularFile).toList()) {
                String name = item.getFileName().toString();
                if (name.endsWith(category[1] + ".java")) {
                    files.add(item);
                }
            }
        }
        return files;
    }
}
