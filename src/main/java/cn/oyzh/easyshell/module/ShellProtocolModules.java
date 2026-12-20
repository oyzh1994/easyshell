package cn.oyzh.easyshell.module;

import cn.oyzh.common.driver.DriverPackage;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellDriverClassLoaders;
import cn.oyzh.easyshell.driver.ShellProtocolDriverRegistry;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.fx.plus.window.StageManager;
import javafx.stage.Window;

import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 协议模块入口：按协议从可卸载类加载器创建客户端、标签页与连接编辑窗口。
 *
 * <p>共享层只通过本类及 {@link ModuleManaged} 访问模块实现，类的全限定名以字符串
 * 出现在注册表中，因此共享类的常量池不会直接引用模块类，模块加载器在空闲后才会
 * 真正可被回收。模块实现类由应用自身类路径资源定义，第三方协议类库取自驱动目录
 * 当前生效版本（未安装时回退父加载器，开发态直接用构建类路径）。</p>
 *
 * <p>目前接入的协议见 {@link #DEFINITIONS}；新增协议只需：声明 owns 包前缀、客户端/标签页
 * 类名，把共享层对实现类的直接引用（客户端工厂、标签页分派、连接编辑窗口）改为本类入口，
 * 并让对应实例实现 {@link ModuleManaged}。</p>
 *
 * @author oyzh
 * @since 2026-12-16
 */
public final class ShellProtocolModules {

    /**
     * SMB 协议模块标识。
     */
    public static final String SMB = "smb";

    /**
     * FTP 协议模块标识。
     */
    public static final String FTP = "ftp";

    /**
     * Webdav 协议模块标识。
     */
    public static final String WEBDAV = "webdav";

    /**
     * IPMI 协议模块标识。
     */
    public static final String IPMI = "ipmi";

    /**
     * 连接编辑窗口持有的租约属性键。
     */
    private static final String LEASE_PROPERTY = "easyshell.module.lease";

    /**
     * 已接入协议的模块定义。
     */
    private static final Map<String, ModuleDefinition> DEFINITIONS = Map.of(
            SMB, new ModuleDefinition(
                    ModuleSpec.builder(SMB)
                            .owned("cn.oyzh.easyshell.smb")
                            .owned("cn.oyzh.easyshell.tabs.smb")
                            .owned("cn.oyzh.easyshell.fx.smb")
                            .owned("cn.oyzh.easyshell.controller.connect.smb")
                            .build(),
                    "cn.oyzh.easyshell.smb.ShellSMBClient",
                    "cn.oyzh.easyshell.tabs.smb.ShellSMBTab",
                    null),
            FTP, new ModuleDefinition(
                    ModuleSpec.builder(FTP)
                            .owned("cn.oyzh.easyshell.ftp")
                            .owned("cn.oyzh.easyshell.tabs.ftp")
                            .owned("cn.oyzh.easyshell.fx.ftp")
                            .owned("cn.oyzh.easyshell.controller.connect.ftp")
                            .build(),
                    "cn.oyzh.easyshell.ftp.ShellFTPClient",
                    "cn.oyzh.easyshell.tabs.ftp.ShellFTPTab",
                    null),
            WEBDAV, new ModuleDefinition(
                    ModuleSpec.builder(WEBDAV)
                            .owned("cn.oyzh.easyshell.webdav")
                            .owned("cn.oyzh.easyshell.tabs.webdav")
                            .owned("cn.oyzh.easyshell.fx.webdav")
                            .owned("cn.oyzh.easyshell.controller.connect.webdav")
                            .build(),
                    "cn.oyzh.easyshell.webdav.ShellWebdavClient",
                    "cn.oyzh.easyshell.tabs.webdav.ShellWebdavTab",
                    null),
            IPMI, new ModuleDefinition(
                    ModuleSpec.builder(IPMI)
                            .owned("cn.oyzh.easyshell.ipmi")
                            .owned("cn.oyzh.easyshell.tabs.ipmi")
                            .owned("cn.oyzh.easyshell.controller.connect.ipmi")
                            .build(),
                    "cn.oyzh.easyshell.ipmi.ShellIpmiClient",
                    "cn.oyzh.easyshell.tabs.ipmi.ShellIpmiTab",
                    "cn.oyzh.easyshell.tabs.ipmi.ShellIpmiBatchToolTab"));

    /**
     * 模块加载器池。
     */
    private static final ModuleClassLoaderPool POOL = new ModuleClassLoaderPool();

    /**
     * 构造ShellProtocolModules实例
     */
    private ShellProtocolModules() {
    }

    /**
     * 获取模块加载器池。
     *
     * @return 模块加载器池
     */
    public static ModuleClassLoaderPool pool() {
        return POOL;
    }

    /**
     * 协议是否已接入模块隔离。
     *
     * @param protocol 协议标识
     * @return 已接入返回 true
     */
    public static boolean isModuleProtocol(String protocol) {
        return protocol != null && DEFINITIONS.containsKey(protocol);
    }

    /**
     * 获取已接入协议的模块规格列表（供隔离检查与诊断使用）。
     *
     * @return 模块规格列表
     */
    static List<ModuleSpec> moduleSpecs() {
        List<ModuleSpec> specs = new ArrayList<>(DEFINITIONS.size());
        for (ModuleDefinition definition : DEFINITIONS.values()) {
            specs.add(definition.spec);
        }
        return specs;
    }

    /**
     * 获取协议模块租约。
     *
     * @param protocol 协议标识
     * @return 模块租约，使用完毕必须关闭
     */
    public static ModuleLease acquire(String protocol) {
        ModuleDefinition definition = definition(protocol);
        try {
            return POOL.acquire(definition.id, () -> createLoader(definition));
        } catch (IOException ex) {
            throw new IllegalStateException("acquire module classloader failed: " + protocol, ex);
        }
    }

    /**
     * 通过模块加载器创建协议客户端。
     *
     * @param protocol 协议标识
     * @param connect  连接
     * @param <T>      客户端类型
     * @return 客户端
     */
    public static <T extends ShellBaseClient> T newClient(String protocol, ShellConnect connect) {
        ModuleDefinition definition = definition(protocol);
        ModuleLease lease = acquire(protocol);
        boolean bound = false;
        ClassLoader previous = swapContextClassLoader(lease.loader());
        try {
            // TODO(reflect): 模块实现类由隔离加载器定义，共享层不能直接引用其类型或构造器，
            //     只能按注册类名反射装载与实例化，确保共享类常量池不钉住模块加载器。
            Class<?> clientClass = Class.forName(definition.clientClass, true, lease.loader());
            Object client = clientClass.getConstructor(ShellConnect.class).newInstance(connect);
            if (!(client instanceof ShellBaseClient)) {
                throw new IllegalStateException("not a ShellBaseClient: " + definition.clientClass);
            }
            bound = bindLease(client, lease);
            return (T) client;
        } catch (InvocationTargetException ex) {
            throw propagate(ex.getCause());
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException("create protocol client failed: " + definition.id, ex);
        } finally {
            restoreContextClassLoader(lease.loader(), previous);
            if (!bound) {
                lease.close();
            }
        }
    }

    /**
     * 通过模块加载器创建连接标签页。
     *
     * @param protocol 协议标识
     * @param connect  连接
     * @return 标签页
     */
    public static FXTab newConnectTab(String protocol, ShellConnect connect) {
        ModuleDefinition definition = definition(protocol);
        ModuleLease lease = acquire(protocol);
        boolean bound = false;
        ClassLoader previous = swapContextClassLoader(lease.loader());
        try {
            Class<?> tabClass = Class.forName(definition.tabClass, true, lease.loader());
            Method factory = tabClass.getMethod("of", ShellConnect.class);
            Object tab = factory.invoke(null, connect);
            if (!(tab instanceof FXTab fxTab)) {
                throw new IllegalStateException("not a FXTab: " + definition.tabClass);
            }
            bound = bindLease(tab, lease);
            return fxTab;
        } catch (InvocationTargetException ex) {
            throw propagate(ex.getCause());
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException("create protocol tab failed: " + definition.id, ex);
        } finally {
            restoreContextClassLoader(lease.loader(), previous);
            if (!bound) {
                lease.close();
            }
        }
    }

    /**
     * 通过模块加载器创建工具窗口标签页。
     *
     * @param protocol 协议标识
     * @return 标签页
     */
    public static FXTab newToolTab(String protocol) {
        ModuleDefinition definition = definition(protocol);
        if (definition.toolTabClass == null) {
            throw new IllegalArgumentException("protocol module has no tool tab: " + protocol);
        }
        ModuleLease lease = acquire(protocol);
        boolean bound = false;
        ClassLoader previous = swapContextClassLoader(lease.loader());
        try {
            // 模块实现类由隔离加载器定义，共享层不能直接引用其类型，只能按注册类名反射创建标签页
            Class<?> tabClass = Class.forName(definition.toolTabClass, true, lease.loader());
            Object tab = tabClass.getMethod("of").invoke(null);
            if (!(tab instanceof FXTab fxTab)) {
                throw new IllegalStateException("not a FXTab: " + definition.toolTabClass);
            }
            bound = bindLease(fxTab, lease);
            return fxTab;
        } catch (InvocationTargetException ex) {
            throw propagate(ex.getCause());
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException("create protocol tool tab failed: " + definition.id, ex);
        } finally {
            restoreContextClassLoader(lease.loader(), previous);
            if (!bound) {
                lease.close();
            }
        }
    }

    /**
     * 通过模块加载器打开连接编辑窗口，并让窗口显示期间持有租约。
     *
     * @param protocol        协议标识
     * @param controllerClass 窗口控制器全限定名
     * @param owner           父窗口，可为空
     * @param propKey         传入属性键，可为空
     * @param prop            传入属性值，可为空
     * @return 窗口适配器
     */
    public static StageAdapter displayConnectStage(String protocol, String controllerClass, Window owner,
                                                   String propKey, Object prop) {
        definition(protocol);
        ModuleLease lease = acquire(protocol);
        boolean handedOff = false;
        ClassLoader previous = swapContextClassLoader(lease.loader());
        try {
            Class<?> type = Class.forName(controllerClass, true, lease.loader());
            StageAdapter adapter = StageManager.parseStage(type, owner);
            if (adapter == null) {
                return null;
            }
            if (adapter.hasProp(LEASE_PROPERTY)) {
                // 窗口已在显示中，复用原有租约，本次获取的租约在 finally 归还
                JulLog.debug("reuse protocol connect stage with existing lease: " + controllerClass);
            } else {
                adapter.setProp(LEASE_PROPERTY, lease);
                adapter.stage().showingProperty().addListener((observable, oldValue, showing) -> {
                    if (!showing) {
                        Object value = adapter.removeProp(LEASE_PROPERTY);
                        if (value instanceof ModuleLease held) {
                            held.close();
                        }
                    }
                });
                handedOff = true;
            }
            if (propKey != null) {
                adapter.setProp(propKey, prop);
            }
            try {
                adapter.display();
            } catch (RuntimeException | Error ex) {
                if (handedOff) {
                    Object value = adapter.removeProp(LEASE_PROPERTY);
                    if (value instanceof ModuleLease held) {
                        held.close();
                    }
                    handedOff = false;
                }
                throw ex;
            }
            return adapter;
        } catch (ClassNotFoundException ex) {
            throw new IllegalStateException("load protocol controller failed: " + controllerClass, ex);
        } finally {
            restoreContextClassLoader(lease.loader(), previous);
            if (!handedOff) {
                lease.close();
            }
        }
    }

    /**
     * 解析协议模块定义。
     *
     * @param protocol 协议标识
     * @return 模块定义
     */
    private static ModuleDefinition definition(String protocol) {
        ModuleDefinition definition = protocol == null ? null : DEFINITIONS.get(protocol);
        if (definition == null) {
            throw new IllegalArgumentException("protocol module not registered: " + protocol);
        }
        return definition;
    }

    /**
     * 创建模块加载器：驱动目录存在当前生效版本时把 jar 交给模块，不存在则回退父加载器。
     *
     * @param definition 模块定义
     * @return 模块类加载器
     */
    private static ManagedModuleClassLoader createLoader(ModuleDefinition definition) {
        return new ManagedModuleClassLoader(definition.id, definition.spec, driverJars(definition.id));
    }

    /**
     * 解析协议当前生效版本的驱动 jar。
     *
     * @param protocol 协议标识
     * @return jar URL 列表，未安装返回空数组
     */
    private static URL[] driverJars(String protocol) {
        try {
            DriverPackage driverPackage = ShellProtocolDriverRegistry.INSTANCE.findByProtocol(protocol);
            if (driverPackage == null) {
                return new URL[0];
            }
            List<Path> jars = ShellDriverClassLoaders.jars(driverPackage);
            if (jars == null || jars.isEmpty()) {
                return new URL[0];
            }
            List<URL> urls = new ArrayList<>(jars.size());
            for (Path jar : jars) {
                if (jar != null && Files.isRegularFile(jar)) {
                    urls.add(jar.toUri().toURL());
                }
            }
            return urls.toArray(new URL[0]);
        } catch (Exception ex) {
            JulLog.debug("resolve protocol module jars failed: " + protocol, ex);
            return new URL[0];
        }
    }

    /**
     * 绑定租约到模块实例；未实现 {@link ModuleManaged} 视为模块接入不完整，直接失败。
     *
     * @param instance 模块实例
     * @param lease    模块租约
     * @return 恒为 true
     * @throws IllegalStateException 实例未实现 {@link ModuleManaged}
     */
    private static boolean bindLease(Object instance, ModuleLease lease) {
        if (instance instanceof ModuleManaged managed) {
            managed.onModuleLease(lease);
            return true;
        }
        throw new IllegalStateException("module instance does not implement ModuleManaged: "
                + instance.getClass().getName());
    }

    /**
     * 切换当前线程上下文类加载器。
     *
     * @param loader 目标类加载器
     * @return 原上下文类加载器
     */
    private static ClassLoader swapContextClassLoader(ClassLoader loader) {
        Thread thread = Thread.currentThread();
        ClassLoader previous = thread.getContextClassLoader();
        thread.setContextClassLoader(loader);
        return previous;
    }

    /**
     * 恢复当前线程上下文类加载器。
     *
     * @param installed 本次设置的类加载器
     * @param previous  原上下文类加载器
     */
    private static void restoreContextClassLoader(ClassLoader installed, ClassLoader previous) {
        Thread thread = Thread.currentThread();
        if (thread.getContextClassLoader() == installed) {
            thread.setContextClassLoader(previous);
        }
    }

    /**
     * 把模块入口反射调用的异常还原为调用方可处理的异常。
     *
     * @param cause 原始异常
     * @return 运行时异常
     */
    private static RuntimeException propagate(Throwable cause) {
        if (cause instanceof RuntimeException runtime) {
            return runtime;
        }
        if (cause instanceof Error error) {
            throw error;
        }
        return new IllegalStateException("invoke protocol module entry failed", cause);
    }

    /**
     * 协议模块定义。
     */
    private static final class ModuleDefinition {

        /**
         * 模块标识。
         */
        private final String id;

        /**
         * 加载规格。
         */
        private final ModuleSpec spec;

        /**
         * 客户端类全限定名。
         */
        private final String clientClass;

        /**
         * 连接标签页类全限定名。
         */
        private final String tabClass;

        /**
         * 工具窗口标签页类全限定名（无则 null）。
         */
        private final String toolTabClass;

        /**
         * 构造ModuleDefinition实例
         *
         * @param spec         加载规格
         * @param clientClass  客户端类全限定名
         * @param tabClass     标签页类全限定名
         * @param toolTabClass 工具窗口标签页类全限定名
         */
        private ModuleDefinition(ModuleSpec spec, String clientClass, String tabClass, String toolTabClass) {
            this.id = spec.id();
            this.spec = spec;
            this.clientClass = clientClass;
            this.tabClass = tabClass;
            this.toolTabClass = toolTabClass;
        }
    }
}
