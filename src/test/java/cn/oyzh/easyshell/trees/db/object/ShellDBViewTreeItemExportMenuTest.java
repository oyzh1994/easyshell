package cn.oyzh.easyshell.trees.db.object;

import cn.oyzh.easyshell.db.info.ShellInfoDefinition;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.oracle.object.OracleView;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * 视图节点右键菜单应与表节点同位置提供「导出数据」入口。
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class ShellDBViewTreeItemExportMenuTest {

    @Test
    public void viewMenuHasExportDataAfterSeparatorBeforeClone() {
        JavaFxToolkitSupport.ensureStarted();
        TestItem item = new TestItem();
        List<MenuItem> items = item.getMenuItems();

        String exportText = I18nHelper.exportData();
        String cloneText = I18nHelper.cloneView();
        int exportIndex = -1;
        int cloneIndex = -1;
        for (int i = 0; i < items.size(); i++) {
            String text = items.get(i).getText();
            if (exportText.equals(text)) {
                assertTrue("视图导出菜单重复", exportIndex < 0);
                exportIndex = i;
            }
            if (cloneText.equals(text)) {
                cloneIndex = i;
            }
        }
        assertTrue("视图右键菜单缺少「导出数据」", exportIndex >= 0);
        assertTrue("视图右键菜单缺少克隆项，测试夹具异常", cloneIndex >= 0);
        assertTrue("导出数据应排在克隆之前（与表节点一致）", exportIndex < cloneIndex);

        boolean separatorBeforeExport = false;
        for (int i = 0; i < exportIndex; i++) {
            if (items.get(i) instanceof SeparatorMenuItem) {
                separatorBeforeExport = true;
            }
        }
        assertTrue("导出数据应排在分隔符之后（与表节点一致）", separatorBeforeExport);
        assertEquals("视图菜单应只有一个导出入口",
                1, items.stream().filter(m -> exportText.equals(m.getText())).count());
    }

    /**
     * 只记录作用域信息的客户端，不访问真实数据库。
     */
    private static class TestClient extends ShellOracleClient {
        TestClient() {
            super(new ShellConnect());
        }
    }

    /**
     * 只提供菜单结构的最小视图节点。
     */
    private static class TestItem extends ShellDBViewTreeItem<RichTreeItemValue, OracleView, TestClient, ShellDBTreeItem<?, TestClient>> {

        private final TestClient client = new TestClient();

        TestItem() {
            super(null, new OracleView());
        }

        @Override
        public TestClient client() {
            return this.client;
        }

        @Override
        protected ShellInfoDefinition loadViewInfo() {
            return null;
        }
    }
}
