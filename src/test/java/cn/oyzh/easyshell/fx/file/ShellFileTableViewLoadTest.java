package cn.oyzh.easyshell.fx.file;

import cn.oyzh.easyshell.file.ShellFile;
import cn.oyzh.easyshell.file.ShellFileClient;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import javafx.application.Platform;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * 文件表格并发加载回归测试。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellFileTableViewLoadTest {

    /**
     * 测试用文件表格
     */
    private static class TestFileTableView extends ShellFileTableView<ShellFileClient<ShellFile>, ShellFile> {
    }

    @BeforeClass
    public static void startJavaFx() {
        JavaFxToolkitSupport.ensureStarted();
    }

    @Test
    public void loadFileOnFxThreadDuringLoadingDoesNotBlockOrTimeout() throws Exception {
        AtomicInteger lsCount = new AtomicInteger();
        ShellFileClient<ShellFile> client = createClient(lsCount);
        TestFileTableView table = new TestFileTableView();
        table.setClient(client);
        AtomicReference<Throwable> fxError = new AtomicReference<>();
        runFx(() -> {
            table.setLocation("/old");
            table.loadFile();
            // 等待后台加载进入批次处理（此时后台线程会等待 FX 线程更新表格）
            try {
                Thread.sleep(150);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
            // 模拟 FX 线程在加载过程中再次加载新目录，改造前会在此死等并抛出 load timeout
            long start = System.currentTimeMillis();
            try {
                table.setLocation("/new");
                table.loadFile();
            } catch (Throwable ex) {
                fxError.set(ex);
            }
            long cost = System.currentTimeMillis() - start;
            assertTrue("loadFile on fx thread blocked: " + cost + "ms", cost < 1000);
        });
        if (fxError.get() != null) {
            throw new AssertionError("loadFile on fx thread failed", fxError.get());
        }
        // 等待加载完成
        long deadline = System.currentTimeMillis() + 8000;
        while (table.isLoading() && System.currentTimeMillis() < deadline) {
            Thread.sleep(20);
        }
        assertTrue("load timeout", !table.isLoading());
        List<String> names = new ArrayList<>();
        runFx(() -> {
            for (ShellFile file : table.getItems()) {
                names.add(file.getFileName());
            }
        });
        assertEquals(List.of("new-1.txt", "new-2.txt"), names);
        assertTrue(lsCount.get() >= 2);
    }

    private static ShellFileClient<ShellFile> createClient(AtomicInteger lsCount) {
        InvocationHandler handler = (proxy, method, args) -> {
            String name = method.getName();
            if ("lsFileBatch".equals(name)) {
                String path = (String) args[0];
                @SuppressWarnings("unchecked")
                Consumer<List<ShellFile>> callback = (Consumer<List<ShellFile>>) args[1];
                int batchSize = (Integer) args[2];
                List<ShellFile> batch = new ArrayList<>();
                for (ShellFile file : listFiles(path, lsCount)) {
                    batch.add(file);
                    if (batch.size() >= batchSize) {
                        callback.accept(batch);
                        batch = new ArrayList<>();
                    }
                }
                if (!batch.isEmpty()) {
                    callback.accept(batch);
                }
                return null;
            }
            if ("connectTimeout".equals(name)) {
                return 300;
            }
            return defaultValue(method.getReturnType());
        };
        return castProxy(Proxy.newProxyInstance(ShellFileTableViewLoadTest.class.getClassLoader(),
                new Class[]{ShellFileClient.class}, handler));
    }

    private static List<ShellFile> listFiles(String path, AtomicInteger lsCount) throws InterruptedException {
        lsCount.incrementAndGet();
        List<ShellFile> files = new ArrayList<>();
        if ("/old".equals(path)) {
            for (int i = 1; i <= 25; i++) {
                if (i == 1) {
                    // 等 FX 线程进入等待窗口
                    Thread.sleep(120);
                }
                files.add(createFile(path, "old-" + i + ".txt"));
            }
        } else if ("/new".equals(path)) {
            files.add(createFile(path, "new-1.txt"));
            files.add(createFile(path, "new-2.txt"));
        }
        return files;
    }

    private static ShellFile createFile(String parent, String fileName) {
        InvocationHandler handler = (proxy, method, args) -> {
            String name = method.getName();
            if ("getFileName".equals(name)) {
                return fileName;
            }
            if ("getFilePath".equals(name)) {
                return parent + "/" + fileName;
            }
            if ("getParentPath".equals(name)) {
                return parent;
            }
            if ("getFileOrder".equals(name)) {
                return 0;
            }
            if ("toString".equals(name)) {
                return fileName;
            }
            if ("hashCode".equals(name)) {
                return System.identityHashCode(proxy);
            }
            if ("equals".equals(name)) {
                return proxy == args[0];
            }
            return defaultValue(method.getReturnType());
        };
        return (ShellFile) Proxy.newProxyInstance(ShellFileTableViewLoadTest.class.getClassLoader(),
                new Class[]{ShellFile.class}, handler);
    }

    private static Object defaultValue(Class<?> type) {
        if (type == boolean.class) {
            return false;
        }
        if (type == int.class) {
            return 0;
        }
        if (type == long.class) {
            return 0L;
        }
        if (type == double.class) {
            return 0D;
        }
        if (type == float.class) {
            return 0F;
        }
        if (type == short.class) {
            return (short) 0;
        }
        if (type == byte.class) {
            return (byte) 0;
        }
        if (type == char.class) {
            return '\0';
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private static ShellFileClient<ShellFile> castProxy(Object proxy) {
        return (ShellFileClient<ShellFile>) proxy;
    }

    private static void runFx(Runnable runnable) throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<Throwable> error = new AtomicReference<>();
        Platform.runLater(() -> {
            try {
                runnable.run();
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                latch.countDown();
            }
        });
        assertTrue("fx task timeout", latch.await(10, TimeUnit.SECONDS));
        if (error.get() != null) {
            if (error.get() instanceof Exception ex) {
                throw ex;
            }
            throw new AssertionError(error.get());
        }
    }
}
