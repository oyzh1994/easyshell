//package cn.oyzh.easyshell.dameng.event.view;
//
//import cn.oyzh.easyshell.dameng.object.DamengRecordFilter;
//import cn.oyzh.easyshell.dameng.trees.schema.ShellDamengSchemaTreeItem;
//import cn.oyzh.easyshell.dameng.trees.view.ShellDamengViewTreeItem;
//import cn.oyzh.event.Event;
//
//import java.util.List;
//
///**
// * @author oyzh
// * @since 2024/06/26
// */
//public class ShellDamengViewFilteredEvent extends Event<ShellDamengViewTreeItem> {
//
//    private List<DamengRecordFilter> filters;
//
//    private ShellDamengSchemaTreeItem dbItem;
//
//    public String viewName() {
//        return this.data().viewName();
//    }
//
//    public List<DamengRecordFilter> getFilters() {
//        return filters;
//    }
//
//    public void setFilters(List<DamengRecordFilter> filters) {
//        this.filters = filters;
//    }
//
//    public ShellDamengSchemaTreeItem getDbItem() {
//        return dbItem;
//    }
//
//    public void setDbItem(ShellDamengSchemaTreeItem dbItem) {
//        this.dbItem = dbItem;
//    }
//}
