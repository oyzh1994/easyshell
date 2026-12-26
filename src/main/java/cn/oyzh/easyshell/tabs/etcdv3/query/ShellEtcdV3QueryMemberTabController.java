package cn.oyzh.easyshell.tabs.etcdv3.query;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Member;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3MemberItem;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import javafx.fxml.FXML;

import java.util.ArrayList;
import java.util.List;

/**
 * etcdv3查询集群成员内容组件
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdV3QueryMemberTabController extends RichTabController {

    /**
     * 集群成员表格
     */
    @FXML
    private FXTableView<ShellEtcdV3MemberItem> memberTable;

    /**
     * 初始化集群成员数据
     *
     * @param members 集群成员列表
     */
    public void init(List<ShellEtcdV3Member> members) {
        String yes = ShellI18nHelper.etcdv3Yes();
        String no = ShellI18nHelper.etcdv3No();
        List<ShellEtcdV3MemberItem> items = new ArrayList<>();
        if (CollectionUtil.isNotEmpty(members)) {
            for (ShellEtcdV3Member member : members) {
                ShellEtcdV3MemberItem item = new ShellEtcdV3MemberItem();
                item.setId(member.getId());
                item.setName(member.getName());
                item.setPeerUrls(String.join(", ", member.getPeerURLs()));
                item.setClientUrls(String.join(", ", member.getClientURLs()));
                item.setLearner(member.isLearner() ? yes : no);
                items.add(item);
            }
        }
        this.memberTable.getItems().setAll(items);
    }
}