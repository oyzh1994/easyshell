package cn.oyzh.easyshell.test.redis;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.redis.ShellRedisClientV2;
import org.junit.Test;

/**
 * Redis 连接与读写操作的测试
 *
 * @author oyzh
 * @since 2025-09-03
 */
public class RedisTest {

    /**
     * 执行test1处理
     *
     * @throws Throwable 异常
     */
    @Test
    public void test1() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setHost("127.0.0.1:6379");
        connect.setPassword("123456");
        ShellRedisClientV2 redisClient = new ShellRedisClientV2(connect);
        redisClient.start();
        redisClient.set(0, "s1", "123455");
        System.out.println(redisClient.get(0, "s1"));
    }

    /**
     * 执行test2处理
     *
     * @throws Throwable 异常
     */
    @Test
    public void test2() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setHost("127.0.0.1:8380");
        connect.setPassword("123456");
        connect.setSSLMode(true);
        ShellRedisClientV2 redisClient = new ShellRedisClientV2(connect);
        redisClient.start();
        redisClient.set(0, "s1", "123455");
        System.out.println(redisClient.get(0, "s1"));
    }

    /**
     * 执行test3处理
     *
     * @throws Throwable 异常
     */
    @Test
    public void test3() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setHost("127.0.0.1:6379");
        connect.setPassword("123456");
        ShellRedisClientV2 redisClient = new ShellRedisClientV2(connect);
        redisClient.start();
        redisClient.jsonSet(0, "1", "{\"a\":\"3\"}");

        Object o = redisClient.jsonGet(0, "1");
        System.out.println(o);
    }
}
