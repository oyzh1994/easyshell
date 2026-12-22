package cn.oyzh.easyshell.vnc;

import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * jfxvnc 2.0 复活改造的架构回归测试。
 *
 * <p>以源码断言守护本轮改造的关键约束：入口切到 jfxvnc 实现、依赖下沉到 fx-vnc、
 * 三个补丁类的修复点、旧代码存档隔离。全部为静态检查，不依赖外部服务，始终可跑。</p>
 *
 * @author oyzh
 * @since 2026-12-22
 */
public class VncReviveArchitectureTest {

    /**
     * easyshell 模块根目录
     */
    private static final Path EASYSHELL = Paths.get(".").toAbsolutePath().normalize();

    /**
     * fx-base 仓库根目录（与 easyshell 同级）
     */
    private static final Path FX_BASE = EASYSHELL.getParent().resolve("fx-base");

    /**
     * 读取源码文本
     */
    private static String read(Path path) throws Exception {
        assertTrue("文件不存在: " + path, Files.isRegularFile(path));
        return Files.readString(path);
    }

    /**
     * 去掉 Java 行注释与块注释，避免注释里的旧代码干扰断言
     */
    private static String stripLineComments(String text) {
        return text.replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("(?m)^\\s*//.*$", "");
    }

    /**
     * 去掉 XML 块注释，避免 pom 里保留的旧依赖注释干扰断言
     */
    private static String stripXmlComments(String text) {
        return text.replaceAll("(?s)<!--.*?-->", "");
    }

    /**
     * 入口已切到 vnc 包（ShellClientUtil / ShellTabPane 不再活动引用 vnc1）
     */
    @Test
    public void entryPointsUseJfxvncImplementation() throws Exception {
        String client = stripLineComments(read(EASYSHELL.resolve("src/main/java/cn/oyzh/easyshell/util/ShellClientUtil.java")));
        String tabPane = stripLineComments(read(EASYSHELL.resolve("src/main/java/cn/oyzh/easyshell/tabs/ShellTabPane.java")));
        assertTrue("ShellClientUtil 应活动引用 vnc.ShellVNCClient", client.contains("import cn.oyzh.easyshell.vnc.ShellVNCClient;"));
        assertFalse("ShellClientUtil 不应活动引用 vnc1", client.contains("import cn.oyzh.easyshell.vnc1."));
        assertTrue("ShellTabPane 应活动引用 tabs.vnc.ShellVNCTab", tabPane.contains("import cn.oyzh.easyshell.tabs.vnc.ShellVNCTab;"));
        assertFalse("ShellTabPane 不应活动引用 tabs.vnc1", tabPane.contains("import cn.oyzh.easyshell.tabs.vnc1."));
    }

    /**
     * jfxvnc 依赖已下沉到 fx-vnc 模块，easyshell 只保留 fx-vnc 一个依赖
     */
    @Test
    public void jfxvncDependencySunkIntoFxVnc() throws Exception {
        String appPom = stripXmlComments(read(EASYSHELL.resolve("pom.xml")));
        String fxVncPom = stripXmlComments(read(FX_BASE.resolve("fx-vnc/pom.xml")));
        assertFalse("easyshell 不应直接依赖 jfxvnc-net", appPom.contains("<artifactId>jfxvnc-net</artifactId>"));
        assertFalse("easyshell 不应直接依赖 jfxvnc-ui", appPom.contains("<artifactId>jfxvnc-ui</artifactId>"));
        assertTrue("easyshell 应保留 fx-vnc 依赖", appPom.contains("<artifactId>fx-vnc</artifactId>"));
        assertTrue("fx-vnc 应声明 jfxvnc-net", fxVncPom.contains("<artifactId>jfxvnc-net</artifactId>"));
        assertTrue("fx-vnc 应声明 jfxvnc-ui", fxVncPom.contains("<artifactId>jfxvnc-ui</artifactId>"));
        assertTrue("fx-vnc 应声明代理依赖 netty-handler-proxy", fxVncPom.contains("<artifactId>netty-handler-proxy</artifactId>"));
        assertTrue("代理依赖须锁 4.1.142.Final 与 jfxvnc netty 对齐", fxVncPom.contains("4.1.142.Final"));
    }

    /**
     * VncConnection 补丁：恢复可覆写的 initHandler 钩子与 getRender/getConfig
     */
    @Test
    public void vncConnectionPatchKeepsProxyHook() throws Exception {
        String src = read(FX_BASE.resolve("fx-vnc/src/main/java/org/jfxvnc/net/rfb/VncConnection.java"));
        assertTrue("应恢复 initHandler 钩子", src.contains("protected ChannelHandler initHandler()"));
        assertTrue("connect 应走 initHandler", src.contains("b.handler(initHandler());"));
        assertTrue("监听模式应走 initHandler", src.contains("b.childHandler(initHandler());"));
        assertTrue("应提供 getRender 供子类注入", src.contains("public RenderProtocol getRender()"));
        assertTrue("应提供 getConfig 供子类注入", src.contains("public ProtocolConfiguration getConfig()"));
    }

    /**
     * KeyButtonEventHandler 补丁：三处修复都在（事件绑视图、空串检查、NUMPAD 注释）
     */
    @Test
    public void keyButtonPatchKeepsAllFixes() throws Exception {
        String src = read(FX_BASE.resolve("fx-vnc/src/main/java/org/jfxvnc/ui/KeyButtonEventHandler.java"));
        String live = stripLineComments(src);
        assertTrue("register 应绑定 VncImageView 而非 Scene", live.contains("public void register(VncImageView view)"));
        assertTrue("unregister 应绑定 VncImageView", live.contains("public void unregister(VncImageView view)"));
        assertFalse("不应再绑定整个 Scene", live.contains("register(Scene"));
        assertTrue("KEY_TYPED 应有空串检查", live.contains("character == null || character.isEmpty()"));
        assertTrue("KEY_RELEASED 应有空串检查", src.contains("text == null || text.isEmpty()"));
        assertTrue("NUMPAD0-9 应被注释掉避免重复输入", src.contains("// case NUMPAD0:"));
    }

    /**
     * VncImageView 补丁：实现 Destroyable 并在 destroy 中注销监听器
     */
    @Test
    public void vncImageViewPatchKeepsCleanup() throws Exception {
        String src = read(FX_BASE.resolve("fx-vnc/src/main/java/org/jfxvnc/ui/control/VncImageView.java"));
        assertTrue("应实现 Destroyable", src.contains("implements BiConsumer<ServerDecoderEvent, ImageRect>, Destroyable"));
        assertTrue("应提供 destroy()", src.contains("public void destroy()"));
        assertTrue("destroy 应注销输入监听", src.contains("this.unregisterInputEventListener();"));
        assertTrue("键盘事件应绑定视图自身", src.contains("keyHandler.register(this);"));
    }

    /**
     * easyshell 侧代理接线完整（initProxy3 + initHandler 覆写 + 配置注入）
     */
    @Test
    public void proxyWiringIsComplete() throws Exception {
        String proxyUtil = read(EASYSHELL.resolve("src/main/java/cn/oyzh/easyshell/util/ShellProxyUtil.java"));
        String connection = read(EASYSHELL.resolve("src/main/java/cn/oyzh/easyshell/vnc/ShellVNCConnection.java"));
        String client = read(EASYSHELL.resolve("src/main/java/cn/oyzh/easyshell/vnc/ShellVNCClient.java"));
        assertTrue("initProxy3 应恢复为活代码", stripLineComments(proxyUtil).contains("public static ProxyHandler initProxy3("));
        assertTrue("ShellVNCConnection 应覆写 initHandler", connection.contains("protected ChannelHandler initHandler()"));
        assertTrue("initHandler 应调用 initProxy3", connection.contains("ShellProxyUtil.initProxy3(proxyConfig)"));
        assertTrue("客户端应注入代理配置", client.contains("setProxyConfig(this.shellConnect.getProxyConfig())"));
    }

    /**
     * 旧 1.2.0 定制源码 6 个文件已全部移出 src/main/java，整段注释存档到 legacy
     */
    @Test
    public void legacySourcesArchivedOutsideCompilePath() throws Exception {
        Path legacy = FX_BASE.resolve("fx-vnc/legacy/jfxvnc-1.2.0");
        assertTrue("legacy 存档目录应存在", Files.isDirectory(legacy));
        String[] expected = {
                "org/jfxvnc/net/rfb/VncConnection.java",
                "org/jfxvnc/ui/CutTextEventHandler.java",
                "org/jfxvnc/ui/KeyButtonEventHandler.java",
                "org/jfxvnc/ui/PointerEventHandler.java",
                "org/jfxvnc/ui/control/VncImageView.java",
                "org/jfxvnc/ui/service/VncRenderService.java"
        };
        for (String rel : expected) {
            Path archived = legacy.resolve(rel);
            assertTrue("legacy 缺文件: " + rel, Files.isRegularFile(archived));
            String text = Files.readString(archived);
            String live = text.replaceAll("(?m)^\\s*//.*$", "").trim();
            assertTrue("legacy 文件应为整段注释: " + rel, live.isEmpty());
        }
        // src/main/java 下不应再有任何 org/jfxvnc 全注释停用文件（只允许 3 个补丁类活代码）
        Path srcTree = FX_BASE.resolve("fx-vnc/src/main/java/org/jfxvnc");
        long commented = Files.walk(srcTree)
                .filter(Files::isRegularFile)
                .filter(p -> p.getFileName().toString().endsWith(".java"))
                .filter(p -> {
                    try {
                        return Files.readString(p).replaceAll("(?m)^\\s*//.*$", "").trim().isEmpty();
                    } catch (Exception e) {
                        return false;
                    }
                })
                .count();
        assertTrue("src/main/java 下不应残留全注释停用文件，实际 " + commented + " 个", commented == 0);
    }

    /**
     * VNC 页面 FXML 使用 jfxvnc 的 VncImageView，控制器提供 of 工厂
     */
    @Test
    public void vncTabFxmlUsesJfxvncView() throws Exception {
        String fxml = read(EASYSHELL.resolve("src/main/resources/tabs/vnc/shellVNCTab.fxml"));
        String tab = read(EASYSHELL.resolve("src/main/java/cn/oyzh/easyshell/tabs/vnc/ShellVNCTab.java"));
        assertTrue("FXML 应导入 VncImageView", fxml.contains("org.jfxvnc.ui.control.VncImageView"));
        assertTrue("FXML 应使用 VncImageView 节点", fxml.contains("<VncImageView"));
        assertTrue("ShellVNCTab 应提供 of(ShellConnect) 工厂", tab.contains("static ShellVNCTab of(ShellConnect connect)"));
    }
}
