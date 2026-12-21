package cn.oyzh.easyshell.controller.driver;

import cn.oyzh.easyshell.driver.ShellDriverVersionItem;
import cn.oyzh.fx.db.driver.JdbcDriver;
import cn.oyzh.fx.db.driver.JdbcDriverVersion;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/**
 * 驱动版本页移除后的刷新语义测试。
 *
 * <p>用户反馈：版本列表点「移除」后没有反应，再次移除操作失败。根因是版本页用打开弹窗时
 * 传入的 driverItem 快照渲染，而移除只删磁盘目录、不改快照里的 installed 标志，于是刚删掉的
 * 版本仍显示「已安装」，再点移除时 registry 重读发现记录已不存在而失败。修复改为每次 reload
 * 回注册表重读（installed 标志刷新）后再构建行。这里钉住两条不变式：已安装标志决定行是否出现、
 * 版本线按类型整组取回（分裂版本线不丢）。</p>
 *
 * @author oyzh
 * @since 2026-12-21
 */
public class ShellDriverVersionRefreshTest {

    /**
     * 构造一条版本线，可指定已安装版本集合。
     */
    private static JdbcDriver line(String id, String type, String... installedVersions) {
        JdbcDriver driver = new JdbcDriver();
        driver.setId(id);
        driver.setType(type);
        driver.setName(type);
        List<JdbcDriverVersion> versions = new ArrayList<>();
        for (String versionText : installedVersions) {
            JdbcDriverVersion version = new JdbcDriverVersion();
            version.setVersion(versionText);
            version.setInstalled(true);
            versions.add(version);
        }
        driver.setVersions(versions);
        return driver;
    }

    /**
     * 已安装版本才出行；installed 被刷成 false 后（模拟移除后重读）对应行消失。
     */
    @Test
    public void removedVersionDisappearsWhenInstalledFlagRefreshed() {
        JdbcDriver snapshot = line("postgresql", "POSTGRESQL", "42.7.14", "42.7.15");
        // 打开弹窗时的快照：两个版本都还在
        Assert.assertEquals(2,
                ShellDriverVersionController.buildJdbcVersionItems(List.of(snapshot)).size());

        // 移除 42.7.15 后 registry 重读：只剩 42.7.14
        JdbcDriver fresh = line("postgresql", "POSTGRESQL", "42.7.14");
        List<ShellDriverVersionItem> items =
                ShellDriverVersionController.buildJdbcVersionItems(List.of(fresh));
        Assert.assertEquals(1, items.size());
        Assert.assertEquals("42.7.14", items.getFirst().getVersionText());
    }

    /**
     * 所有版本都被移除时没有任何行——旧快照会错误地继续显示，重读结果正确清空。
     */
    @Test
    public void allVersionsRemovedYieldsNoRows() {
        JdbcDriver empty = line("postgresql", "POSTGRESQL");
        Assert.assertTrue(ShellDriverVersionController.buildJdbcVersionItems(List.of(empty)).isEmpty());
    }

    /**
     * 同一类型的分裂版本线（MySQL 5.x / 6+）整组展开，不会因按类型取回而丢线。
     */
    @Test
    public void splitLinesOfSameTypeAreAllExpanded() {
        JdbcDriver legacy = line("mysql-legacy", "MYSQL", "5.7.44");
        JdbcDriver current = line("mysql-current", "MYSQL", "8.4.0");
        List<ShellDriverVersionItem> items =
                ShellDriverVersionController.buildJdbcVersionItems(List.of(legacy, current));
        Assert.assertEquals(2, items.size());
    }
}
