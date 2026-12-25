//package cn.oyzh.easyshell.event.db2.table;
//
//import cn.oyzh.easyshell.db2.object.Db2RecordFilter;
//import cn.oyzh.easyshell.trees.db2.schema.ShellDb2SchemaTreeItem;
//import cn.oyzh.easyshell.trees.db2.table.ShellDb2TableTreeItem;
//import cn.oyzh.event.Event;
//
//import java.util.List;
//
///**
// * @author oyzh
// * @since 2024/06/26
// */
//public class ShellDb2TableFilteredEvent extends Event<ShellDb2TableTreeItem> {
//
//    private List<Db2RecordFilter> filters;
//
//    private ShellDb2SchemaTreeItem dbItem;
//
//    public String tableName() {
//        return this.data().tableName();
//    }
//
//    public ShellDb2SchemaTreeItem getDbItem() {
//        return dbItem;
//    }
//
//    public void setDbItem(ShellDb2SchemaTreeItem dbItem) {
//        this.dbItem = dbItem;
//    }
//
//    public List<Db2RecordFilter> getFilters() {
//        return filters;
//    }
//
//    public void setFilters(List<Db2RecordFilter> filters) {
//        this.filters = filters;
//    }
//}
