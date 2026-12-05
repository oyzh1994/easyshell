package cn.oyzh.easyshell.mongo;

import com.mongodb.client.MongoDatabase;
import org.bson.Document;

import java.util.List;

/**
 *
 * @author oyzh
 * @since 2026-07-02
 */
public class ShellMongoUserUtil {
    /**
     * 私有构造，禁止实例化
     */
    private ShellMongoUserUtil() {
    }

    /**
     * 获取Users
     *
     * @param database 数据库
     * @return 获取到的Users
     */
    public static Document getUsers(MongoDatabase database) {
        Document command = new Document("usersInfo", 1);
        return database.runCommand(command);
    }

    /**
     * 获取用户
     *
     * @param database 数据库
     * @param username 参数
     * @return 获取到的用户
     */
    public static Document getUser(MongoDatabase database, String username) {
        Document command = new Document("usersInfo",
                new Document("user", username).append("db", database.getName())
        );
        return database.runCommand(command);
    }

    /**
     * 获取drop用户
     *
     * @param database 数据库
     * @param username 参数
     * @return 处理结果
     */
    public static Document dropUser(MongoDatabase database, String username) {
        Document command = new Document("dropUser", username);
        return database.runCommand(command);
    }

    /**
     * 创建用户
     *
     * @param database 数据库
     * @param user 用户
     * @param password 密码
     * @param roles 参数
     * @return 处理结果
     */
    public static Document createUser(MongoDatabase database, String user, String password,
                                       List<Document> roles) {
        Document command = new Document("createUser", user)
                .append("pwd", password)
                .append("roles", roles);
        return database.runCommand(command);
    }
}
