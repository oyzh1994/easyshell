//package cn.oyzh.easyshell.data.db2.ui;
//
//import cn.oyzh.common.util.CollectionUtil;
//import cn.oyzh.easyshell.db2.view.Db2View;
//import cn.oyzh.fx.db.data.dto.DBDataTransportObject;
//import cn.oyzh.fx.db.data.ui.DBDataTransportObjectListView;
//
//import java.util.List;
//
///**
// * @author oyzh
// * @since 2024/09/05
// */
//public class ShellDb2DataTransportViewListView extends DBDataTransportObjectListView {
//
//    public void of(List<Db2View> views) {
//        List<DBDataTransportObject> list = CollectionUtil.newArrayList();
//        for (Db2View view : views) {
//            DBDataTransportObject obj = new DBDataTransportObject();
//            obj.setName(view.getName());
//            list.add(obj);
//        }
//        this.init(list);
//    }
//}
