package cn.oyzh.easyshell.tabs.zk.query;

import cn.oyzh.easyshell.util.zk.ShellZKACLUtil;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import cn.oyzh.fx.plus.property.Param3Property;
import javafx.fxml.FXML;
import org.apache.zookeeper.data.ACL;

import java.util.ArrayList;
import java.util.List;

/**
 * zk查询acl内容组件
 *
 * @author oyzh
 * @since 2025-09-04
 */
public class ShellZKQueryACLTabController extends RichTabController {

    /**
     * acl表格
     */
    @FXML
    private FXTableView<Param3Property<String, String, String>> aclTable;

    /**
     * 初始化acl数据
     *
     * @param aclList acl列表
     */
    public void init(List<ACL> aclList) {
        List<Param3Property<String, String, String>> data = new ArrayList<>();
        for (ACL acl : aclList) {
            data.add(Param3Property.of(acl.getId().getId(), acl.getId().getScheme(), ShellZKACLUtil.toPermStr(acl.getPerms(), ",")));
        }
        this.aclTable.setItem(data);
    }

}
