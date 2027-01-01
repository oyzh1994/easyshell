package cn.oyzh.easyshell.tabs.tendis.query;

import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.i18n.I18nHelper;

import java.util.Collection;

/**
 * redis查询数据tab
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellTendisQueryDataTab extends RichTab {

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
        return "/tabs/tendis/query/shellTendisQueryDataTab.fxml";
    }

    @Override
    protected ShellTendisQueryDataTabController controller() {
        return (ShellTendisQueryDataTabController) super.controller();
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
    public static ShellTendisQueryDataTab of(Object object) {
        ShellTendisQueryDataTab tab = new ShellTendisQueryDataTab();
        tab.init(object);
        return tab;
    }
}
