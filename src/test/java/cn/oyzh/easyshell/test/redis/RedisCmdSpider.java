package cn.oyzh.easyshell.test.redis;

import cn.oyzh.easyshell.resp.ShellRespProtocol;

import cn.oyzh.easyshell.util.resp.ShellRespCommandUtil;

import cn.oyzh.common.file.FileUtil;
import cn.oyzh.common.util.CharsetUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.terminal.resp.RespTerminalManager;
import cn.oyzh.easyshell.terminal.resp.RespTerminalPane;
import cn.oyzh.easyshell.util.resp.ShellRespCommand;
import cn.oyzh.fx.terminal.command.TerminalCommandHandler;
import cn.oyzh.fx.terminal.util.TerminalManager;
import com.alibaba.fastjson2.JSONObject;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * 抓取 Redis 官方命令文档并生成命令配置的爬虫
 *
 * @author oyzh
 * @since 2025-09-08
 */
public class RedisCmdSpider {

    private final String descUrl = "https://redis.io/docs/latest/commands/";

    private final String detailUrl = "https://redis.io/docs/latest/commands/";

//    private final String filePath = "D:\\Workspaces\\OYZH\\easyredis\\src\\main\\resources\\redis_commands.json";
    private final String filePath = "/Users/oyzh/IdeaProjects/oyzh/easyshell/src/main/resources/redis_commands.json";

    /**
     * 执行fetch处理
     *
     * @throws IOException 异常
     */
    private void fetch() throws IOException {
        System.out.println("fetch start---------->");
        RespTerminalManager.registerHandlers();
        Collection<TerminalCommandHandler<?, ?>> list = TerminalManager.listHandler(RespTerminalPane.TERMINAL_NAME);
        List<ShellRespCommand> list1 = new ArrayList<>();
        Document document = Jsoup.connect(descUrl).get();
        Elements articles = document.getElementsByTag("article");
        int count = list.size();
        int sum = 0;
        for (TerminalCommandHandler value : list) {
            try {
                String cmdName = value.commandFullName();
                // if (StrUtil.isNotBlank(value.commandSubName())) {
                //     cmdName = cmdName + " " + value.commandSubName();
                // }
                if (!this.isNeedFetch(cmdName)) {
                    System.out.println("command:" + cmdName + " skip.");
                    continue;
                }
                System.out.println("fetch command:" + cmdName);
                ShellRespCommand command = new ShellRespCommand();
                command.setCommand(cmdName);
                for (Element article : articles) {
                    // System.out.println(article);
                    String attr = article.attr("data-name");
                    if (cmdName.toUpperCase(Locale.ROOT).equalsIgnoreCase(attr)) {
                        Elements p = article.getElementsByTag("p");
                        String text = p.text();
                        command.setDesc(text);
                        System.out.println(text);
                        System.out.println("-------------------------------------->");
                        break;
                    }
                }
                this.getDetail(cmdName, command);
                list1.add(command);
            } catch (Exception ex) {
                ex.printStackTrace();
            } finally {
                System.out.println("count:" + count + " ,sum:" + ++sum);
            }
        }

        List<ShellRespCommand> list2 = new ArrayList<>(list1);
        for (ShellRespCommand command : ShellRespCommandUtil.getCommands(ShellRespProtocol.REDIS)) {
            Optional<ShellRespCommand> optional = list1.parallelStream().filter(c -> c.getCommand().equalsIgnoreCase(command.getCommand())).findAny();
            if (optional.isEmpty()) {
                list2.add(command);
            }
        }
        String json = JSONObject.toJSONString(list2);
        FileUtil.writeUtf8String(json, filePath);
        System.out.println("fetch finish---------->");
    }

    /**
     * 判断是否为NeedFetch
     *
     * @param cmdName 命令名称
     * @return 是否满足条件
     */
    private boolean isNeedFetch(String cmdName) {
        if (StringUtil.equalsAnyIgnoreCase(cmdName, "clear", "help", "connect")) {
            return false;
        }
        ShellRespCommand command = ShellRespCommandUtil.getCommand(ShellRespProtocol.REDIS, cmdName);
        if (command == null || StringUtil.isBlank(command.getAvailable()) || StringUtil.isBlank(command.getArgs())) {
            return true;
        }
        // if (command == null || StrUtil.isBlank(command.getDesc()) || StrUtil.isBlank(command.getAvailable())
        //         || StrUtil.isBlank(command.getArgs())) {
        //     return true;
        // }
        return false;
    }

    /**
     * 获取Detail
     *
     * @param cmdName 命令名称
     * @param redisCommand redis命令
     * @throws Exception 异常
     */
    private void getDetail(String cmdName, ShellRespCommand redisCommand) throws Exception {
        String name = cmdName.replaceAll(" ", "-");
        Document document = Jsoup.connect(this.detailUrl + name + "/").get();
        // System.out.println(document.html());
        Elements args = document.getElementsByClass("command-syntax");
        String argsText = args.text();
        redisCommand.setArgs(argsText);
        Elements available = document.getElementsByClass("prose").getFirst().getElementsByTag("dd");
        String availableText = available.getFirst().text();
        redisCommand.setAvailable(availableText);

        System.out.println(argsText);
        System.out.println(availableText);
        System.out.println("-------------------------------------->");
    }

    /**
     * 程序入口
     *
     * @param args 参数
     * @throws Exception 异常
     */
    public static void main(String... args) throws Exception {
        RedisCmdSpider spider = new RedisCmdSpider();
        spider.fetch();
    }
}
