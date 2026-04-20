package com.upc.modular.textbook.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.upc.common.responseparam.PageBaseReturnParam;
import com.upc.modular.textbook.entity.MaterialPush;
import com.upc.modular.textbook.param.PushMaterialInsertAndUpdateParam;

import java.util.List;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author MJ
 * @since 2025-10-29
 */
public interface IMaterialPushService extends IService<MaterialPush> {

    PushMaterialInsertAndUpdateParam getMaterialById(Long id);

}