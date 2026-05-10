package com.example.common.mybatis.handler;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import org.apache.ibatis.reflection.MetaObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * MyBatis-Plus 自动填充处理器：createTime / updateTime
 */
@Component
public class TimeMetaObjectHandler implements MetaObjectHandler {

    private static final Logger log = LoggerFactory.getLogger(TimeMetaObjectHandler.class);

    @Override
    public void insertFill(MetaObject metaObject) {
        LocalDateTime now = LocalDateTime.now();
        log.debug("insertFill: createTime={}, updateTime={}", now, now);
        this.strictInsertFill(metaObject, "createTime", LocalDateTime.class, now);
        this.strictInsertFill(metaObject, "updateTime", LocalDateTime.class, now);
    }

    @Override
    public void updateFill(MetaObject metaObject) {
        LocalDateTime now = LocalDateTime.now();
        log.debug("updateFill: updateTime={}", now);
        this.strictUpdateFill(metaObject, "updateTime", LocalDateTime.class, now);
    }
}
