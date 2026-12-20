package cn.oyzh.easyshell.module;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.tabs.ShellConnectTab;
import cn.oyzh.easyshell.util.ShellClientUtil;
import org.junit.Test;

import java.lang.ref.WeakReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * 协议模块入口测试：SMB 客户端经模块加载器创建、持租约并在关闭后卸载。
 *
 * @author oyzh
 * @since 2026-12-16
 */
public class ShellProtocolModulesTest {

    /**
     * SMB 客户端由模块加载器定义，关闭连接归还租约并回收加载器。
     *
     * @throws Exception 异常
     */
    @Test
    public void smbClientIsCreatedByModuleLoaderAndUnloadedAfterClose() throws Exception {
        WeakReference<ClassLoader> ref = createAndCloseClient(ShellProtocolModules.SMB,
                "cn.oyzh.easyshell.smb.ShellSMBClient");
        awaitCleared(ref);
        assertNull("SMB 模块加载器应可被 GC 回收", ref.get());
    }

    /**
     * FTP 客户端由模块加载器定义，关闭连接归还租约并回收加载器。
     *
     * @throws Exception 异常
     */
    @Test
    public void ftpClientIsCreatedByModuleLoaderAndUnloadedAfterClose() throws Exception {
        WeakReference<ClassLoader> ref = createAndCloseClient(ShellProtocolModules.FTP,
                "cn.oyzh.easyshell.ftp.ShellFTPClient");
        awaitCleared(ref);
        assertNull("FTP 模块加载器应可被 GC 回收", ref.get());
    }

    /**
     * Webdav 客户端由模块加载器定义，关闭连接归还租约并回收加载器。
     *
     * @throws Exception 异常
     */
    @Test
    public void webdavClientIsCreatedByModuleLoaderAndUnloadedAfterClose() throws Exception {
        WeakReference<ClassLoader> ref = createAndCloseClient(ShellProtocolModules.WEBDAV,
                "cn.oyzh.easyshell.webdav.ShellWebdavClient");
        awaitCleared(ref);
        assertNull("Webdav 模块加载器应可被 GC 回收", ref.get());
    }

    /**
     * IPMI 客户端由模块加载器定义，关闭连接归还租约并回收加载器。
     *
     * @throws Exception 异常
     */
    @Test
    public void ipmiClientIsCreatedByModuleLoaderAndUnloadedAfterClose() throws Exception {
        WeakReference<ClassLoader> ref = createAndCloseClient(ShellProtocolModules.IPMI,
                "cn.oyzh.easyshell.ipmi.ShellIpmiClient");
        awaitCleared(ref);
        assertNull("IPMI 模块加载器应可被 GC 回收", ref.get());
    }

    /**
     * 在独立方法栈帧中创建并关闭指定协议客户端。
     *
     * @param protocol  协议标识
     * @param className 期望的客户端类名
     * @return 加载器弱引用
     * @throws Exception 异常
     */
    private static WeakReference<ClassLoader> createAndCloseClient(String protocol, String className) throws Exception {
        ShellConnect connect = new ShellConnect();
        connect.setType(protocol);
        ShellBaseClient client = ShellClientUtil.newClient(connect);
        assertNotNull("应能创建 " + protocol + " 客户端", client);
        assertEquals(className, client.getClass().getName());
        ClassLoader loader = client.getClass().getClassLoader();
        assertNotNull(loader);
        assertTrue(protocol + " 客户端应由模块加载器定义", loader instanceof ManagedModuleClassLoader);
        assertNotSame("定义加载器不是共享应用加载器", ShellBaseClient.class.getClassLoader(), loader);
        assertEquals("客户端创建后应持有 1 个模块租约", 1,
                ShellProtocolModules.pool().activeCount(protocol));
        assertFalse("有活动租约时显式退役应被拒绝",
                ShellProtocolModules.pool().retire(protocol));
        WeakReference<ClassLoader> ref = new WeakReference<>(loader);

        client.close();
        assertEquals("客户端关闭后应归还租约", 0,
                ShellProtocolModules.pool().activeCount(protocol));
        assertTrue("空闲条目可显式退役",
                ShellProtocolModules.pool().retire(protocol));
        assertTrue("退役后模块加载器关闭", ((ManagedModuleClassLoader) loader).isClosed());
        return ref;
    }

    /**
     * 已接入协议的标签页与控制器类由模块加载器定义并实现模块租约接口。
     *
     * @throws Exception 异常
     */
    @Test
    public void protocolTabsAndControllersAreDefinedByModuleLoader() throws Exception {
        assertModuleClass(ShellProtocolModules.SMB,
                "cn.oyzh.easyshell.tabs.smb.ShellSMBTab",
                "cn.oyzh.easyshell.tabs.smb.ShellSMBTabController");
        assertModuleClass(ShellProtocolModules.FTP,
                "cn.oyzh.easyshell.tabs.ftp.ShellFTPTab",
                "cn.oyzh.easyshell.tabs.ftp.ShellFTPTabController");
        assertModuleClass(ShellProtocolModules.WEBDAV,
                "cn.oyzh.easyshell.tabs.webdav.ShellWebdavTab",
                "cn.oyzh.easyshell.tabs.webdav.ShellWebdavTabController");
        assertModuleClass(ShellProtocolModules.IPMI,
                "cn.oyzh.easyshell.tabs.ipmi.ShellIpmiTab",
                "cn.oyzh.easyshell.tabs.ipmi.ShellIpmiTabController");
        // IPMI 连接新增/修改控制器归模块加载器定义
        ModuleLease lease = ShellProtocolModules.acquire(ShellProtocolModules.IPMI);
        try {
            Class<?> addController = Class.forName(
                    "cn.oyzh.easyshell.controller.connect.ipmi.ShellAddIpmiConnectController",
                    false, lease.loader());
            Class<?> updateController = Class.forName(
                    "cn.oyzh.easyshell.controller.connect.ipmi.ShellUpdateIpmiConnectController",
                    false, lease.loader());
            assertSame("IPMI 新增连接控制器应由模块加载器定义",
                    lease.loader(), addController.getClassLoader());
            assertSame("IPMI 修改连接控制器应由模块加载器定义",
                    lease.loader(), updateController.getClassLoader());
        } finally {
            lease.close();
            ShellProtocolModules.pool().retire(ShellProtocolModules.IPMI);
        }
    }

    /**
     * 校验标签页与控制器类归模块加载器定义。
     *
     * @param protocol        协议标识
     * @param tabClass        标签页类名
     * @param controllerClass 控制器类名
     * @throws Exception 异常
     */
    private static void assertModuleClass(String protocol, String tabClass, String controllerClass) throws Exception {
        ModuleLease lease = ShellProtocolModules.acquire(protocol);
        try {
            Class<?> tab = Class.forName(tabClass, false, lease.loader());
            Class<?> controller = Class.forName(controllerClass, false, lease.loader());
            assertTrue("标签页应实现 ModuleManaged", ModuleManaged.class.isAssignableFrom(tab));
            assertTrue("标签页应继承共享 ShellConnectTab", ShellConnectTab.class.isAssignableFrom(tab));
            assertSame("标签页应由模块加载器定义", lease.loader(), tab.getClassLoader());
            assertSame("控制器应由模块加载器定义", lease.loader(), controller.getClassLoader());
        } finally {
            lease.close();
            ShellProtocolModules.pool().retire(protocol);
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
}
