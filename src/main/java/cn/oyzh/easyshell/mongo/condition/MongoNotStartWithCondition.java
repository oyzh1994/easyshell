package cn.oyzh.easyshell.mongo.condition;

import cn.oyzh.easyshell.util.mongo.ShellMongoUtil;
import cn.oyzh.i18n.I18nHelper;
import com.mongodb.client.model.Filters;
import org.bson.conversions.Bson;

import java.util.regex.Pattern;

/**
 * 不是开始以条件
 *
 * @author oyzh
 * @since 2026-06-29
 */
public class MongoNotStartWithCondition extends MongoStartWithCondition {

    public final static MongoNotStartWithCondition INSTANCE = new MongoNotStartWithCondition();

    /**
     * 构造MongoNotStartWithCondition实例
     */
    public MongoNotStartWithCondition() {
        super(I18nHelper.notStartWith(), "NOT LIKE");
    }

    @Override
    public Bson wrapCondition(String columnName, Object condition) {
        String quote = Pattern.quote(condition.toString());
        Pattern pattern = Pattern.compile("^" + quote, Pattern.CASE_INSENSITIVE);
        Bson bson1;
        if (ShellMongoUtil.ID.equals(columnName)) {
            bson1 = MongoConditionUtil.idFilterRegexNot(pattern);
        } else {
            bson1 = Filters.and(Filters.exists(columnName), Filters.not(Filters.regex(columnName, pattern)));
        }
        return bson1;
    }
}
