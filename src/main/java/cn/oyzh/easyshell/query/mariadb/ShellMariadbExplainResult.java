package cn.oyzh.easyshell.query.mariadb;

/**
 * MariaDB解释结果
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellMariadbExplainResult extends ShellMariadbQueryResult {

    @Override
    protected boolean prepareMetadata() {
        return false;
    }

    @Override
    protected boolean standardizeValues() {
        return false;
    }

}
