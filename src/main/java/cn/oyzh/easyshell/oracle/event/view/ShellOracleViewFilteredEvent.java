//package cn.oyzh.easyshell.oracle.event.view;
//
//import cn.oyzh.easyshell.oracle.object.OracleRecordFilter;
//import cn.oyzh.easyshell.oracle.trees.schema.ShellOracleSchemaTreeItem;
//import cn.oyzh.easyshell.oracle.trees.view.ShellOracleViewTreeItem;
//import cn.oyzh.event.Event;
//
//import java.util.List;
//
///**
// * @author oyzh
// * @since 2024/06/26
// */
//public class ShellOracleViewFilteredEvent extends Event<ShellOracleViewTreeItem> {
//
//    private List<OracleRecordFilter> filters;
//
//    private ShellOracleSchemaTreeItem dbItem;
//
//    public String viewName() {
//        return this.data().viewName();
//    }
//
//    public List<OracleRecordFilter> getFilters() {
//        return filters;
//    }
//
//    public void setFilters(List<OracleRecordFilter> filters) {
//        this.filters = filters;
//    }
//
//    public ShellOracleSchemaTreeItem getDbItem() {
//        return dbItem;
//    }
//
//    public void setDbItem(ShellOracleSchemaTreeItem dbItem) {
//        this.dbItem = dbItem;
//    }
//}
