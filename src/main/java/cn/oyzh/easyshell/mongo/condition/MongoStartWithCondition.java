package cn.oyzh.easyshell.mongo.condition;

import cn.oyzh.easyshell.util.mongo.ShellMongoUtil;
import cn.oyzh.i18n.I18nHelper;
import com.mongodb.client.model.Filters;
import org.bson.conversions.Bson;

import java.util.regex.Pattern;

/**
 * 开始以条件
 *
 * @author oyzh
 * @since 2026-06-29
 */
public class MongoStartWithCondition extends MongoCondition {

    public final static MongoStartWithCondition INSTANCE = new MongoStartWithCondition();

    /**
     * 构造MongoStartWithCondition实例
     */
    public MongoStartWithCondition() {
        super(I18nHelper.startWith(), "LIKE");
    }

    /**
     * 构造MongoStartWithCondition实例
     *
     * @param name 名称
     * @param value 值
     */
    public MongoStartWithCondition(String name, String value) {
        super(name, value);
    }

    @Override
    public Bson wrapCondition(String columnName, Object condition) {
        String quote = Pattern.quote(condition.toString());
        Pattern pattern = Pattern.compile("^" + quote, Pattern.CASE_INSENSITIVE);
        Bson bson1;
        if (ShellMongoUtil.ID.equals(columnName)) {
            bson1 = MongoConditionUtil.idFilterRegex(pattern);
        } else {
            bson1 = Filters.and(Filters.exists(columnName), Filters.regex(columnName, pattern));
        }
        return bson1;
    }
}
