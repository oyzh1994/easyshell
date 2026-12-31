package cn.oyzh.easyshell.util.llm;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.store.ShellConnectStore;

import java.util.ArrayList;
import java.util.List;

/**
 * LLM连接支持工具类
 *
 * @author oyzh
 * @since 2026-12-30
 */
public final class ShellLLMConnectUtil {

    /**
     * 构造ShellLLMConnectUtil实例
     */
    private ShellLLMConnectUtil() {
    }

    /**
     * 判断连接是否支持大模型
     *
     * @param connect 连接
     * @return 是否支持
     */
    public static boolean supports(ShellConnect connect) {
        if (connect == null) {
            return false;
        }
        return connect.isSSHType()
                || connect.isLocalType()
                || connect.isWslType()
                || connect.isSFTPType()
                || connect.isFTPType()
                || connect.isS3Type()
                || connect.isSMBType()
                || connect.isWebdavType()
                || connect.isRedisType()
                || connect.isValkeyType()
                || connect.isZKType()
                || connect.isMongoType()
                || connect.isIpmiType()
                || connect.isRshType()
                || connect.isMoshType()
                || connect.isHttpType()
                || connect.isMysqlType()
                || connect.isMariadbType()
                || connect.isTidbType()
                || connect.isDoltType()
                || connect.isGreatsqlType()
                || connect.isOceanbaseType()
                || connect.isPolardbxType()
                || connect.isSqliteType()
                || connect.isH2Type()
                || connect.isDerbyType()
                || connect.isDamengType()
                || connect.isFirebirdType()
                || connect.isQuestdbType()
                || connect.isPostgresqlType()
                || connect.isOpenGaussType()
                || connect.isKingbaseType()
                || connect.isSqlServerType()
                || connect.isIrisType()
                || connect.isOracleType()
                || connect.isDb2Type()
                || connect.isJdbcType()
                || connect.isAccessType()
                || connect.isDuckdbType()
                || connect.isClickhouseType()
                || connect.isCrateDBType()
                || connect.isTdengineType();
    }

    /**
     * 加载支持大模型的连接
     *
     * @return 连接列表
     */
    public static List<ShellConnect> loadSupportedConnects() {
        List<ShellConnect> connects = ShellConnectStore.INSTANCE.load();
        if (connects == null || connects.isEmpty()) {
            return List.of();
        }
        List<ShellConnect> result = new ArrayList<>();
        for (ShellConnect connect : connects) {
            if (supports(connect)) {
                result.add(connect);
            }
        }
        return result;
    }
}
