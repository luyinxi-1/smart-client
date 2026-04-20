package com.upc.modular.materials.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.upc.modular.materials.controller.param.vo.ApplicationMaterialsVO;
import com.upc.modular.materials.entity.ApplicationMaterials;

import java.util.List;

/**
 * <p>
 * 应用素材服务接口
 * </p>
 *
 * @author system
 * @since 2025-10-29
 */
public interface IApplicationMaterialsService extends IService<ApplicationMaterials> {

    /**
     * 根据ID查询应用素材详情
     *
     * @param id 应用素材ID
     * @param includeTeachingMaterials 是否包含关联的教学素材
     * @return 应用素材详情
     */
    ApplicationMaterialsVO getApplicationMaterialsById(Long id, boolean includeTeachingMaterials);


}
