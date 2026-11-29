//package cn.oyzh.easyshell.data.db2.ui;
//
//import cn.oyzh.common.util.CollectionUtil;
//import cn.oyzh.easyshell.db2.trigger.Db2Trigger;
//import cn.oyzh.fx.db.data.dto.DBDataTransportObject;
//import cn.oyzh.fx.db.data.ui.DBDataTransportObjectListView;
//
//import java.util.List;
//
///**
// * @author oyzh
// * @since 2024/09/05
// */
//public class ShellDb2DataTransportTriggerListView extends DBDataTransportObjectListView {
//
//    public void of(List<Db2Trigger> triggers) {
//        List<DBDataTransportObject> list = CollectionUtil.newArrayList();
//        for (Db2Trigger trigger : triggers) {
//            DBDataTransportObject obj = new DBDataTransportObject();
//            obj.setName(trigger.getName());
//            list.add(obj);
//        }
//        this.init(list);
//    }
//}
