// 已停用：数据工作流页面统一后，本组件不再被任何页面引用，
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
////package cn.oyzh.easyshell.sqlserver.data.ui;
////
////import cn.oyzh.common.util.CollectionUtil;
////import cn.oyzh.easyshell.sqlserver.object.SqlServerView;
////import cn.oyzh.fx.db.data.dto.DBDataTransportObject;
////import cn.oyzh.fx.db.data.ui.DBDataTransportObjectListView;
////
////import java.util.List;
////
/////**
//// * @author oyzh
//// * @since 2024/09/05
//// */
////public class ShellSqlServerDataTransportViewListView extends DBDataTransportObjectListView {
////
////    public void of(List<SqlServerView> views) {
////        List<DBDataTransportObject> list = CollectionUtil.newArrayList();
////        for (SqlServerView view : views) {
////            DBDataTransportObject obj = new DBDataTransportObject();
////            obj.setName(view.getName());
////            list.add(obj);
////        }
////        this.init(list);
////    }
////}
//