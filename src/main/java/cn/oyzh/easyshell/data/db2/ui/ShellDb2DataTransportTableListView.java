//package cn.oyzh.easyshell.data.db2.ui;
//
//import cn.oyzh.common.util.CollectionUtil;
//import cn.oyzh.easyshell.db2.table.Db2Table;
//import cn.oyzh.fx.db.data.dto.DBDataTransportObject;
//import cn.oyzh.fx.db.data.ui.DBDataTransportObjectListView;
//
//import java.util.List;
//
///**
// * @author oyzh
// * @since 2024/09/05
// */
//public class ShellDb2DataTransportTableListView extends DBDataTransportObjectListView {
//
//    public void of(List<Db2Table> tables) {
//        List<DBDataTransportObject> list = CollectionUtil.newArrayList();
//        for (Db2Table table : tables) {
//            DBDataTransportObject obj = new DBDataTransportObject();
//            obj.setName(table.getName());
//            list.add(obj);
//        }
//        this.init(list);
//    }
//
//}
