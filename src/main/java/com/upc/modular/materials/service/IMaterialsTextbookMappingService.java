package com.upc.modular.materials.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.upc.modular.materials.controller.param.dto.MaterialsTextbookMappingPageSearchParam;
import com.upc.modular.materials.controller.param.vo.MaterialsTextbookMappingReturnParam;
import com.upc.modular.materials.entity.MaterialsTextbookMapping;
import com.baomidou.mybatisplus.extension.service.IService;
import com.upc.modular.materials.controller.param.vo.CombinedMaterialsReturnVO;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author xxx
 * @since 2025-11-30
 */
public interface IMaterialsTextbookMappingService extends IService<MaterialsTextbookMapping> {

    Page<MaterialsTextbookMappingReturnParam> getPage(MaterialsTextbookMappingPageSearchParam param);

    /**
     * 获取教材下的合并素材（应用素材+教学素材）
     *
     * @param textbookId 教材ID (服务端ID)
     * @param chapterId  章节ID (服务端ID)
     * @return 合并素材VO
     */
    CombinedMaterialsReturnVO getCombinedMaterialsByTextbookId(Long textbookId, Long chapterId);
}
