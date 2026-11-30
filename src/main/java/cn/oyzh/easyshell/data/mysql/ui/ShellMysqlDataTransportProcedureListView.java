// 已停用：数据工作流页面统一后，本组件不再被任何页面引用，
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
////package cn.oyzh.easyshell.data.mysql.ui;
////
////import cn.oyzh.common.util.CollectionUtil;
////import cn.oyzh.easyshell.mysql.procedure.MysqlProcedure;
////import cn.oyzh.fx.db.data.dto.DBDataTransportObject;
////import cn.oyzh.fx.db.data.ui.DBDataTransportObjectListView;
////
////import java.util.List;
////
/////**
//// * @author oyzh
//// * @since 2024/09/05
//// */
////public class ShellMysqlDataTransportProcedureListView extends DBDataTransportObjectListView {
////
////    public void of(List<MysqlProcedure> procedures) {
////        List<DBDataTransportObject> list = CollectionUtil.newArrayList();
////        for (MysqlProcedure procedure : procedures) {
////            DBDataTransportObject obj = new DBDataTransportObject();
////            obj.setName(procedure.getName());
////            list.add(obj);
////        }
////        this.init(list);
////    }
////
////}
//