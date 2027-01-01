package cn.oyzh.easyshell.tabs.dragonfly.server;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.dto.dragonfly.ShellDragonflyInfoProp;
import cn.oyzh.easyshell.dto.dragonfly.ShellDragonflyInfoPropItem;
import cn.oyzh.fx.plus.gui.tabs.SubTabController;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.controls.tab.FXTabPane;
import cn.oyzh.fx.plus.controls.table.FXTableColumn;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import cn.oyzh.fx.plus.tableview.TableViewUtil;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.i18n.I18nHelper;
import com.alibaba.fastjson2.JSONObject;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Tab;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;

import java.util.List;
import java.util.Optional;

/**
 * dragonfly服务信息tab内容组件
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflyServerInfoTabController extends SubTabController {

    /**
     * tab面板
     */
    @FXML
    private FXTabPane tabPane;

    /**
     * 执行初始化
     *
     * @param prop 属性对象
     */
    public void init(ShellDragonflyInfoProp prop) {
        this.initPropPane(prop);
    }

    /**
     * 初始化属性面板
     *
     * @param prop 属性对象
     */
    private void initPropPane(ShellDragonflyInfoProp prop) {
        List<String> groups = prop.groups().stream().sorted().toList();
        for (String group : groups) {
            this.initPropTab(prop, group);
        }
    }

    /**
     * 初始化属性tab
     *
     * @param prop  属性对象
     * @param group 属性组
     */
    private void initPropTab(ShellDragonflyInfoProp prop, String group) {
        JSONObject object = prop.getProps(group);
        if (CollectionUtil.isEmpty(object)) {
            return;
        }
        Optional<Tab> tabOptional = this.tabPane.getTabs().stream().filter(t -> StringUtil.equals(t.getId(), "prop-" + group)).findFirst();
        FXTableView<ShellDragonflyInfoPropItem> tableView;
        if (tabOptional.isEmpty()) {
            FXTab fxTab = new FXTab();
            fxTab.text(group);
            fxTab.setId("prop-" + group);
            tableView = new FXTableView<>();
            tableView.setFlexWidth("100%");
            tableView.setFlexHeight("100%");

            FXTableColumn<ShellDragonflyInfoPropItem, String> name = new FXTableColumn<>();
            name.text(I18nHelper.name());
            name.setFlexWidth("30%");
            name.cellValueFactory(new PropertyValueFactory<>("name"));

            FXTableColumn<ShellDragonflyInfoPropItem, String> value = new FXTableColumn<>();
            value.text(I18nHelper.value());
            value.setFlexWidth("70% - 12");
            value.cellValueFactory(new PropertyValueFactory<>("value"));

            FXUtil.runWait(() -> {
                tableView.getColumns().add(name);
                tableView.getColumns().add(value);
            });

            // 双击时，复制列数据
            TableViewUtil.copyCellDataOnDoubleClicked(tableView);

            fxTab.setContent(tableView);
            this.tabPane.addTab(fxTab);
        } else {
            tableView = (FXTableView<ShellDragonflyInfoPropItem>) tabOptional.get().getContent();
        }
        for (String key : object.keySet()) {
            this.initPropItem(tableView, key, object.getString(key));
        }
    }

    /**
     * 初始化属性内容
     *
     * @param tableView 表单组件
     * @param name      名称
     * @param value     值
     */
    private void initPropItem(TableView<ShellDragonflyInfoPropItem> tableView, String name, String value) {
        ObservableList<ShellDragonflyInfoPropItem> items = tableView.getItems();
        Optional<ShellDragonflyInfoPropItem> optional = items.parallelStream().filter(i -> StringUtil.equals(i.getName(), name)).findFirst();
        if (optional.isEmpty()) {
            tableView.getItems().add(new ShellDragonflyInfoPropItem(name, value));
        } else if (!StringUtil.equals(optional.get().getValue(), value)) {
            optional.get().setValue(value);
        }
    }

//    @Override
//    public void destroy() {
//        this.tabPane.destroy();
//        super.destroy();
//    }
}
