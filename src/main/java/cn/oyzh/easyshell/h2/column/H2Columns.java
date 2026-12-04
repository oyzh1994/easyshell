//package cn.oyzh.easyshell.h2.column;

//import cn.oyzh.common.util.StringUtil;
//import cn.oyzh.fx.db.column.DBColumns;
//import cn.oyzh.fx.db.object.DBObjectList;

//import java.util.ArrayList;
//import java.util.Comparator;
//import java.util.List;
//import java.util.stream.Collectors;

///**
// * H2 字段列表。
// *
// * @author oyzh
// * @since 2026-11-02
// */
//public class H2Columns extends DBColumns<H2Column> {

//    public H2Columns() {
//    }

//    public H2Columns(List<H2Column> columns) {
//        super.addAll(columns);
//    }

////    public List<H2Column> primaryKeys() {
////        List<H2Column> columns = new ArrayList<>();
////        for (H2Column column : this) {
////            if (column.isPrimaryKey() && !DBObjectList.isDeleted(column)) {
////                columns.add(column);
////            }
////        }
////        return columns.parallelStream().filter(H2Column::isPrimaryKey)
////                .sorted((left, right) -> Boolean.compare(right.isAutoIncrement(), left.isAutoIncrement()))
////                .collect(Collectors.toList());
////    }
////
////    public boolean primaryKeyChanged() {
////        for (H2Column column : this) {
////            if (column.isPrimaryKey() && column.isColumnChanged()) {
////                return true;
////            }
////        }
////        return false;
////    }
////
////    public H2Column column(String name) {
////        if (!this.isEmpty()) {
////            for (H2Column column : this) {
////                if (StringUtil.equalsAnyIgnoreCase(column.getName(), name)) {
////                    return column;
////                }
////            }
////        }
////        return null;
////    }
////
////    public int index(String name) {
////        for (int index = 0; index < this.size(); index++) {
////            if (StringUtil.equals(this.get(index).getName(), name)) {
////                return index;
////            }
////        }
////        return -1;
////    }
////
////    public List<H2Column> sortOfPosition() {
////        return this.parallelStream()
////                .sorted(Comparator.comparing(H2Column::getPosition,
////                        Comparator.nullsLast(Integer::compareTo)))
////                .collect(Collectors.toList());
////    }
////
////    public String tableName() {
////        for (H2Column column : this) {
////            return column.getTableName();
////        }
////        return null;
////    }
////
////    public String dbName() {
////        for (H2Column column : this) {
////            return column.getDbName();
////        }
////        return null;
////    }
////
////    public List<String> columnNames() {
////        List<String> names = new ArrayList<>();
////        for (H2Column column : this) {
////            names.add(column.getName());
////        }
////        return names;
////    }
////
////    public boolean hasPrimaryKey() {
////        for (H2Column column : this) {
////            if (column.isPrimaryKey() || column.isAutoIncrement()) {
////                return true;
////            }
////        }
////        return false;
////    }
////
////    public boolean hasAutoIncrement() {
////        for (H2Column column : this) {
////            if (column.isAutoIncrement()) {
////                return true;
////            }
////        }
////        return false;
////    }
//}
