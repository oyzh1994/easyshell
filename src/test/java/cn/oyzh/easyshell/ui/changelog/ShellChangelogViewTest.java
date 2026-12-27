package cn.oyzh.easyshell.ui.changelog;

import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.tabs.changelog.ShellChangelogTabController;
import cn.oyzh.fx.plus.changelog.Changelog;
import cn.oyzh.fx.plus.changelog.ChangelogView;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.ListView;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Field;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 更新日志主从视图回归：左侧版本号（最新在前），右侧只显示选中版本的详情。
 *
 * @author oyzh
 * @since 2026-12-21
 */
public class ShellChangelogViewTest {

    /**
     * 启动 JavaFX toolkit
     */
    @BeforeClass
    public static void startJavaFx() {
        JavaFxToolkitSupport.ensureStarted();
    }

    /**
     * 更新日志 tab 加载为主从视图，右侧只渲染当前选中版本，切换版本后同步更新。
     */
    @Test
    public void changelogShowsVersionsLeftAndSelectedDetailRight() throws Exception {
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                FXMLResult result = FXMLLoaderExt.loadFromUrl("/tabs/changelog/shellChangelogTab.fxml");
                assertTrue(result.getNode() instanceof ChangelogView);
                assertTrue(result.getController() instanceof ShellChangelogTabController);

                Field field = ShellChangelogTabController.class.getDeclaredField("changelog");
                field.setAccessible(true);
                ChangelogView view = (ChangelogView) field.get(result.getController());
                assertNotNull(view);

                ListView<Changelog> versions = view.versionListView();
                assertTrue("版本列表不应为空", versions.getItems().size() > 1);
                // controller 已 reversed：最左侧是最新版本，越往下越旧
                assertEquals("默认选中最新版本", 0, versions.getSelectionModel().getSelectedIndex());
                Changelog latest = versions.getItems().get(0);
                Changelog oldest = versions.getItems().get(versions.getItems().size() - 1);
                assertTrue("最新版本日期应晚于最旧版本",
                        latest.getDate().compareTo(oldest.getDate()) > 0);

                // 右侧只显示当前选中版本的详情，不再一次性平铺全部版本
                String latestTitle = detailTitle(view);
                assertTrue("标题应含最新版本号 " + latest.getVersion(), latestTitle.contains(latest.getVersion()));
                assertTrue("右侧应展示选中版本详情",
                        view.detailBox().getChildren().size() > 1);
                assertFalse("右侧标题不应混入其他版本",
                        latestTitle.contains(oldest.getVersion()));
                assertTrue("左侧单元格应显示版本号", cellText(versions, 0).contains(latest.getVersion()));
                assertTrue("版本号后应附带更新时间，格式为 version(date)",
                        cellText(versions, 0).contains(latest.getVersion() + "(" + latest.getDate() + ")"));

                // 切到最旧版本：右侧标题随之变化，只展示该版本内容
                versions.getSelectionModel().select(lastIndex(versions));
                String oldestTitle = detailTitle(view);
                assertTrue("标题应含切换后的版本号 " + oldest.getVersion(), oldestTitle.contains(oldest.getVersion()));
                assertNotEquals(latestTitle, oldestTitle);
                assertTrue("左侧首项仍应是最新版本",
                        cellText(versions, 0).contains(latest.getVersion()));
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue("changelog FXML load timed out", done.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError("changelog view test failed", error.get());
        }
    }

    /**
     * 搜索框按版本号或更新时间即时过滤，右侧详情跟随；清空后恢复全部版本。
     */
    @Test
    public void searchFiltersVersionsAndSyncsDetail() throws Exception {
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                FXMLResult result = FXMLLoaderExt.loadFromUrl("/tabs/changelog/shellChangelogTab.fxml");
                Field field = ShellChangelogTabController.class.getDeclaredField("changelog");
                field.setAccessible(true);
                ChangelogView view = (ChangelogView) field.get(result.getController());
                ListView<Changelog> versions = view.versionListView();
                int total = versions.getItems().size();
                ClearableTextField search = view.searchField();
                assertNotNull("应提供版本搜索框", search);
                assertEquals("", search.getText());

                // 按版本号过滤（版本与日期均可搜，这里用最新版本号）
                String keyword = versions.getItems().get(0).getVersion();
                search.setText(keyword);
                assertEquals("按版本号应只留下匹配版本", 1, versions.getItems().size());
                assertTrue(versions.getItems().get(0).getVersion().contains(keyword));
                assertTrue("右侧详情应跟随过滤结果",
                        detailTitle(view).contains(keyword));
                assertEquals("过滤后应选中匹配项", 0, versions.getSelectionModel().getSelectedIndex());

                // 按更新时间过滤
                search.setText("2025-04-22");
                assertEquals("按日期应只留下匹配版本", 1, versions.getItems().size());
                assertTrue("右侧详情应跟随日期过滤结果",
                        detailTitle(view).contains("2025-04-22"));

                // 无匹配结果
                search.setText("no-such-version");
                assertTrue("无匹配时列表应为空", versions.getItems().isEmpty());
                assertEquals("无匹配时右侧应清空", 0, view.detailBox().getChildren().size());

                // 清空后恢复全部
                search.setText("");
                assertEquals("清空搜索后应恢复全部版本", total, versions.getItems().size());
                assertFalse("恢复后右侧不应为空", view.detailBox().getChildren().isEmpty());
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue("changelog search test timed out", done.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError("changelog search test failed", error.get());
        }
    }

    /**
     * 右侧第一行标题文本。
     */
    private static String detailTitle(ChangelogView view) {
        assertFalse("右侧不应为空", view.detailBox().getChildren().isEmpty());
        Node first = view.detailBox().getChildren().get(0);
        assertTrue(first instanceof FXLabel);
        return ((FXLabel) first).getText();
    }

    /**
     * 左侧指定索引单元格的显示文本（真正走 cellFactory 渲染）。
     */
    private static String cellText(ListView<Changelog> list, int index) {
        Changelog item = list.getItems().get(index);
        assertNotNull(item);
        javafx.scene.control.ListCell<Changelog> cell = list.getCellFactory().call(list);
        try {
            java.lang.reflect.Method updateItem =
                    javafx.scene.control.Cell.class.getDeclaredMethod("updateItem", Object.class, boolean.class);
            updateItem.setAccessible(true);
            updateItem.invoke(cell, item, false);
        } catch (Exception ex) {
            throw new AssertionError("无法渲染版本号单元格", ex);
        }
        return cell.getText();
    }

    /**
     * 最后一个索引。
     */
    private static int lastIndex(ListView<Changelog> list) {
        return list.getItems().size() - 1;
    }
}
