package cn.oyzh.easyshell.fx.login;

import cn.oyzh.easyshell.domain.ShellLoginScript;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import cn.oyzh.fx.plus.tableview.TableViewUtil;

/**
 * 登录脚本表格视图
 *
 * @author oyzh
 * @since 2026-12-21
 */
public class ShellLoginScriptTableView extends FXTableView<ShellLoginScript> {

    {
        TableViewUtil.copyCellDataOnDoubleClicked(this);
    }
}
