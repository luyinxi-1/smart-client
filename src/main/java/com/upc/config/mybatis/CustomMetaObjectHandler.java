package com.upc.config.mybatis;

import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.upc.common.utils.UserUtils;
import org.apache.ibatis.reflection.MetaObject;

import java.time.LocalDateTime;

import static com.upc.config.mybatis.MybatisConst.*;


public class CustomMetaObjectHandler implements MetaObjectHandler {

    /**
     * 插入记录时自动填充字段
     *
     * @param metaObject 元对象
     */
    @Override
    public void insertFill(MetaObject metaObject) {
        if (metaObject.hasSetter(CREATOR) && ObjectUtil.isNull(metaObject.getValue(CREATOR)))
            setFieldValByName(CREATOR, UserUtils.get().getId(), metaObject);

        if (metaObject.hasSetter(ADD_DATE_TIME) && ObjectUtil.isNull(metaObject.getValue(ADD_DATE_TIME)))
            setFieldValByName(ADD_DATE_TIME, LocalDateTime.now(), metaObject);

        if (UserUtils.get() != null && UserUtils.get().getId() != null) {
            Long userId = UserUtils.get().getId();
            if (metaObject.hasSetter(OPERATOR) && ObjectUtil.isNull(metaObject.getValue(OPERATOR)))
                setFieldValByName(OPERATOR, userId, metaObject);
        }


        if (metaObject.hasSetter(OPERATION_DATE_TIME) && ObjectUtil.isNull(metaObject.getValue(OPERATION_DATE_TIME)))
            setFieldValByName(OPERATION_DATE_TIME, LocalDateTime.now(), metaObject);
    }


    /**
     * 更新字段时自动填充字段
     *
     * @param metaObject 元对象
     */
    @Override
    public void updateFill(MetaObject metaObject) {
        if (UserUtils.get() != null && UserUtils.get().getId() != null)
            if (metaObject.hasSetter(OPERATOR))
                setFieldValByName(OPERATOR, UserUtils.get().getId(), metaObject);

        if (metaObject.hasSetter(OPERATION_DATE_TIME))
            setFieldValByName(OPERATION_DATE_TIME, LocalDateTime.now(), metaObject);
    }
}
