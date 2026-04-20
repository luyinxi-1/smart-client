package com.upc.modular.textbook.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.upc.modular.textbook.entity.IdeologicalMaterial;
import com.upc.modular.textbook.mapper.IdeologicalMaterialMapper;
import com.upc.modular.textbook.service.IIdeologicalMaterialService;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 教学思政 服务实现类
 *
 * @author byh
 * @since 2025-07-08
 */
@Service
public class IdeologicalMaterialServiceImpl
        extends ServiceImpl<IdeologicalMaterialMapper, IdeologicalMaterial>
        implements IIdeologicalMaterialService {

    @Override
    public List<IdeologicalMaterial> getIdeologicalMaterialByConditions(
            Long textbookId, Long textbookCatalogId, String name, String type) {

        LambdaQueryWrapper<IdeologicalMaterial> queryWrapper = new LambdaQueryWrapper<>();

        // 按教材ID精确匹配
        queryWrapper.eq(textbookId != null, IdeologicalMaterial::getTextbookId, textbookId);

        // 按章节ID精确匹配
        queryWrapper.eq(textbookCatalogId != null, IdeologicalMaterial::getTextbookCatalogId, textbookCatalogId);

        // 按名称模糊查询
        queryWrapper.like(StringUtils.isNotBlank(name), IdeologicalMaterial::getName, name);

        // 按类型模糊查询
        queryWrapper.like(StringUtils.isNotBlank(type), IdeologicalMaterial::getType, type);

        return this.list(queryWrapper);
    }

}
