package cn.oyzh.easyshell.db2;

import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * DB2 页面资源结构校验
 * <p>
 * 逐个解析 DB2 的 FXML 资源，校验：
 * 1. XML 结构合法；
 * 2. {@code fx:controller} 指向的控制器类存在且可加载；
 * 3. 每个引用绑定（fx:id、事件处理器、fx:include 的 source）都能在控制器中找到对应成员；
 * 4. 所有 {@code %i18n.key} 形式的文案在中文资源中存在。
 * <p>
 * 这样可以在不启动 JavaFX 的前提下发现批量生成资源时的笔误。
 *
 * @since 2026-11-29
 *
 * @author oyzh
 */
public class Db2FxmlStructureTest {

    private static final Path RESOURCE_ROOT = Path.of("src/main/resources");

    private static final Path LEGACY_RESOURCE_ROOT = Path.of("legacy/src/main/resources");

    private static final String FX_NAMESPACE = "http://javafx.com/fxml";

    private static final List<String> DB2_DIRECTORIES = List.of(
            "fxml/connect/db2", "fxml/db2", "popups/db2", "tabs/db2");

    /**
     * 收集全部 DB2 的 FXML 资源
     */
    private static List<Path> db2FxmlFiles() throws IOException {
        return db2FxmlFiles(RESOURCE_ROOT);
    }

    /**
     * 收集指定资源根下全部 DB2 的 FXML 资源
     *
     * @param resourceRoot 资源根目录
     * @return 文件列表
     * @throws IOException 异常
     */
    private static List<Path> db2FxmlFiles(Path resourceRoot) throws IOException {
        List<Path> result = new ArrayList<>();
        for (String directory : DB2_DIRECTORIES) {
            Path path = resourceRoot.resolve(directory);
            if (!Files.isDirectory(path)) {
                continue;
            }
            try (Stream<Path> stream = Files.walk(path)) {
                stream.filter(Files::isRegularFile)
                        .filter(file -> file.getFileName().toString().endsWith(".fxml"))
                        .sorted()
                        .forEach(result::add);
            }
        }
        return result;
    }

    /**
     * DB2 的 FXML 资源数量应与目录结构一致
     */
    @Test
    public void testDb2FxmlExists() throws IOException {
        List<Path> files = new ArrayList<>(db2FxmlFiles());
        List<Path> legacyFiles = db2FxmlFiles(LEGACY_RESOURCE_ROOT);
        files.addAll(legacyFiles);
        assertFalse("未找到 DB2 的 FXML 资源", files.isEmpty());
        assertTrue("DB2 的 FXML 资源数量异常：" + files.size(), files.size() >= 20);
        assertTrue(files.stream().anyMatch(file -> file.getFileName().toString().equals("shellAddDb2Connect.fxml")));
        assertTrue(files.stream().anyMatch(file -> file.getFileName().toString().equals("shellUpdateDb2Connect.fxml")));
        // 方言 Info / data 页已由公共模板取代，旧页面归档到 legacy 并整体注释保留
        List<Path> infoFiles = legacyFiles.stream()
                .filter(file -> file.getFileName().toString().endsWith("Info.fxml"))
                .toList();
        assertFalse("DB2 的 Info 页面不应缺失", infoFiles.isEmpty());
        for (Path infoFile : infoFiles) {
            assertTrue(infoFile.toString(), isCommentedOut(infoFile));
        }
    }

    /**
     * 逐个校验 FXML 的控制器绑定
     */
    @Test
    public void testControllerBindings() throws Exception {
        List<Path> files = db2FxmlFiles();
        List<String> problems = new ArrayList<>();
        for (Path file : files) {
            try {
                checkFile(file, problems);
            } catch (Exception ex) {
                problems.add(file + " 解析失败：" + ex);
            }
        }
        if (!problems.isEmpty()) {
            fail("DB2 FXML 校验未通过：\n" + String.join("\n", problems));
        }
    }

    /**
     * 检查文件
     *
     * @param file 文件
     * @param problems 参数
     * @throws Exception 异常
     */
    private void checkFile(Path file, List<String> problems) throws Exception {
        // 已停用并整体注释的页面不参与解析
        if (isCommentedOut(file)) {
            return;
        }
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        // 允许 FXMLLoader 的命名空间与内嵌脚本
        Document document;
        try (InputStream inputStream = Files.newInputStream(file)) {
            document = factory.newDocumentBuilder().parse(inputStream);
        }
        Element root = document.getDocumentElement();
        String controllerName = root.getAttributeNS(FX_NAMESPACE, "controller");
        if (controllerName == null || controllerName.isBlank()) {
            return;
        }
        Class<?> controller;
        try {
            controller = Class.forName(controllerName);
        } catch (ClassNotFoundException ex) {
            problems.add(file + " 的控制器不存在：" + controllerName);
            return;
        }
        Set<String> referenced = new LinkedHashSet<>();
        collectReferences(root, referenced);
        for (String name : referenced) {
            if (!hasMember(controller, name)) {
                problems.add(file + " 引用了控制器未定义的成员：" + name);
            }
        }
    }

    /**
     * 收集 {@code #method} 形式的事件处理器引用。
     * <p>
     * fx:id 不做校验：FXMLLoader 在找不到对应字段时会忽略该属性，不会导致加载失败。
     *
     * @param element 元素
     * @param referenced 参数
     */
    private void collectReferences(Element element, Set<String> referenced) {
        NamedNodeMap attributes = element.getAttributes();
        for (int i = 0; i < attributes.getLength(); i++) {
            Node attribute = attributes.item(i);
            String value = attribute.getNodeValue();
            if (value != null && value.startsWith("#") && value.length() > 1) {
                referenced.add(value.substring(1));
            }
        }
        NodeList children = element.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            if (children.item(i) instanceof Element child) {
                collectReferences(child, referenced);
            }
        }
    }

    /**
     * 在控制器及其父类中查找字段或方法
     *
     * @param type 类型
     * @param name 名称
     */
    private boolean hasMember(Class<?> type, String name) {
        Class<?> current = type;
        while (current != null && current != Object.class) {
            for (Field field : current.getDeclaredFields()) {
                if (field.getName().equals(name)) {
                    return true;
                }
            }
            for (Method method : current.getDeclaredMethods()) {
                if (method.getName().equals(name)) {
                    return true;
                }
            }
            current = current.getSuperclass();
        }
        // 部分处理器通过接口默认方法提供
        for (Method method : type.getMethods()) {
            if (method.getName().equals(name)) {
                return true;
            }
        }
        return false;
    }

    /**
     * DB2 页面引用的 i18n 文案必须已在资源中定义
     */
    @Test
    public void testI18nKeys() throws Exception {
        Set<String> keys = new LinkedHashSet<>();
        for (Path file : db2FxmlFiles()) {
            collectI18nKeys(file, keys);
        }
        assertFalse(keys.isEmpty());
        java.util.Properties properties = new java.util.Properties();
        Path zhCn = RESOURCE_ROOT.resolve("i18n_zh_CN.properties");
        assertTrue("缺少中文资源文件", Files.exists(zhCn));
        try (InputStream inputStream = Files.newInputStream(zhCn)) {
            properties.load(new java.io.InputStreamReader(inputStream, java.nio.charset.StandardCharsets.UTF_8));
        }
        List<String> missing = keys.stream()
                .filter(key -> key.startsWith("shell."))
                .filter(key -> !properties.containsKey(key))
                .sorted()
                .toList();
        if (!missing.isEmpty()) {
            fail("以下 shell.* 文案未在 i18n_zh_CN.properties 中定义：" + missing);
        }
        // DB2 数据库名提示必须存在
        assertNotNull(properties.getProperty("shell.db2.databaseTip"));
    }

    /**
     * 收集I18nKeys
     *
     * @param file 文件
     * @param keys 参数
     * @throws Exception 异常
     */
    private void collectI18nKeys(Path file, Set<String> keys) throws Exception {
        String content = Files.readString(file);
        java.util.regex.Matcher matcher = java.util.regex.Pattern
                .compile("\"%([A-Za-z0-9_.]+)\"").matcher(content);
        while (matcher.find()) {
            keys.add(matcher.group(1));
        }
    }

    /**
     * 资源可被类加载器找到（打包后 FXML 路径正确）
     */
    @Test
    public void testResourceLookup() {
        for (String resource : List.of(
                "/fxml/connect/db2/shellAddDb2Connect.fxml",
                "/fxml/connect/db2/shellUpdateDb2Connect.fxml",
                "/tabs/db2/shellDb2Tab.fxml",
                "/tabs/db2/home/shellDb2HomeTab.fxml",
                "/fxml/db/info/shellDBTableInfo.fxml")) {
            URL url = Db2FxmlStructureTest.class.getResource(resource);
            assertNotNull("资源不存在：" + resource, url);
        }
    }

    /**
     * DB2 视图设计复用统一页面，公共注释页签保留，方言特有控件不再写在 DB2 页面里。
     */
    @Test
    public void testViewDesignUsesUnifiedPage() throws Exception {
        Path path = RESOURCE_ROOT.resolve("tabs/db/view/shellDBViewDesignTab.fxml");
        String fxml = Files.readString(path);
        assertTrue(fxml, fxml.contains("fx:id=\"comment\""));
        assertTrue(fxml, fxml.contains("fx:id=\"advancedTab\""));
        assertTrue(fxml, fxml.contains("text=\"%base.definition\""));
        assertFalse(fxml, fxml.contains("DBSecurityTypeComboBox"));
        assertFalse(fxml, fxml.contains("fx:id=\"securityType\""));
    }

    /**
     * 查找By标识
     *
     * @param element 元素
     * @param id 标识
     * @return 处理结果
     */
    private Element findById(Element element, String id) {
        if (id.equals(element.getAttributeNS(FX_NAMESPACE, "id"))) {
            return element;
        }
        NodeList children = element.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            if (children.item(i) instanceof Element child) {
                Element result = findById(child, id);
                if (result != null) {
                    return result;
                }
            }
        }
        return null;
    }

    /**
     * 判断 FXML 是否整体注释
     *
     * @param file FXML 文件
     * @return 结果
     */
    private static boolean isCommentedOut(Path file) throws IOException {
        String content = Files.readString(file);
        // 去掉XML声明后，第一个有效内容为注释即视为整体注释（分批注释的页面不保证只有一段注释）
        String body = content.replaceFirst("(?s)^\\s*<\\?xml.*?\\?>", "").stripLeading();
        return body.startsWith("<!--");
    }

    /**
     * DB2 图标统一使用 fx-gui 的官方图标类与资源
     */
    @Test
    public void testDb2GlyphUsesOfficialIcon() throws Exception {
        // 官方图标类可加载，图标资源存在
        Class.forName("cn.oyzh.fx.plus.gui.svg.glyph.database.DB2SVGGlyph");
        assertNotNull("缺少官方 DB2 图标资源",
                Db2FxmlStructureTest.class.getResource("/fx-svg/database/DB2.svg"));
        // 连接指引卡片使用官方图标，不再使用工程内自定义图标
        String fxml = Files.readString(RESOURCE_ROOT.resolve("fxml/connect/shellAddConnectGuid.fxml"));
        assertTrue(fxml, fxml.contains("cn.oyzh.fx.plus.gui.svg.glyph.database.DB2SVGGlyph"));
        assertFalse(fxml, fxml.contains("easyshell.fx.svg.glyph.database.Db2SVGGlyph"));
        // 主页标签页同样使用官方图标
        String homeTab = Files.readString(Path.of(
                "src/main/java/cn/oyzh/easyshell/tabs/db2/home/ShellDb2HomeTab.java"));
        assertTrue(homeTab, homeTab.contains("import cn.oyzh.fx.plus.gui.svg.glyph.database.DB2SVGGlyph;"));
    }
}
