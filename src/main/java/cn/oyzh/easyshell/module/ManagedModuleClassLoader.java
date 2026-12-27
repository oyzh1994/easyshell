package cn.oyzh.easyshell.module;

import cn.oyzh.common.log.JulLog;

import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.net.URLClassLoader;
import java.net.URLConnection;
import java.security.CodeSource;
import java.security.ProtectionDomain;
import java.security.cert.Certificate;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 可卸载的模块类加载器。
 *
 * <p>把「协议实现包 + 协议驱动类库」收敛到一个可整体丢弃的加载器里：</p>
 * <ul>
 *     <li>{@link ModuleSpec#owns(String)} 命中的类由本加载器从应用类路径资源读取
 *         字节码并定义，因此本项目的模块实现类也能随模块一起卸载，不需要单独拆包；</li>
 *     <li>驱动目录 jar 中存在的类优先由本加载器定义（子优先），与构建类路径上的
 *         同类副本隔离；jar 缺失时回退父加载器，开发态仍可运行；</li>
 *     <li>其余类（JDK、JavaFX、UI 框架、领域模型、日志门面等）委托父加载器，
 *         保证跨边界类型只有一份，不会出现 ClassCastException。</li>
 * </ul>
 *
 * <p>关闭时执行清理动作并关闭驱动 jar 句柄；调用方移除所有引用后，本加载器定义的
 * 类元数据即可在 GC 时释放。</p>
 *
 * @author oyzh
 * @since 2026-12-16
 */
public final class ManagedModuleClassLoader extends ClassLoader implements Closeable {

    /**
     * 默认强制父优先的前缀：JDK、JavaFX、应用共享层、日志门面。
     */
    private static final List<String> DEFAULT_PARENT_FIRST_PREFIXES = List.of(
            "java.", "javax.", "jdk.", "sun.", "com.sun.", "javafx.", "org.w3c.", "org.xml.",
            "org.slf4j.", "ch.qos.logback.", "org.apache.logging.", "cn.oyzh.");

    /**
     * 模块键。
     */
    private final String key;

    /**
     * 模块规格。
     */
    private final ModuleSpec spec;

    /**
     * 驱动 jar 查找器：只用来查资源与读字节，不直接定义类。
     */
    private final URLClassLoader libraryLoader;

    /**
     * 关闭前执行的清理动作。
     */
    private final List<Runnable> closeActions = new CopyOnWriteArrayList<>();

    /**
     * 是否已关闭。
     */
    private final AtomicBoolean closed = new AtomicBoolean();

    /**
     * 本加载器已定义类数量，用于诊断。
     */
    private final AtomicInteger definedCount = new AtomicInteger();

    /**
     * 模块类保护域：代码源指向应用自身，供依赖代码源的资源/路径解析使用。
     */
    private final ProtectionDomain protectionDomain;

    /**
     * 构造模块类加载器（父加载器为定义本类的加载器）。
     *
     * @param key          模块键
     * @param spec         模块规格
     * @param libraryJars  驱动类库 jar 列表，可为空
     */
    public ManagedModuleClassLoader(String key, ModuleSpec spec, URL[] libraryJars) {
        this(key, spec, libraryJars, ManagedModuleClassLoader.class.getClassLoader());
    }

    /**
     * 构造模块类加载器。
     *
     * @param key         模块键
     * @param spec        模块规格
     * @param libraryJars 驱动类库 jar 列表，可为空
     * @param parent      父加载器，可为空（回退系统加载器）
     */
    public ManagedModuleClassLoader(String key, ModuleSpec spec, URL[] libraryJars, ClassLoader parent) {
        super(resolveParent(parent));
        if (spec == null) {
            throw new IllegalArgumentException("module spec is required");
        }
        this.key = key == null ? "" : key;
        this.spec = spec;
        URL[] urls = libraryJars == null ? new URL[0] : libraryJars;
        this.libraryLoader = urls.length == 0 ? null : new URLClassLoader(urls, null);
        this.protectionDomain = createProtectionDomain();
    }

    /**
     * 解析父加载器。
     *
     * @param parent 传入的父加载器
     * @return 父加载器
     */
    private static ClassLoader resolveParent(ClassLoader parent) {
        if (parent != null) {
            return parent;
        }
        ClassLoader loader = ManagedModuleClassLoader.class.getClassLoader();
        return loader == null ? ClassLoader.getSystemClassLoader() : loader;
    }

    /**
     * 创建模块类保护域。
     *
     * @return 保护域
     */
    private ProtectionDomain createProtectionDomain() {
        URL location = null;
        try {
            ProtectionDomain domain = ManagedModuleClassLoader.class.getProtectionDomain();
            CodeSource source = domain == null ? null : domain.getCodeSource();
            location = source == null ? null : source.getLocation();
        } catch (Exception ex) {
            JulLog.debug("resolve module code source failed", ex);
        }
        if (location == null) {
            return null;
        }
        return new ProtectionDomain(new CodeSource(location, (Certificate[]) null), null, this, null);
    }

    /**
     * 获取模块键。
     *
     * @return 模块键
     */
    public String key() {
        return this.key;
    }

    /**
     * 获取模块规格。
     *
     * @return 模块规格
     */
    public ModuleSpec spec() {
        return this.spec;
    }

    /**
     * 是否已关闭。
     *
     * @return 已关闭返回 true
     */
    public boolean isClosed() {
        return this.closed.get();
    }

    /**
     * 本加载器已定义的类数量。
     *
     * @return 已定义类数量
     */
    public int definedClassCount() {
        return this.definedCount.get();
    }

    /**
     * 注册关闭前清理动作；已关闭时立即执行。
     *
     * @param action 清理动作
     */
    public void addCloseAction(Runnable action) {
        if (action == null) {
            return;
        }
        if (this.closed.get()) {
            this.runCloseAction(action);
            return;
        }
        this.closeActions.add(action);
        if (this.closed.get() && this.closeActions.remove(action)) {
            this.runCloseAction(action);
        }
    }

    /**
     * 加载类：自有包与驱动 jar 中存在的类由本加载器定义，其余父优先。
     *
     * @param name    类名
     * @param resolve 是否链接
     * @return 类对象
     * @throws ClassNotFoundException 类不存在或模块已关闭
     */
    @Override
    protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
        synchronized (this.getClassLoadingLock(name)) {
            Class<?> type = this.findLoadedClass(name);
            if (type == null) {
                type = this.loadIsolated(name);
                if (type == null) {
                    type = this.getParent().loadClass(name);
                }
            }
            if (resolve) {
                this.resolveClass(type);
            }
            return type;
        }
    }

    /**
     * 按模块规则尝试本地定义类。
     *
     * @param name 类名
     * @return 类对象；应交给父加载器时返回 null
     * @throws ClassNotFoundException 模块已关闭或自有类资源缺失
     */
    private Class<?> loadIsolated(String name) throws ClassNotFoundException {
        if (this.spec.owns(name)) {
            if (this.closed.get()) {
                throw new ClassNotFoundException(name + " (module is closed: " + this.key + ")");
            }
            byte[] bytes = this.readAppClass(name);
            if (bytes == null) {
                throw new ClassNotFoundException(name + " (missing module class resource)");
            }
            return this.defineModuleClass(name, bytes);
        }
        if (this.libraryLoader != null && !this.isParentFirst(name)) {
            byte[] bytes = this.readLibraryClass(name);
            if (bytes != null) {
                if (this.closed.get()) {
                    throw new ClassNotFoundException(name + " (module is closed: " + this.key + ")");
                }
                return this.defineModuleClass(name, bytes);
            }
        }
        return null;
    }

    /**
     * 是否为强制父优先的共享类。
     *
     * @param name 类名
     * @return 父优先返回 true
     */
    private boolean isParentFirst(String name) {
        if (this.spec.owns(name)) {
            return false;
        }
        for (String prefix : DEFAULT_PARENT_FIRST_PREFIXES) {
            if (name.startsWith(prefix)) {
                return true;
            }
        }
        return this.spec.shared(name);
    }

    /**
     * 从应用类路径资源读取类字节码。
     *
     * @param name 类名
     * @return 字节码，不存在返回 null
     */
    private byte[] readAppClass(String name) {
        String resource = name.replace('.', '/') + ".class";
        ClassLoader parent = this.getParent();
        try (InputStream stream = parent == null
                ? ClassLoader.getSystemResourceAsStream(resource)
                : parent.getResourceAsStream(resource)) {
            return stream == null ? null : stream.readAllBytes();
        } catch (IOException ex) {
            JulLog.debug("read module class resource failed: " + name, ex);
            return null;
        }
    }

    /**
     * 从驱动 jar 读取类字节码。
     *
     * @param name 类名
     * @return 字节码，jar 中没有返回 null
     */
    private byte[] readLibraryClass(String name) {
        String resource = name.replace('.', '/') + ".class";
        URL url = this.libraryLoader.findResource(resource);
        if (url == null) {
            return null;
        }
        try {
            URLConnection connection = url.openConnection();
            connection.setUseCaches(false);
            try (InputStream stream = connection.getInputStream()) {
                return stream.readAllBytes();
            }
        } catch (IOException ex) {
            JulLog.debug("read module library class failed: " + name, ex);
            return null;
        }
    }

    /**
     * 在本加载器内定义模块类。
     *
     * @param name  类名
     * @param bytes 字节码
     * @return 类对象
     */
    private Class<?> defineModuleClass(String name, byte[] bytes) {
        this.ensurePackage(name);
        this.definedCount.incrementAndGet();
        if (this.protectionDomain != null) {
            return this.defineClass(name, bytes, 0, bytes.length, this.protectionDomain);
        }
        return this.defineClass(name, bytes, 0, bytes.length);
    }

    /**
     * 确保类所在包已在本加载器中定义。
     *
     * @param name 类名
     */
    private void ensurePackage(String name) {
        int index = name.lastIndexOf('.');
        if (index <= 0) {
            return;
        }
        String packageName = name.substring(0, index);
        if (this.getDefinedPackage(packageName) != null) {
            return;
        }
        try {
            this.definePackage(packageName, null, null, null, null, null, null, null);
        } catch (IllegalArgumentException ex) {
            // 并发定义同名包时忽略
        }
    }

    /**
     * 查找驱动 jar 中的资源。
     *
     * @param name 资源路径
     * @return 资源 URL，不存在返回 null
     */
    @Override
    protected URL findResource(String name) {
        if (this.libraryLoader != null) {
            return this.libraryLoader.findResource(name);
        }
        return null;
    }

    /**
     * 查找驱动 jar 中的全部同名资源。
     *
     * @param name 资源路径
     * @return 资源枚举
     * @throws IOException 查找失败
     */
    @Override
    protected Enumeration<URL> findResources(String name) throws IOException {
        if (this.libraryLoader != null) {
            return this.libraryLoader.findResources(name);
        }
        return Collections.emptyEnumeration();
    }

    /**
     * 关闭加载器：执行清理动作并释放驱动 jar 句柄，重复调用无副作用。
     *
     * @throws IOException 关闭失败
     */
    @Override
    public void close() throws IOException {
        if (!this.closed.compareAndSet(false, true)) {
            return;
        }
        for (Runnable action : this.closeActions) {
            this.runCloseAction(action);
        }
        this.closeActions.clear();
        if (this.libraryLoader != null) {
            this.libraryLoader.close();
        }
    }

    /**
     * 执行单个清理动作，失败不影响后续清理与关闭。
     *
     * @param action 清理动作
     */
    private void runCloseAction(Runnable action) {
        try {
            action.run();
        } catch (Throwable ex) {
            JulLog.debug("module classloader close action failed: " + this.key, ex);
        }
    }
}
