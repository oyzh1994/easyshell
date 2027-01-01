package cn.oyzh.easyshell.tabs.dragonfly.query;

import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.i18n.I18nHelper;

import java.util.Collection;

/**
 * dragonfly查询数据tab
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflyQueryDataTab extends RichTab {

    /**
     * 初始化查询数据
     *
     * @param object 数据对象
     */
    public void init(Object object) {
        super.flush();
        if (object instanceof Collection<?> collection) {
            this.controller().init(collection);
        } else {
            this.controller().init(object);
        }
    }

    @Override
    protected String url() {
        return "/tabs/dragonfly/query/shellDragonflyQueryDataTab.fxml";
    }

    @Override
    protected ShellDragonflyQueryDataTabController controller() {
        return (ShellDragonflyQueryDataTabController) super.controller();
    }

    @Override
    public String getTabTitle() {
        return I18nHelper.data();
    }

    @Override
    public void initNode() {
        this.closable(false);
        super.initNode();
    }

    /**
     * 创建查询数据tab
     *
     * @param object 数据对象
     * @return 查询数据tab
     */
    public static ShellDragonflyQueryDataTab of(Object object) {
        ShellDragonflyQueryDataTab tab = new ShellDragonflyQueryDataTab();
        tab.init(object);
        return tab;
    }
}
