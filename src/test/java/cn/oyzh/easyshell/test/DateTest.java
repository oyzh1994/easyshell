package cn.oyzh.easyshell.test;

import cn.oyzh.common.date.LocalDateTimeUtil;
import cn.oyzh.common.util.StringUtil;
import org.junit.Test;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.util.Date;

/**
 * 日期时间格式化与解析的测试
 *
 * @author oyzh
 * @since 2026-01-10
 */
public class DateTest {

    public static final SimpleDateFormat FORMAT = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

    public static final SimpleDateFormat FORMAT_1 = new SimpleDateFormat("yyyy-MM-dd HH:mm");

    public static final SimpleDateFormat FORMAT_2 = new SimpleDateFormat("yyyy-MM-dd HH");

    public static final SimpleDateFormat FORMAT_T = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss");

    public static final SimpleDateFormat FORMAT_T_1 = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm");

    public static final SimpleDateFormat FORMAT_T_2 = new SimpleDateFormat("yyyy-MM-dd'T'HH");

    /**
     * 格式化
     *
     * @param value 值
     * @return 结果字符串
     */
    public static String format(Object value) {
        if (value == null) {
            return null;
        }
        long count = StringUtil.count(value.toString(), ':');
        SimpleDateFormat format;
        if (value.toString().contains("T")) {
            format = count == 3 ? FORMAT_T : count == 2 ? FORMAT_T_1 : FORMAT_T_2;
        } else {
            format = count == 3 ? FORMAT : count == 2 ? FORMAT_1 : FORMAT_2;
        }
        if (value instanceof LocalDateTime localDateTime) {
            return LocalDateTimeUtil.format(localDateTime, format.toPattern());
        }
        if (value instanceof java.util.Date date) {
            return format.format(date);
        }
        return value.toString();
    }

    /**
     * 测试
     *
     * @throws ParseException 异常
     */
    @Test
    public void test() throws ParseException {
        Date date = FORMAT_T_1.parse("2027-01-07T00:00");
        String s = format(date);
        System.out.println(s);
    }
}
