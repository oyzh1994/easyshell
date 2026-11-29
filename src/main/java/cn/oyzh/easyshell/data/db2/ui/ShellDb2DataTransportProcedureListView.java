//package cn.oyzh.easyshell.data.db2.ui;
//
//import cn.oyzh.common.util.CollectionUtil;
//import cn.oyzh.easyshell.db2.procedure.Db2Procedure;
//import cn.oyzh.fx.db.data.dto.DBDataTransportObject;
//import cn.oyzh.fx.db.data.ui.DBDataTransportObjectListView;
//
//import java.util.List;
//
///**
// * @author oyzh
// * @since 2024/09/05
// */
//public class ShellDb2DataTransportProcedureListView extends DBDataTransportObjectListView {
//
//    public void of(List<Db2Procedure> procedures) {
//        List<DBDataTransportObject> list = CollectionUtil.newArrayList();
//        for (Db2Procedure procedure : procedures) {
//            DBDataTransportObject obj = new DBDataTransportObject();
//            obj.setName(procedure.getName());
//            list.add(obj);
//        }
//        this.init(list);
//    }
//}
