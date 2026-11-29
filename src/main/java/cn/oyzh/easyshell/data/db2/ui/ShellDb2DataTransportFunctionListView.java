//package cn.oyzh.easyshell.data.db2.ui;
//
//import cn.oyzh.common.util.CollectionUtil;
//import cn.oyzh.easyshell.db2.function.Db2Function;
//import cn.oyzh.fx.db.data.dto.DBDataTransportObject;
//import cn.oyzh.fx.db.data.ui.DBDataTransportObjectListView;
//
//import java.util.List;
//
///**
// * @author oyzh
// * @since 2024/09/05
// */
//public class ShellDb2DataTransportFunctionListView extends DBDataTransportObjectListView {
//
//    public void of(List<Db2Function> functions) {
//        List<DBDataTransportObject> list = CollectionUtil.newArrayList();
//        for (Db2Function function : functions) {
//            DBDataTransportObject obj = new DBDataTransportObject();
//            obj.setName(function.getName());
//            list.add(obj);
//        }
//        this.init(list);
//    }
//}
