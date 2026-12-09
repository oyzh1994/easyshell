//package cn.oyzh.easyshell.postgresql.event.sql;
//
//import cn.oyzh.easyshell.domain.ShellConnect;
//import cn.oyzh.event.Event;
//import cn.oyzh.event.EventFormatter;
//
///**
// * @author oyzh
// * @since 2024/06/29
// */
//public class ShellDBPrintSqlEvent extends Event<String> implements EventFormatter {
//
//    private ShellConnect connect;
//
//    public void setConnect(ShellConnect connect) {
//        this.connect = connect;
//    }
//
//    @Override
//    public String eventFormat() {
//        return " " + this.connect.getName() + " > " + this.data();
//    }
//}
