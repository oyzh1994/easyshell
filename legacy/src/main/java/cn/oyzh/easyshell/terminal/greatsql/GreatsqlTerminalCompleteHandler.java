//package cn.oyzh.easyshell.terminal.greatsql;
//
//import cn.oyzh.fx.db.util.DBUtil;
//import cn.oyzh.fx.terminal.command.TerminalCommand;
//import cn.oyzh.fx.terminal.command.TerminalCommandHandler;
//import cn.oyzh.fx.terminal.complete.BaseTerminalCompleteHandler;
//import cn.oyzh.fx.terminal.execute.TerminalExecuteResult;
//
//import java.util.ArrayList;
//import java.util.List;
//
///**
// * greatsql终端提示器
// *
// * @author oyzh
// * @since 2026-06-16
// */
//public class GreatsqlTerminalCompleteHandler extends BaseTerminalCompleteHandler<GreatsqlTerminalPane> {
//
////    /**
////     * 创建命令处理器
////     *
////     * @param name 命令名称
////     * @return 命令处理器
////     */
////    private GreatsqlTerminalCommandHandler<TerminalCommand> newCommandHandler(String name) {
////        return new GreatsqlTerminalCommandHandler<>() {
////
////            @Override
////            public TerminalExecuteResult execute(TerminalCommand command, GreatsqlTerminalPane terminal) {
////                return terminal.eval(command.getCommand());
////            }
////
////            @Override
////            public String commandName() {
////                return name;
////            }
////        };
////    }
//
////    @Override
////    protected List<TerminalCommandHandler<?, ?>> findCommandHandlers(GreatsqlTerminalPane terminal, String line) {
////        List<TerminalCommandHandler<?, ?>> list = new ArrayList<>();
////        if (line.isEmpty()) {
////            for (String keyword : DBUtil.SQL_KEYWORDS) {
////                list.add(this.newCommandHandler(keyword));
////            }
////        } else {
////            list = super.findCommandHandlers(terminal, line);
////            if (list.isEmpty()) {
////                String upperLine = line.toUpperCase();
////                for (String keyword : DBUtil.SQL_KEYWORDS) {
////                    if (keyword.startsWith(upperLine)) {
////                        list.add(this.newCommandHandler(keyword));
////                    }
////                }
////            }
////        }
////        return list;
////    }
////
////    @Override
////    public boolean completion(String line, GreatsqlTerminalPane terminal) {
////        List<TerminalCommandHandler<?, ?>> handlers = this.findCommandHandlers(terminal, line);
////        if (handlers.isEmpty()) {
////            this.noMatch(line, terminal);
////        } else if (handlers.size() == 1) {
////            this.oneMatch(line, terminal, handlers.getFirst());
////        } else {
////            this.multiMatch(line, terminal, handlers);
////        }
////        return super.completion(line, terminal);
////    }
//
//    /**
//     * 当前实例
//     */
//    public static final GreatsqlTerminalCompleteHandler INSTANCE = new GreatsqlTerminalCompleteHandler();
//
//}
