package com.upc.modular.materials.service;

import com.upc.modular.materials.controller.param.vo.TeachingMaterialsReturnVo;
import com.upc.modular.materials.entity.TeachingMaterials;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author xxx
 * @since 2025-11-30
 */
public interface ITeachingMaterialsService extends IService<TeachingMaterials> {

    TeachingMaterialsReturnVo getTeachingMaterials(Long id, Long textbookId);

}
