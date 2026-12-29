package cn.oyzh.easyshell.query.firebird;

/**
 * 达梦解释结果
 *
 * @author oyzh
 * @since 2026-12-29
 */
public class ShellFirebirdExplainResult extends ShellFirebirdQueryResult {

    @Override
    protected boolean prepareMetadata() {
        return false;
    }

    @Override
    protected boolean standardizeValues() {
        return false;
    }
}
