package cn.oyzh.easyshell.driver;

import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
import cn.oyzh.easyshell.h2.ShellH2Client;
import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
import cn.oyzh.easyshell.mysql.ShellMysqlClient;
import org.junit.Test;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertSame;

/**
 * 非内置 JDBC 驱动缺失时的应用类加载测试。
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class ShellDynamicDriverLoadingTest {

    private static final List<String> APPLICATION_CLASSES = List.of(
            "cn.oyzh.easyshell.mysql.ShellMysqlClient",
            "cn.oyzh.easyshell.mariadb.ShellMariadbClient",
            "cn.oyzh.easyshell.oracle.ShellOracleClient",
            "cn.oyzh.easyshell.util.oracle.ShellOracleDataUtil",
            "cn.oyzh.easyshell.util.oracle.ShellOracleComplexValueUtil",
            "cn.oyzh.easyshell.dameng.ShellDamengClient",
            "cn.oyzh.easyshell.util.dameng.ShellDamengDataUtil",
            "cn.oyzh.easyshell.postgresql.ShellPostgresqlClient",
            "cn.oyzh.easyshell.util.postgresql.ShellPostgresqlDataUtil",
            "cn.oyzh.easyshell.sqlserver.ShellSqlServerClient",
            "cn.oyzh.easyshell.h2.ShellH2Client",
            "cn.oyzh.easyshell.sqlite.ShellSqliteClient"
    );

    private static final Set<String> DRIVER_PACKAGES = Set.of(
            "oracle.",
            "dm.jdbc.",
            "org.postgresql.",
            "org.mariadb.jdbc.",
            "com.mysql.",
            "com.microsoft.sqlserver.jdbc.",
            "org.h2.",
            "org.sqlite.JDBC"
    );

    /**
     * 执行applicationClasses加载WithoutNonBundledJdbcDrivers处理
     *
     * @throws Exception 异常
     */
    @Test
    public void applicationClassesLoadWithoutNonBundledJdbcDrivers() throws Exception {
        for (String className : APPLICATION_CLASSES) {
            BlockingDriverClassLoader loader = new BlockingDriverClassLoader(
                    ShellDynamicDriverLoadingTest.class.getClassLoader(), Set.of(className));
            Class<?> type = Class.forName(className, true, loader);
            assertSame(className + " should not resolve a non-bundled JDBC driver",
                    loader, type.getClassLoader());
        }
    }

    private static final class BlockingDriverClassLoader extends ClassLoader {

        private final Set<String> selfLoadedClasses;

        /**
         * 构造BlockingDriverClassLoader实例
         *
         * @param parent 父级
         * @param selfLoadedClasses selfLoadedClasses
         */
        private BlockingDriverClassLoader(ClassLoader parent, Set<String> selfLoadedClasses) {
            super(parent);
            this.selfLoadedClasses = selfLoadedClasses;
        }

        @Override
        protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
            if (DRIVER_PACKAGES.stream().anyMatch(name::startsWith)) {
                throw new ClassNotFoundException(name);
            }
            if (!this.selfLoadedClasses.contains(name)) {
                return super.loadClass(name, resolve);
            }
            synchronized (this.getClassLoadingLock(name)) {
                Class<?> type = this.findLoadedClass(name);
                if (type == null) {
                    type = this.findClass(name);
                }
                if (resolve) {
                    this.resolveClass(type);
                }
                return type;
            }
        }

        @Override
        protected Class<?> findClass(String name) throws ClassNotFoundException {
            String resource = name.replace('.', '/') + ".class";
            try (InputStream stream = ShellDynamicDriverLoadingTest.class.getResourceAsStream("/" + resource)) {
                if (stream == null) {
                    throw new ClassNotFoundException(name);
                }
                byte[] bytes = stream.readAllBytes();
                return this.defineClass(name, bytes, 0, bytes.length);
            } catch (IOException ex) {
                throw new ClassNotFoundException(name, ex);
            }
        }
    }
}
