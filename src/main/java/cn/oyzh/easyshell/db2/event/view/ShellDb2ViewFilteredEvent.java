//package cn.oyzh.easyshell.db2.event.view;
//
//import cn.oyzh.easyshell.db2.object.Db2RecordFilter;
//import cn.oyzh.easyshell.db2.trees.schema.ShellDb2SchemaTreeItem;
//import cn.oyzh.easyshell.db2.trees.view.ShellDb2ViewTreeItem;
//import cn.oyzh.event.Event;
//
//import java.util.List;
//
///**
// * @author oyzh
// * @since 2024/06/26
// */
//public class ShellDb2ViewFilteredEvent extends Event<ShellDb2ViewTreeItem> {
//
//    private List<Db2RecordFilter> filters;
//
//    private ShellDb2SchemaTreeItem dbItem;
//
//    public String viewName() {
//        return this.data().viewName();
//    }
//
//    public List<Db2RecordFilter> getFilters() {
//        return filters;
//    }
//
//    public void setFilters(List<Db2RecordFilter> filters) {
//        this.filters = filters;
//    }
//
//    public ShellDb2SchemaTreeItem getDbItem() {
//        return dbItem;
//    }
//
//    public void setDbItem(ShellDb2SchemaTreeItem dbItem) {
//        this.dbItem = dbItem;
//    }
//}
