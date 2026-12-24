package cn.oyzh.easyshell.terminal.polardb;

import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.terminal.command.TerminalCommand;
import cn.oyzh.fx.terminal.command.TerminalCommandHandler;
import cn.oyzh.fx.terminal.complete.BaseTerminalCompleteHandler;
import cn.oyzh.fx.terminal.execute.TerminalExecuteResult;

import java.util.ArrayList;
import java.util.List;

/**
 * PolarDB终端提示器
 *
 * @author oyzh
 * @since 2026-06-16
 */
public class PolardbTerminalCompleteHandler extends BaseTerminalCompleteHandler<PolardbTerminalPane> {

//    /**
//     * 创建命令处理器
//     *
//     * @param name 命令名称
//     * @return 命令处理器
//     */
//    private PolardbTerminalCommandHandler<TerminalCommand> newCommandHandler(String name) {
//        return new PolardbTerminalCommandHandler<>() {
//
//            @Override
//            public TerminalExecuteResult execute(TerminalCommand command, PolardbTerminalPane terminal) {
//                return terminal.eval(command.getCommand());
//            }
//
//            @Override
//            public String commandName() {
//                return name;
//            }
//        };
//    }
//
//    @Override
//    protected List<TerminalCommandHandler<?, ?>> findCommandHandlers(PolardbTerminalPane terminal, String line) {
//        List<TerminalCommandHandler<?, ?>> list = new ArrayList<>();
//        if (line.isEmpty()) {
//            for (String keyword : DBUtil.SQL_KEYWORDS) {
//                list.add(this.newCommandHandler(keyword));
//            }
//        } else {
//            list = super.findCommandHandlers(terminal, line);
//            if (list.isEmpty()) {
//                String upperLine = line.toUpperCase();
//                for (String keyword : DBUtil.SQL_KEYWORDS) {
//                    if (keyword.startsWith(upperLine)) {
//                        list.add(this.newCommandHandler(keyword));
//                    }
//                }
//            }
//        }
//        return list;
//    }

    @Override
    public boolean completion(String line, PolardbTerminalPane terminal) {
        List<TerminalCommandHandler<?, ?>> handlers = this.findCommandHandlers(terminal, line);
        if (handlers.isEmpty()) {
            this.noMatch(line, terminal);
        } else if (handlers.size() == 1) {
            this.oneMatch(line, terminal, handlers.getFirst());
        } else {
            this.multiMatch(line, terminal, handlers);
        }
        return true;
    }

    /**
     * 当前实例
     */
    public static final PolardbTerminalCompleteHandler INSTANCE = new PolardbTerminalCompleteHandler();

}
