package cn.oyzh.easyshell.module;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import modulefixture.JarProbe;
import org.junit.Test;

import java.lang.ref.WeakReference;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * 可卸载模块类加载器的隔离与回收测试。
 *
 * @author oyzh
 * @since 2026-12-16
 */
public class ManagedModuleClassLoaderTest {

    /**
     * 应用自有模块类由模块加载器定义，与父加载器同名类副本隔离，关闭后可回收。
     *
     * @throws Exception 异常
     */
    @Test
    public void appOwnedClassIsDefinedByModuleLoaderAndReclaimable() throws Exception {
        UnloadRefs refs = loadAppOwnedClass();
        awaitCleared(refs.loader());
        assertNull("模块加载器应可被 GC 回收", refs.loader().get());
        assertNull("模块类元数据应随加载器卸载", refs.type().get());
    }

    /**
     * 在独立方法栈帧中加载应用自有模块类并关闭加载器，避免局部变量延续强引用。
     *
     * @return 弱引用集合
     * @throws Exception 异常
     */
    private static UnloadRefs loadAppOwnedClass() throws Exception {
        ModuleSpec spec = ModuleSpec.builder("smb").owned("cn.oyzh.easyshell.smb").build();
        ManagedModuleClassLoader loader = new ManagedModuleClassLoader("smb", spec, new URL[0]);
        Class<?> type = loader.loadClass("cn.oyzh.easyshell.smb.ShellSMBClient");
        assertSame("模块自有类由模块加载器定义", loader, type.getClassLoader());
        assertTrue("模块类应实现共享接口", ShellBaseClient.class.isAssignableFrom(type));
        assertTrue("模块类计数递增", loader.definedClassCount() > 0);
        Class<?> parentType = Class.forName("cn.oyzh.easyshell.smb.ShellSMBClient", false,
                ShellBaseClient.class.getClassLoader());
        assertNotSame("与父加载器确实不是同一份类", parentType, type);
        UnloadRefs refs = new UnloadRefs(new WeakReference<>(loader), new WeakReference<>(type));
        loader.close();
        return refs;
    }

    /**
     * 驱动 jar 中的类由模块加载器子优先定义，与父加载器同类副本隔离，关闭后可回收。
     *
     * @throws Exception 异常
     */
    @Test
    public void libraryJarClassIsolatedChildFirstAndReclaimable() throws Exception {
        Path jar = createProbeJar();
        try {
            UnloadRefs refs = loadJarProbe(jar);
            awaitCleared(refs.loader());
            assertNull("模块加载器应可被 GC 回收", refs.loader().get());
            assertNull("jar 中定义的类元数据应随加载器卸载", refs.type().get());
        } finally {
            Files.deleteIfExists(jar);
        }
    }

    /**
     * 在独立方法栈帧中加载 jar 探针并关闭加载器。
     *
     * @param jar 探针 jar
     * @return 弱引用集合
     * @throws Exception 异常
     */
    private static UnloadRefs loadJarProbe(Path jar) throws Exception {
        ManagedModuleClassLoader loader = new ManagedModuleClassLoader("probe",
                ModuleSpec.builder("probe").build(), new URL[]{jar.toUri().toURL()});
        Class<?> type = loader.loadClass("modulefixture.JarProbe");
        assertSame("jar 中的类由模块加载器定义（子优先）", loader, type.getClassLoader());
        assertNotSame("与父加载器同类副本隔离", JarProbe.class, type);
        assertEquals("module-jar-probe", type.getField("MARKER").get(null));
        assertSame("共享类仍委托父加载器", ShellConnect.class,
                loader.loadClass("cn.oyzh.easyshell.domain.ShellConnect"));
        UnloadRefs refs = new UnloadRefs(new WeakReference<>(loader), new WeakReference<>(type));
        loader.close();
        return refs;
    }

    /**
     * 把编译后的探针类打包成单类 jar。
     *
     * @return 临时 jar 路径
     * @throws Exception 异常
     */
    private static Path createProbeJar() throws Exception {
        Path classesDir = Path.of(JarProbe.class.getProtectionDomain()
                .getCodeSource().getLocation().toURI());
        byte[] bytes = Files.readAllBytes(classesDir.resolve("modulefixture/JarProbe.class"));
        Path jar = Files.createTempFile("module-probe-", ".jar");
        try (JarOutputStream output = new JarOutputStream(Files.newOutputStream(jar))) {
            output.putNextEntry(new JarEntry("modulefixture/JarProbe.class"));
            output.write(bytes);
            output.closeEntry();
        }
        return jar;
    }

    /**
     * 关闭后的加载器拒绝加载尚未定义的自有类，清理动作只执行一次。
     *
     * @throws Exception 异常
     */
    @Test
    public void closedLoaderRejectsNewIsolatedClassAndRunsCloseActionOnce() throws Exception {
        ModuleSpec spec = ModuleSpec.builder("smb").owned("cn.oyzh.easyshell.smb").build();
        ManagedModuleClassLoader loader = new ManagedModuleClassLoader("smb", spec, new URL[0]);
        AtomicInteger closeCount = new AtomicInteger();
        loader.addCloseAction(closeCount::incrementAndGet);
        loader.close();
        loader.close();
        assertEquals("关闭动作幂等", 1, closeCount.get());
        try {
            loader.loadClass("cn.oyzh.easyshell.smb.ShellSMBFile");
            fail("closed loader should reject new module class");
        } catch (ClassNotFoundException expected) {
            // 预期异常
        }
    }

    /**
     * 循环触发 GC 等待弱引用被清除。
     *
     * @param ref 弱引用
     * @throws InterruptedException 中断
     */
    private static void awaitCleared(WeakReference<?> ref) throws InterruptedException {
        for (int i = 0; i < 100 && ref.get() != null; i++) {
            System.gc();
            System.runFinalization();
            Thread.sleep(30L);
        }
    }

    /**
     * 待回收的加载器与类弱引用。
     *
     * @param loader 加载器弱引用
     * @param type   类弱引用
     */
    private record UnloadRefs(WeakReference<ClassLoader> loader, WeakReference<Class<?>> type) {
    }
}
