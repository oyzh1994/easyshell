package cn.oyzh.easyshell.vnc;

import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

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
        // 外置改造后 jfxvnc-net/ui 只出现在发行包 excludes（每个恰好一次），
        // 依赖段里不能再声明它们；注释块已被 stripXmlComments 去掉
        assertTrue("easyshell 的 jfxvnc-net 应只在发行包 excludes 出现一次",
                appPom.split("<artifactId>jfxvnc-net</artifactId>", -1).length == 2);
        assertTrue("easyshell 的 jfxvnc-ui 应只在发行包 excludes 出现一次",
                appPom.split("<artifactId>jfxvnc-ui</artifactId>", -1).length == 2);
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
     * easyshell 侧代理接线完整（VNC 专用 initProxy + initHandler 覆写 + 配置注入），
     * 且共用 ShellProxyUtil 不得残留 netty 类型（否则外置后所有用到它的协议都加载失败）。
     */
    @Test
    public void proxyWiringIsComplete() throws Exception {
        String proxyUtil = read(EASYSHELL.resolve("src/main/java/cn/oyzh/easyshell/util/ShellProxyUtil.java"));
        String helper = read(EASYSHELL.resolve("src/main/java/cn/oyzh/easyshell/vnc/ShellVNCClientUtil.java"));
        String connection = read(EASYSHELL.resolve("src/main/java/cn/oyzh/easyshell/vnc/ShellVNCConnection.java"));
        String client = read(EASYSHELL.resolve("src/main/java/cn/oyzh/easyshell/vnc/ShellVNCClient.java"));
        assertFalse("共用 ShellProxyUtil 不得有活代码 netty import",
                stripLineComments(proxyUtil).contains("import io.netty."));
        assertTrue("netty 代理构造应移到 VNC 专用工具", helper.contains("public static ProxyHandler initProxy("));
        assertTrue("ShellVNCConnection 应覆写 initHandler", connection.contains("protected ChannelHandler initHandler()"));
        assertTrue("initHandler 应调用 VNC 专用代理工具", connection.contains("ShellVNCClientUtil.initProxy(proxyConfig)"));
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

    /**
     * VNC 外置驱动接线：清单声明、发行包排除、门控方法、以及门控在构造 tab 前调用。
     */
    @Test
    public void vncExternalDriverWiring() throws Exception {
        String drivers = read(EASYSHELL.resolve("src/main/resources/driver/drivers.json"));
        String appPom = stripXmlComments(read(EASYSHELL.resolve("pom.xml")));
        String guard = read(EASYSHELL.resolve("src/main/java/cn/oyzh/easyshell/driver/ShellProtocolDriverGuard.java"));
        String tabPane = stripLineComments(read(EASYSHELL.resolve("src/main/java/cn/oyzh/easyshell/tabs/ShellTabPane.java")));
        // 清单：id=jfxvnc，锚点类在 jfxvnc-net.jar，libraries 列全 jfxvnc + netty
        assertTrue("清单应声明 jfxvnc 伪协议", drivers.contains("\"id\": \"jfxvnc\""));
        assertTrue("锚点类应为 jfxvnc-net 的 ProtocolConfiguration",
                drivers.contains("org.jfxvnc.net.rfb.render.ProtocolConfiguration"));
        assertTrue("清单应列出 jfxvnc-ui", drivers.contains("org.jfxvnc:jfxvnc-ui:"));
        assertTrue("清单应列出 netty 全家桶（netty-handler-proxy）", drivers.contains("io.netty:netty-handler-proxy:"));
        // 发行包排除 jfxvnc + netty（各一次，位于 excludes 而非 dependencies）
        assertTrue("发行包应排除 jfxvnc-net", appPom.split("<artifactId>jfxvnc-net</artifactId>", -1).length == 2);
        assertTrue("发行包应排除 netty-handler", appPom.split("<artifactId>netty-handler</artifactId>", -1).length == 2);
        assertTrue("发行包应排除 netty-handler-proxy", appPom.split("<artifactId>netty-handler-proxy</artifactId>", -1).length == 2);
        // 门控方法存在，且 VNC 分支在构造 tab 前调用
        assertTrue("门控应提供 verifyBeforeVNC", guard.contains("public static boolean verifyBeforeVNC()"));
        assertTrue("门控应提供 vncInstalled", guard.contains("static boolean vncInstalled("));
        int guardAt = tabPane.indexOf("verifyBeforeVNC()");
        int tabAt = tabPane.indexOf("ShellVNCTab.of(connect)");
        assertTrue("VNC 分支应先校验门控再构造 tab", guardAt >= 0 && tabAt >= 0 && guardAt < tabAt);
    }

    /**
     * 旧 VNC 实现（vnc1 + fx-vnc 的 com.glavsoft/cn.oyzh.fx.vnc 旧类）整段注释停用，
     * 新枚举在 cn.oyzh.fx.vnc 重新定义，ComboBox 改用新枚举，且新 VNC 真正应用 cursor/encoding 设置。
     */
    @Test
    public void legacyVncDisabledAndSettingsApplied() throws Exception {
        // 旧 vnc1 三个 Java 文件全文注释（每行均为 // 注释，无活代码）
        for (String rel : new String[]{
                "src/main/java/cn/oyzh/easyshell/vnc1/ShellVNCClient.java",
                "src/main/java/cn/oyzh/easyshell/tabs/vnc1/ShellVNCTab.java",
                "src/main/java/cn/oyzh/easyshell/tabs/vnc1/ShellVNCTabController.java"}) {
            String src = read(EASYSHELL.resolve(rel));
            assertTrue(rel + " 应有停用标记", src.contains("[DISABLED]"));
            for (String line : src.split("\n")) {
                if (line.trim().isEmpty() || line.trim().startsWith("//")) {
                    continue;
                }
                fail(rel + " 存在未注释的活代码: " + line.trim());
            }
        }
        // 旧 vnc1 FXML 整段注释
        String fxml = read(EASYSHELL.resolve("src/main/resources/tabs/vnc1/shellVNCTab.fxml"));
        assertTrue("vnc1 FXML 应有停用标记", fxml.contains("[DISABLED]"));
        assertTrue("vnc1 FXML 应整段包裹在注释中", fxml.contains("<!--\n"));
        // fx-vnc 旧实现全文注释（抽样 com.glavsoft 与 cn.oyzh.fx.vnc 旧类）
        for (String rel : new String[]{
                "com/glavsoft/rfb/protocol/Protocol.java",
                "com/glavsoft/rfb/encoding/EncodingType.java",
                "cn/oyzh/fx/vnc/VncFramebufferView.java"}) {
            String src = read(FX_BASE.resolve("fx-vnc/src/main/java/" + rel));
            assertTrue(rel + " 应有停用标记", src.contains("[DISABLED]"));
            for (String line : src.split("\n")) {
                if (line.trim().isEmpty() || line.trim().startsWith("//")) {
                    continue;
                }
                fail(rel + " 存在未注释的活代码: " + line.trim());
            }
        }
        // 新枚举在 cn.oyzh.fx.vnc 重新定义，且保留原 name 值（配置字符串通用）
        String encType = read(FX_BASE.resolve("fx-vnc/src/main/java/cn/oyzh/fx/vnc/EncodingType.java"));
        String cursorType = read(FX_BASE.resolve("fx-vnc/src/main/java/cn/oyzh/fx/vnc/LocalMouseCursorShape.java"));
        assertTrue("新 EncodingType 不应有停用标记", !encType.contains("[DISABLED]"));
        assertTrue("新 LocalMouseCursorShape 不应有停用标记", !cursorType.contains("[DISABLED]"));
        assertTrue("新枚举应保留 ZRLE 名称", encType.contains("\"ZRLE\""));
        assertTrue("新枚举应保留 default 光标名", cursorType.contains("\"default\""));
        // 两个 ComboBox 改用新枚举
        String cursorBox = read(EASYSHELL.resolve("src/main/java/cn/oyzh/easyshell/fx/vnc/ShellVNCCursorComboBox.java"));
        String encBox = read(EASYSHELL.resolve("src/main/java/cn/oyzh/easyshell/fx/vnc/ShellVNCEncodingComboBox.java"));
        assertTrue("光标下拉框应引用新枚举", cursorBox.contains("import cn.oyzh.fx.vnc.LocalMouseCursorShape;"));
        assertTrue("编码下拉框应引用新枚举", encBox.contains("import cn.oyzh.fx.vnc.EncodingType;"));
        assertFalse("光标下拉框不应再引用 com.glavsoft", cursorBox.contains("com.glavsoft"));
        assertFalse("编码下拉框不应再引用 com.glavsoft", encBox.contains("com.glavsoft"));
        // 新 VNC 真正应用 cursor/encoding 设置
        String client = read(EASYSHELL.resolve("src/main/java/cn/oyzh/easyshell/vnc/ShellVNCClient.java"));
        assertTrue("客户端应读取 encoding 设置", client.contains("getExtra(\"encoding\")"));
        assertTrue("客户端应读取 cursor 设置", client.contains("getExtra(\"cursor\")"));
        assertTrue("客户端应按编码设置开关", client.contains("setZrleEnc(") && client.contains("setHextileEnc("));
        assertTrue("客户端应按光标设置 clientCursor", client.contains("setClientCursor("));
    }

    /**
     * 光标偏移与连接卡顿修复：PointerEventHandler 注册 zoom 时同步当前值，
     * 且连接后不再强制同步 Full GC。
     */
    @Test
    public void cursorZoomAndNoFullGcFixes() throws Exception {
        String handler = stripLineComments(read(FX_BASE.resolve("fx-vnc/src/main/java/org/jfxvnc/ui/PointerEventHandler.java")));
        String client = stripLineComments(read(EASYSHELL.resolve("src/main/java/cn/oyzh/easyshell/vnc/ShellVNCClient.java")));
        // registerZoomLevel 应以 zoom.get() 初始化 zoomLevel，而不只是挂监听器
        int registerAt = handler.indexOf("public void registerZoomLevel(");
        assertTrue("应覆盖 PointerEventHandler.registerZoomLevel", registerAt >= 0);
        String registerBody = handler.substring(registerAt, handler.indexOf("}", registerAt));
        assertTrue("注册 zoom 时应立即同步当前值（zoomLevel = zoom.get()）",
                registerBody.contains("zoomLevel = zoom.get()"));
        assertTrue("坐标换算仍应除以 zoomLevel", handler.contains("event.getX() / zoomLevel"));
        // 客户端连接后不应再同步强制 Full GC（SystemUtil.gc() 已注释）
        assertFalse("连接后不应再同步 Full GC", client.contains("SystemUtil.gc()"));
        assertFalse("连接后不应改用同样 STW 的 gcLater", client.contains("SystemUtil.gcLater()"));
    }
}
