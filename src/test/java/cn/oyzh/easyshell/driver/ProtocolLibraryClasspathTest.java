package cn.oyzh.easyshell.driver;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import org.junit.Assert;
import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * 协议驱动类库在「构建类路径」与「发行包」之间的一致性守卫。
 *
 * <p>协议业务代码在编译期就 import 了 jedis / minio / smbj / okhttp 等类库，运行期解析
 * 这些依赖的是「定义业务类的加载器」。发行包由压缩启动器创建可追加的
 * {@code LauncherClassLoader}，装驱动时把 jar 接进去即可；开发态（IDE 直跑、命令行跑）
 * 用的是 JDK 的 {@code AppClassLoader}，JDK 9+ 起对它是不可追加的（也不是
 * {@code URLClassLoader}），所以这些类库必须留在构建类路径上——一旦写成
 * {@code provided}，开发态启动就 {@code NoClassDefFoundError}，等于没法在开发环境验证。</p>
 *
 * <p>于是这里钉住两条：清单（{@code drivers.json}）里声明的协议类库，必须在构建类路径上可见，
 * 且不能是 {@code provided}；同时必须出现在 spring-boot-maven-plugin 的 {@code excludes} 里，
 * 保证发行包照旧不携带它们（体积与外置策略都不变）。主制品既可以直接声明在 easyshell 的 pom，
 * 也可以由 compile 的 base 模块传递提供（官方 zk 由 {@code base-zookeeper} 传递），两种都算数——
 * 判断口径是「类在不在构建类路径上」，不是「写没写在 easyshell 的 pom 里」。</p>
 *
 * @author oyzh
 * @since 2026-12-08
 */
public class ProtocolLibraryClasspathTest {

    /**
     * 项目根下的 pom。
     */
    private static final Path POM = Path.of("pom.xml");

    /**
     * 驱动清单。
     */
    private static final Path DRIVERS = Path.of("src/main/resources/driver/drivers.json");

    /**
     * 清单里的主制品必须留在构建类路径（IDE 直跑要用），且被发行包排除。
     *
     * <p>直接声明在 pom 里的按 scope 判断；没直接声明的（官方 zk 由 base-zookeeper 传递）
     * 用真实的类路径加载来确认——光看 pom 会漏掉传递依赖，把本来能用的写法误报成缺依赖。</p>
     */
    @Test
    public void protocolArtifactsStayOnBuildClasspathAndOutOfPackage() throws Exception {
        Map<String, String> scopes = this.dependencyScopes();
        Set<String> excludes = this.packageExcludes();
        JSONArray protocols = this.protocols();

        Assert.assertTrue("清单里应解析出协议主制品", protocols.size() >= 9);
        for (int i = 0; i < protocols.size(); i++) {
            JSONObject protocol = protocols.getJSONObject(i);
            String coordinate = this.coordinate(protocol.getString("maven"));
            String driverClass = protocol.getString("driverClass");
            String scope = scopes.get(coordinate);
            if (scope == null) {
                // 没在 easyshell pom 直接声明：允许由 base 模块传递提供，但类必须真的在构建类路径上
                Assert.assertTrue("协议主制品既没在 pom 声明，类路径上也找不到: "
                                + coordinate + " (" + driverClass + ")",
                        this.onClasspath(driverClass));
            } else {
                Assert.assertNotEquals("协议类库不能是 provided，否则开发态类路径没有它（IDE 直跑会"
                        + " NoClassDefFoundError）: " + coordinate, "provided", scope);
            }
            Assert.assertTrue("发行包 excludes 缺少协议主制品: " + coordinate,
                    excludes.contains(coordinate));
        }
    }

    /**
     * 类在不在构建类路径上（测试与 IDE 直跑共用同一份 compile 依赖）。
     *
     * @param className 全限定类名
     * @return 能加载返回 true
     */
    private boolean onClasspath(String className) {
        if (className == null || className.isBlank()) {
            return false;
        }
        try {
            Class.forName(className, false, this.getClass().getClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }

    /**
     * 从 Maven 坐标里取 {@code groupId:artifactId}（去掉版本与占位符）。
     *
     * @param gav 坐标
     * @return 短坐标
     */
    private String coordinate(String gav) {
        if (gav == null || gav.isBlank()) {
            return "";
        }
        String[] parts = gav.trim().split(":");
        return parts.length >= 2 ? parts[0] + ":" + parts[1] : "";
    }

    /**
     * 清单里的全部类库（含传递依赖）都必须被发行包排除，由驱动包提供。
     */
    @Test
    public void allProtocolLibrariesAreExcludedFromPackage() throws Exception {
        Set<String> excludes = this.packageExcludes();
        Set<String> libraries = this.protocolLibraries();
        Assert.assertTrue("清单里应解析出协议类库坐标", libraries.size() >= 16);
        for (String coordinate : libraries) {
            Assert.assertTrue("发行包 excludes 缺少协议类库，会导致它被打进发行包: "
                    + coordinate, excludes.contains(coordinate));
        }
    }

    // 已由 ProtocolLibraryClasspathTest#protocolArtifactsStayOnBuildClasspathAndOutOfPackage 取代，
    // 改为逐协议遍历（要连带取 driverClass 做类路径校验），待清理。
    // private Set<String> protocolArtifacts() throws Exception {
    //     Set<String> artifacts = new LinkedHashSet<>();
    //     JSONArray protocols = this.protocols();
    //     for (int i = 0; i < protocols.size(); i++) {
    //         this.collect(artifacts, protocols.getJSONObject(i).getString("maven"));
    //     }
    //     return artifacts;
    // }

    /**
     * 清单里的全部协议类库坐标（主制品 + libraries + 版本级 versionLibraries），去掉版本与占位符。
     *
     * @return {@code groupId:artifactId} 集合
     */
    private Set<String> protocolLibraries() throws Exception {
        Set<String> libraries = new LinkedHashSet<>();
        JSONArray protocols = this.protocols();
        for (int i = 0; i < protocols.size(); i++) {
            JSONObject protocol = protocols.getJSONObject(i);
            this.collect(libraries, protocol.getString("maven"));
            JSONArray declared = protocol.getJSONArray("libraries");
            if (declared != null) {
                for (int j = 0; j < declared.size(); j++) {
                    this.collect(libraries, declared.getString(j));
                }
            }
            // 按版本覆盖的清单也是协议类库的一部分：它同样由驱动包提供，发行包必须排除
            JSONObject scoped = protocol.getJSONObject("versionLibraries");
            if (scoped != null) {
                for (String version : scoped.keySet()) {
                    JSONArray items = scoped.getJSONArray(version);
                    for (int j = 0; items != null && j < items.size(); j++) {
                        this.collect(libraries, items.getString(j));
                    }
                }
            }
        }
        return libraries;
    }

    /**
     * 读取驱动清单的 protocols 段。
     *
     * @return 协议数组
     */
    private JSONArray protocols() throws Exception {
        JSONObject root = JSON.parseObject(Files.readString(DRIVERS, StandardCharsets.UTF_8));
        JSONArray protocols = root.getJSONArray("protocols");
        Assert.assertNotNull("drivers.json 缺少 protocols 段", protocols);
        return protocols;
    }

    /**
     * 收集坐标的 {@code groupId:artifactId}。
     *
     * @param target 目标集合
     * @param gav    坐标，形如 {@code groupId:artifactId:version} 或带 {@code {version}} 占位
     */
    private void collect(Set<String> target, String gav) {
        if (gav == null || gav.isBlank()) {
            return;
        }
        String[] parts = gav.trim().split(":");
        if (parts.length >= 2) {
            target.add(parts[0] + ":" + parts[1]);
        }
    }

    /**
     * pom 里依赖的作用域，缺省按 Maven 语义视为 compile。
     *
     * @return {@code groupId:artifactId} 到作用域的映射
     */
    private Map<String, String> dependencyScopes() throws Exception {
        Document document = this.pom();
        Element project = document.getDocumentElement();
        Element dependencies = this.child(project, "dependencies");
        Assert.assertNotNull("pom 缺少 dependencies 段", dependencies);
        Map<String, String> scopes = new LinkedHashMap<>();
        NodeList children = dependencies.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node node = children.item(i);
            if (node.getNodeType() != Node.ELEMENT_NODE || !"dependency".equals(node.getNodeName())) {
                continue;
            }
            Element dependency = (Element) node;
            String key = this.text(dependency, "groupId") + ":" + this.text(dependency, "artifactId");
            String scope = this.text(dependency, "scope");
            scopes.put(key, scope == null || scope.isBlank() ? "compile" : scope);
        }
        return scopes;
    }

    /**
     * spring-boot-maven-plugin 的打包排除列表。
     *
     * @return {@code groupId:artifactId} 集合
     */
    private Set<String> packageExcludes() throws Exception {
        Document document = this.pom();
        Element plugins = this.child(this.child(document.getDocumentElement(), "build"), "plugins");
        Assert.assertNotNull("pom 缺少 build/plugins 段", plugins);
        Set<String> excludes = new LinkedHashSet<>();
        NodeList children = plugins.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node node = children.item(i);
            if (node.getNodeType() != Node.ELEMENT_NODE || !"plugin".equals(node.getNodeName())) {
                continue;
            }
            Element plugin = (Element) node;
            if (!"spring-boot-maven-plugin".equals(this.text(plugin, "artifactId"))) {
                continue;
            }
            Element configuration = this.child(plugin, "configuration");
            Element excludeGroup = this.child(configuration, "excludes");
            if (excludeGroup == null) {
                continue;
            }
            NodeList items = excludeGroup.getChildNodes();
            for (int j = 0; j < items.getLength(); j++) {
                Node item = items.item(j);
                if (item.getNodeType() != Node.ELEMENT_NODE || !"exclude".equals(item.getNodeName())) {
                    continue;
                }
                Element exclude = (Element) item;
                excludes.add(this.text(exclude, "groupId") + ":" + this.text(exclude, "artifactId"));
            }
        }
        return excludes;
    }

    /**
     * 解析 pom。
     *
     * @return 文档
     */
    private Document pom() throws Exception {
        Assert.assertTrue("找不到 pom.xml（测试应从模块根目录运行）", Files.isRegularFile(POM));
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(false);
        return factory.newDocumentBuilder().parse(POM.toFile());
    }

    /**
     * 取第一个同名子元素。
     *
     * @param parent 父元素
     * @param name   元素名
     * @return 子元素，不存在（或父为空）返回 null
     */
    private Element child(Element parent, String name) {
        if (parent == null) {
            return null;
        }
        NodeList children = parent.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node node = children.item(i);
            if (node.getNodeType() == Node.ELEMENT_NODE && name.equals(node.getNodeName())) {
                return (Element) node;
            }
        }
        return null;
    }

    /**
     * 取子元素文本。
     *
     * @param parent 父元素
     * @param name   元素名
     * @return 文本，不存在返回 null
     */
    private String text(Element parent, String name) {
        Element element = this.child(parent, name);
        return element == null ? null : element.getTextContent().trim();
    }
}
