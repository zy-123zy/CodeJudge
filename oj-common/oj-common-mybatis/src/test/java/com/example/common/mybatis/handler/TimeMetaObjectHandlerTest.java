package com.example.common.mybatis.handler;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.apache.ibatis.reflection.MetaObject;
import org.apache.ibatis.reflection.ReflectorFactory;
import org.apache.ibatis.reflection.factory.DefaultObjectFactory;
import org.apache.ibatis.reflection.factory.ObjectFactory;
import org.apache.ibatis.reflection.wrapper.DefaultObjectWrapperFactory;
import org.apache.ibatis.reflection.wrapper.ObjectWrapperFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 自动填充处理器单元测试
 */
class TimeMetaObjectHandlerTest {

    private TimeMetaObjectHandler handler;
    private ObjectFactory objectFactory;
    private ObjectWrapperFactory objectWrapperFactory;
    private ReflectorFactory reflectorFactory;

    @BeforeEach
    void setUp() {
        handler = new TimeMetaObjectHandler();
        objectFactory = new DefaultObjectFactory();
        objectWrapperFactory = new DefaultObjectWrapperFactory();
        reflectorFactory = new org.apache.ibatis.reflection.DefaultReflectorFactory();
        TableInfoHelper.initTableInfo(
                new MapperBuilderAssistant(new MybatisConfiguration(), ""),
                TestEntity.class);
    }

    @Test
    void testInsertFill() {
        TestEntity entity = new TestEntity();
        MetaObject metaObject = MetaObject.forObject(entity, objectFactory, objectWrapperFactory, reflectorFactory);

        handler.insertFill(metaObject);

        assertNotNull(entity.getCreateTime());
        assertNotNull(entity.getUpdateTime());
        // insertFill 时 createTime 和 updateTime 应该接近当前时间
        LocalDateTime now = LocalDateTime.now();
        assertTrue(entity.getCreateTime().isBefore(now.plusSeconds(1)));
        assertTrue(entity.getCreateTime().isAfter(now.minusSeconds(5)));
    }

    @Test
    void testUpdateFill() {
        TestEntity entity = new TestEntity();
        entity.setCreateTime(LocalDateTime.of(2024, 1, 1, 12, 0));
        entity.setUpdateTime(LocalDateTime.of(2024, 1, 1, 12, 0));
        MetaObject metaObject = MetaObject.forObject(entity, objectFactory, objectWrapperFactory, reflectorFactory);

        handler.updateFill(metaObject);

        // createTime 应保持不变
        assertEquals(LocalDateTime.of(2024, 1, 1, 12, 0), entity.getCreateTime());
        // updateTime 应该被更新
        assertNotNull(entity.getUpdateTime());
        assertTrue(entity.getUpdateTime().isAfter(LocalDateTime.of(2024, 6, 1, 0, 0)));
    }

    @Test
    void testInsertFillHasCorrectType() {
        TestEntity entity = new TestEntity();
        MetaObject metaObject = MetaObject.forObject(entity, objectFactory, objectWrapperFactory, reflectorFactory);

        handler.insertFill(metaObject);
        assertTrue(handler instanceof MetaObjectHandler);
    }

    @Test
    void testInsertAndUpdateFillSequence() {
        TestEntity entity = new TestEntity();
        MetaObject metaObject = MetaObject.forObject(entity, objectFactory, objectWrapperFactory, reflectorFactory);

        handler.insertFill(metaObject);
        LocalDateTime insertTime = entity.getCreateTime();
        assertEquals(insertTime, entity.getUpdateTime());

        // 模拟 Update
        handler.updateFill(metaObject);
        assertEquals(insertTime, entity.getCreateTime()); // createTime 不变
        assertTrue(entity.getUpdateTime().isAfter(insertTime) || entity.getUpdateTime().equals(insertTime));
    }

    // --- helper class ---

    public static class TestEntity {
        @TableField(fill = FieldFill.INSERT)
        private LocalDateTime createTime;
        @TableField(fill = FieldFill.INSERT_UPDATE)
        private LocalDateTime updateTime;

        public LocalDateTime getCreateTime() {
            return createTime;
        }

        public void setCreateTime(LocalDateTime createTime) {
            this.createTime = createTime;
        }

        public LocalDateTime getUpdateTime() {
            return updateTime;
        }

        public void setUpdateTime(LocalDateTime updateTime) {
            this.updateTime = updateTime;
        }
    }
}
