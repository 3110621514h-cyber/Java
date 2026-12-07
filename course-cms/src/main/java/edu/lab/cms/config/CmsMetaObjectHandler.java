package edu.lab.cms.config;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import java.sql.Timestamp;
import java.time.Instant;
import org.apache.ibatis.reflection.MetaObject;

/** MyBatis-Plus 元对象字段自动填充处理器：统一维护创建时间与更新时间。 */
public class CmsMetaObjectHandler implements MetaObjectHandler {
    @Override
    public void insertFill(MetaObject metaObject) {
        Timestamp now = Timestamp.from(Instant.now());
        strictInsertFill(metaObject, "createdAt", Timestamp.class, now);
        strictInsertFill(metaObject, "updatedAt", Timestamp.class, now);
    }

    @Override
    public void updateFill(MetaObject metaObject) {
        Timestamp now = Timestamp.from(Instant.now());
        strictUpdateFill(metaObject, "updatedAt", Timestamp.class, now);
    }
}
