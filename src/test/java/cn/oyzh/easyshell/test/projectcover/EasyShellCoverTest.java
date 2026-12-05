package cn.oyzh.easyshell.test.projectcover;

import cn.oyzh.i18n.I18nCoverChecker;
import org.junit.Test;

/**
 * easyshell 国际化与界面覆盖率检查的测试入口
 *
 * @author oyzh
 * @since 2026-09-06
 */
public class EasyShellCoverTest {

    /**
     * 测试
     *
     * @throws Exception 异常
     */
    @Test
    public void test() throws Exception {
        I18nCoverChecker i18nChecker1 = new I18nCoverChecker();
        i18nChecker1.setMainI18n("zh_CN");
        i18nChecker1.setPrefx("base_i18n_");
        i18nChecker1.setProjectPath(i18nChecker1.getClass().getResource("").toExternalForm());
        i18nChecker1.i18Check();

        I18nCoverChecker i18nChecker2 = new I18nCoverChecker();
        i18nChecker2.setMainI18n("zh_CN");
        i18nChecker2.setPrefx("base_compound_");
        i18nChecker2.setProjectPath(i18nChecker1.getClass().getResource("").toExternalForm());
        i18nChecker2.i18Check();

        I18nCoverChecker i18nChecker3 = new I18nCoverChecker();
        i18nChecker3.setMainI18n("zh_CN");
        i18nChecker3.setPrefx("i18n_");
        i18nChecker3.setProjectPath(this.getClass().getResource("").toExternalForm());
        i18nChecker3.i18Check();

        EasyShellCoverStarter.main(null);
    }

}
