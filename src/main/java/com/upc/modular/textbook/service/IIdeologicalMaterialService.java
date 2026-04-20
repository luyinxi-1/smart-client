package com.upc.modular.textbook.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.upc.modular.textbook.entity.IdeologicalMaterial;

import java.util.List;

/**
 * 教学思政 服务接口
 *
 * @author byh
 * @since 2025-07-08
 */
public interface IIdeologicalMaterialService extends IService<IdeologicalMaterial> {

    /**
     * 按条件查询教学思政（本地查询）
     *
     * @param textbookId        教材ID
     * @param textbookCatalogId 章节ID
     * @param name              名称（模糊查询）
     * @param type              类型（模糊查询）
     * @return 教学思政列表
     */
    List<IdeologicalMaterial> getIdeologicalMaterialByConditions(
            Long textbookId, Long textbookCatalogId, String name, String type);

}
