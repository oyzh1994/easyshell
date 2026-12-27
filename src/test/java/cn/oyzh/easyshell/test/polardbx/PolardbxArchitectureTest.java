package cn.oyzh.easyshell.test.polardbx;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.polardbx.condition.PolardbxConditionUtil;
import cn.oyzh.easyshell.polardbx.ShellPolardbxClient;
import cn.oyzh.easyshell.util.ShellClientUtil;
import cn.oyzh.easyshell.util.polardbx.ShellPolardbxColumnUtil;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.condition.DBConditionManager;
import org.junit.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * PolarDB-X目录、类型分派与FXML资源完整性测试
 *
 * @since 2026-10-09
 *
 * @author oyzh
 */
public class PolardbxArchitectureTest {

    private static final Pattern CLASS_NAME = Pattern.compile(
            "(?:import\\s+)?((?:cn\\.oyzh\\.easyshell\\.)[A-Za-z0-9_.]*polardbx(?:\\.[A-Za-z0-9_]+)*\\.[A-Z][A-Za-z0-9_]*)");

    /**
     * 将polardbx类型Dispatches转换为Own客户端
     *
     * @throws Exception 异常
     */
    @Test
    public void polardbxTypeDispatchesToOwnClient() throws Exception {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.POLARDBX);
        assertTrue(connect.isPolardbxType());
        ShellBaseClient client = ShellClientUtil.newClient(connect);
        assertTrue(client instanceof ShellPolardbxClient);
        client.close();
    }

    /**
     * 执行polardbxBusinessRegistriesUseOwnDialect处理
     */
    @Test
    public void polardbxBusinessRegistriesUseOwnDialect() {
        PolardbxConditionUtil.init();
        ShellPolardbxColumnUtil.init();
        assertFalse(DBConditionManager.conditions(DBDialect.POLARDBX).isEmpty());
        assertFalse(DBColumnFieldManager.fields(DBDialect.POLARDBX).isEmpty());
    }

    /**
     * 执行polardbxJavaResourcesUseOwnPackages处理
     *
     * @throws Exception 异常
     */
    @Test
    public void polardbxJavaAndResourcesUseOwnPackages() throws Exception {
        Path javaRoot = Paths.get("src/main/java/cn/oyzh/easyshell");
        Path resourceRoot = Paths.get("src/main/resources");
        List<Path> polardbxFiles = new ArrayList<>();
        try (Stream<Path> stream = Files.walk(javaRoot)) {
            stream.filter(Files::isRegularFile)
                    .filter(PolardbxArchitectureTest::isSourceFile)
                    .filter(path -> path.toString().replace('\\', '/').contains("/polardbx/"))
                    .forEach(polardbxFiles::add);
        }
        try (Stream<Path> stream = Files.walk(resourceRoot)) {
            stream.filter(Files::isRegularFile)
                    .filter(PolardbxArchitectureTest::isSourceFile)
                    .filter(path -> path.toString().replace('\\', '/').contains("/polardbx/"))
                    .forEach(polardbxFiles::add);
        }
        assertFalse(polardbxFiles.isEmpty());
        for (Path file : polardbxFiles) {
            String content = stripComments(Files.readString(file));
            if (file.toString().endsWith(".java")) {
                assertFalse("PolarDB-X file uses MySQL dialect: " + file,
                        content.contains("DBDialect.MYSQL"));
            }
            assertFalse("PolarDB-X file references MySQL package: " + file,
                    content.contains("cn.oyzh.easyshell.") && content.matches("(?s).*cn\\.oyzh\\.easyshell\\..*\\.mysql\\..*"));
            assertFalse("PolarDB-X file references MySQL implementation: " + file,
                    content.matches("(?s).*(ShellMysql|Mysql[A-Z]).*"));
            Matcher matcher = CLASS_NAME.matcher(content);
            while (matcher.find()) {
                String className = matcher.group(1);
                if (className.endsWith(".*")) {
                    continue;
                }
                Class.forName(className, false, PolardbxArchitectureTest.class.getClassLoader());
            }
        }
    }

    /**
     * 执行polardbxControllerResourcesExist处理
     *
     * @throws IOException 异常
     */
    @Test
    public void polardbxControllerResourcesExist() throws IOException {
        Path javaRoot = Paths.get("src/main/java/cn/oyzh/easyshell");
        List<Path> files = new ArrayList<>();
        try (Stream<Path> stream = Files.walk(javaRoot)) {
            stream.filter(Files::isRegularFile)
                    .filter(PolardbxArchitectureTest::isSourceFile)
                    .filter(path -> path.toString().replace('\\', '/').contains("/polardbx/"))
                    .forEach(files::add);
        }
        for (Path file : files) {
            String content = Files.readString(file);
            for (String resource : extractResources(content)) {
                assertTrue("Missing PolarDB-X resource " + resource + " referenced by " + file,
                        Files.exists(resourceRootFor(resource)));
            }
        }
    }

    /**
     * PolarDB-X 的 FXML 布局以 MySQL 为基准逐字对齐（仅方言命名与默认端口允许不同）。
     * <p>
     * 设计页主体已共用 tabs/db 下的通用页面，两侧仅保留各自的事件设计页与信息页等
     * 方言资源。这里把方言名规范化后比对全文，防止 import 顺序、属性顺序、缩进等
     * 无意义漂移造成视觉差异。PolarDB-X 的 CN 默认端口为 8527，与 MySQL 基准页的
     * 3306 有意不同，比对布局时一并规范化。若后续出现真实方言差异，须先在本测试说明原因再放宽断言。
     * </p>
     */
    @Test
    public void polardbxFxmlMirrorsMysqlLayout() throws Exception {
        Path resourceRoot = Paths.get("src/main/resources");
        List<Path> polardbxFxml;
        try (Stream<Path> stream = Files.walk(resourceRoot)) {
            polardbxFxml = stream.filter(Files::isRegularFile)
                    .filter(path -> path.toString().endsWith(".fxml"))
                    .filter(path -> path.toString().replace('\\', '/').contains("/polardbx/"))
                    .toList();
        }
        assertTrue("未找到 PolarDB-X FXML 资源", polardbxFxml.size() >= 9);
        int pairs = 0;
        for (Path path : polardbxFxml) {
            Path mysqlPath = Paths.get(normalizeDialect(path.toString()));
            assertTrue("PolarDB-X FXML 缺少 MySQL 对应页: " + path, Files.exists(mysqlPath));
            pairs++;
            assertEquals("PolarDB-X FXML 应与 MySQL 布局逐字一致（仅方言名与默认端口不同）: " + path,
                    normalizeDialect(Files.readString(mysqlPath)),
                    normalizeDialect(Files.readString(path)));
        }
        assertTrue("应比对到足量的 MySQL/PolarDB-X FXML 对", pairs >= 9);
    }

    /**
     * 把 PolarDB-X 命名规范化成 MySQL，便于逐字比对两侧共享布局。
     *
     * @param value 原始文本或路径
     * @return 规范化后的文本
     */
    private String normalizeDialect(String value) {
        // PolarDB-X 建库弹窗在后台创建期间需要禁用提交按钮并显示等待状态，
        // 因此比 MySQL 基准页多一个 addButton 的 fx:id；这是有意的交互差异，比对布局时忽略该属性。
        return value.replace(" fx:id=\"addButton\"", "")
                .replace("value=\"8527\"", "value=\"3306\"")
                .replace("PolarDB", "MySQL")
                .replace("POLARDBX", "MYSQL")
                .replace("Polardbx", "Mysql")
                .replace("polardbx", "mysql");
    }

    /**
     * 提取Resources
     *
     * @param content 参数
     * @return 结果字符串
     */
    private List<String> extractResources(String content) {
        List<String> resources = new ArrayList<>();
        addMatches(resources, content, "FXConst.FXML_PATH\\s*\\+\\s*\"([^\"]+)\"", "fxml/");
        addMatches(resources, content, "FXConst.TAB_PATH\\s*\\+\\s*\"([^\"]+)\"", "tabs/");
        addMatches(resources, content, "FXConst.POPUP_PATH\\s*\\+\\s*\"([^\"]+)\"", "popups/");
        addMatches(resources, content, "return\\s+\"(/tabs/[^\"]+)\"", "");
        return resources;
    }

    /**
     * 获取stripComments
     *
     * @param content 参数
     * @return 结果字符串
     */
    private String stripComments(String content) {
        return content
                .replaceAll("(?s)/\\*.*?\\*/", "")
                .replaceAll("(?m)//.*$", "")
                .replaceAll("(?s)<!--.*?-->", "");
    }

    /**
     * 添加Matches
     *
     * @param target 目标
     * @param content 参数
     * @param regex 正则
     * @param prefix 前缀
     */
    private void addMatches(List<String> target, String content, String regex, String prefix) {
        Matcher matcher = Pattern.compile(regex).matcher(content);
        while (matcher.find()) {
            String value = matcher.group(1);
            target.add(prefix + value.replaceFirst("^/", ""));
        }
    }

    /**
     * 获取resource根For
     *
     * @param resource 参数
     * @return 处理结果
     */
    private Path resourceRootFor(String resource) {
        return Paths.get("src/main/resources").resolve(resource);
    }

    /**
     * 判断是否为来源文件
     *
     * @param path 路径
     * @return 是否满足条件
     */
    private static boolean isSourceFile(Path path) {
        String name = path.getFileName().toString();
        return !name.equals(".DS_Store") && !name.startsWith("._");
    }
}
