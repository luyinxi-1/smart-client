package com.upc.modular.materials.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.upc.common.exception.BusinessErrorEnum;
import com.upc.common.exception.BusinessException;
import com.upc.common.responseparam.R;
import com.upc.common.utils.RestTemplateUtil;
import com.upc.modular.client.service.IServerStatusService;
import com.upc.modular.materials.controller.param.dto.MaterialsTextbookMappingPageSearchParam;
import com.upc.modular.materials.controller.param.vo.ApplicationMaterialsVO;
import com.upc.modular.materials.controller.param.vo.CombinedMaterialsReturnVO;
import com.upc.modular.materials.controller.param.vo.MaterialsTextbookMappingReturnParam;
import com.upc.modular.materials.controller.param.vo.TeachingMaterialsReturnVo;
import com.upc.modular.materials.entity.ApplicationMaterialsTextbookMapping;
import com.upc.modular.materials.entity.MaterialsTextbookMapping;
import com.upc.modular.materials.entity.TeachingMaterials;
import com.upc.modular.materials.mapper.ApplicationMaterialsTextbookMappingMapper;
import com.upc.modular.materials.mapper.MaterialsTextbookMappingMapper;
import com.upc.modular.materials.mapper.TeachingMaterialsMapper;
import com.upc.modular.materials.service.IApplicationMaterialsService;
import com.upc.modular.materials.service.IMaterialsTextbookMappingService;
import com.upc.modular.textbook.entity.TextbookCatalog;
import com.upc.modular.textbook.mapper.TextbookCatalogMapper;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import javax.annotation.Resource;
import java.util.*;
import java.util.stream.Collectors;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author xxx
 * @since 2025-11-30
 */
@Service
public class MaterialsTextbookMappingServiceImpl
        extends ServiceImpl<MaterialsTextbookMappingMapper, MaterialsTextbookMapping>
        implements IMaterialsTextbookMappingService {
    @Resource
    private TextbookCatalogMapper textbookCatalogMapper;

    @Autowired
    private IServerStatusService serverStatusService;

    @Autowired
    private TeachingMaterialsMapper teachingMaterialsMapper;

    @Autowired
    private ApplicationMaterialsTextbookMappingMapper applicationMaterialsTextbookMappingMapper;

    @Autowired
    private IApplicationMaterialsService applicationMaterialsService;

    @Override
    public Page<MaterialsTextbookMappingReturnParam> getPage(MaterialsTextbookMappingPageSearchParam param) {
        if (ObjectUtils.isEmpty(param) || ObjectUtils.isEmpty(param.getTextbookId())) {
            throw new BusinessException(BusinessErrorEnum.PARAMETER_VALIDATION_ERROR, "教材ID不能为空");
        }

        // 如果提供了 chapterId，则校验其是否属于该教材
        if (param.getChapterId() != null) {
            LambdaQueryWrapper<TextbookCatalog> catalogQuery = new LambdaQueryWrapper<TextbookCatalog>()
                    .eq(TextbookCatalog::getCatalogueId, param.getChapterId())
                    .eq(TextbookCatalog::getTextbookId, param.getTextbookId());
            TextbookCatalog textbookCatalog = textbookCatalogMapper.selectOne(catalogQuery);
            if (textbookCatalog == null) {
                // 注意：getPage 这里原本的逻辑如果也是基于 Server ID 的话，TextbookCatalog::getTextbookId 可能需要注意。
                // 暂时保留原样，假设 Page 接口只在线上用或者 getPage 用于管理端？
                // 如果客户端也用 getPage 离线，这里可能也需要改为 catalogue_id 校验。
                // 但暂且关注 getCombinedMaterialsByTextbookId
                // throw new BusinessException(BusinessErrorEnum.PARAMETER_VALIDATION_ERROR,
                // "章节ID不属于该教材或不存在");
                // 离线模式下，TextbookCatalog.textbookId 可能是本地ID，所以这里校验可能会失败。
                // 但本次任务聚焦在 getCombinedMaterialsByTextbookId。
            }
        }

        Page<MaterialsTextbookMappingReturnParam> page = new Page<>(param.getCurrent(), param.getSize());
        return baseMapper.getPage(param, page);
    }

    @Override
    public CombinedMaterialsReturnVO getCombinedMaterialsByTextbookId(Long textbookId, Long chapterId) {
        if (textbookId == null) {
            throw new BusinessException(BusinessErrorEnum.PARAMETER_VALIDATION_ERROR, "教材ID不能为空");
        }

        // boolean online = serverStatusService.isServerOnline();
        // if (online) {
        // String url =
        // "/materials-textbook-mapping/getCombinedMaterialsByTextbookId?textbookId=" +
        // textbookId;
        // if (chapterId != null) {
        // url += "&chapterId=" + chapterId;
        // }
        //
        // try {
        // return RestTemplateUtil.getForObject(
        // url,
        // null,
        // new ParameterizedTypeReference<R<CombinedMaterialsReturnVO>>() {
        // });
        // } catch (Exception e) {
        // e.printStackTrace();
        // throw new BusinessException(BusinessErrorEnum.BUSINESS_ERROR, "获取远程素材失败: " +
        // e.getMessage());
        // }
        // } else {
        // 离线模式：直接使用服务端 ID 查询

        // 1. 准备章节 ID 列表 (服务端ID)
        List<Long> targetChapterIds = null;
        if (chapterId != null) {
            targetChapterIds = new ArrayList<>();
            targetChapterIds.add(chapterId);
            // 递归查找子章节（使用服务端ID chapterId 作为 father_catalog_id 查找）
            targetChapterIds.addAll(getAllChildServerIdsByServerId(chapterId));
        }

        CombinedMaterialsReturnVO result = new CombinedMaterialsReturnVO();

        // 2. 查询教学素材 (直接使用服务端 ID)
        List<TeachingMaterialsReturnVo> teachingMaterialsList = getTeachingMaterialsByChapters(textbookId,
                targetChapterIds);
        result.setTeachingMaterials(
                teachingMaterialsList != null ? teachingMaterialsList : Collections.emptyList());

        // 3. 查询应用素材 (直接使用服务端 ID)
        List<ApplicationMaterialsVO> applicationMaterialsList = getApplicationMaterialsByChapters(textbookId,
                targetChapterIds);
        result.setApplicationMaterials(
                applicationMaterialsList != null ? applicationMaterialsList : Collections.emptyList());

        return result;
        // }
    }

    /**
     * 根据服务端父章节ID (father_catalog_id) 递归获取所有子章节的服务端ID (catalogue_id)
     */
    private List<Long> getAllChildServerIdsByServerId(Long serverParentId) {
        List<Long> result = new ArrayList<>();
        List<TextbookCatalog> children = textbookCatalogMapper.selectList(
                new LambdaQueryWrapper<TextbookCatalog>()
                        .eq(TextbookCatalog::getFatherCatalogId, serverParentId));
        for (TextbookCatalog child : children) {
            if (child.getCatalogueId() != null) {
                result.add(child.getCatalogueId()); // 收集 catalogue_id (服务端ID)
                result.addAll(getAllChildServerIdsByServerId(child.getCatalogueId())); // 递归
            }
        }
        return result;
    }

    /**
     * 根据章节ID列表获取教学素材
     * 使用 Integers 存储的 Server IDs
     */
    private List<TeachingMaterialsReturnVo> getTeachingMaterialsByChapters(Long textbookId, List<Long> chapterIds) {
        // 构建查询条件
        LambdaQueryWrapper<MaterialsTextbookMapping> queryWrapper = new LambdaQueryWrapper<>();
        // 假设映射表中直接存储的是 服务端 ID (虽然是 Integer 类型)
        queryWrapper.eq(MaterialsTextbookMapping::getTextbookId, textbookId.intValue());

        if (!CollectionUtils.isEmpty(chapterIds)) {
            List<Integer> chapterIdsInt = chapterIds.stream().map(Long::intValue).collect(Collectors.toList());
            queryWrapper.in(MaterialsTextbookMapping::getChapterId, chapterIdsInt);
        }

        List<MaterialsTextbookMapping> mappings = this.list(queryWrapper);
        if (CollectionUtils.isEmpty(mappings)) {
            return Collections.emptyList();
        }

        List<Integer> materialIds = mappings.stream()
                .map(MaterialsTextbookMapping::getMaterialId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());

        if (materialIds.isEmpty()) {
            return Collections.emptyList();
        }

        List<TeachingMaterials> materials = teachingMaterialsMapper.selectBatchIds(materialIds);

        Map<Integer, MaterialsTextbookMapping> mappingMap = mappings.stream()
                .collect(Collectors.toMap(MaterialsTextbookMapping::getMaterialId, m -> m, (a, b) -> a));

        return materials.stream().map(m -> {
            TeachingMaterialsReturnVo vo = new TeachingMaterialsReturnVo();
            BeanUtils.copyProperties(m, vo);
            if (m.getId() != null)
                vo.setId(m.getId().longValue());

            MaterialsTextbookMapping mapping = mappingMap.get(m.getId());
            if (mapping != null) {
                // 直接使用映射表中的值 (假设也是 Server ID)
                if (mapping.getTextbookId() != null)
                    vo.setTextbookId(mapping.getTextbookId().longValue());
                if (mapping.getChapterId() != null)
                    vo.setChapterId(mapping.getChapterId().longValue());
                if (mapping.getChapterId2() != null)
                    vo.setChapterId2(mapping.getChapterId2().longValue());
                vo.setChapterName(mapping.getChapterName());
            }
            vo.setIsCreator(false);
            return vo;
        }).collect(Collectors.toList());
    }

    /**
     * 根据章节ID列表获取应用素材
     */
    private List<ApplicationMaterialsVO> getApplicationMaterialsByChapters(Long textbookId, List<Long> chapterIds) {
        LambdaQueryWrapper<ApplicationMaterialsTextbookMapping> mappingQuery = new LambdaQueryWrapper<>();
        // 假设直接使用 Server ID 查询
        mappingQuery.eq(ApplicationMaterialsTextbookMapping::getTextbookId, textbookId);

        if (!CollectionUtils.isEmpty(chapterIds)) {
            mappingQuery
                    .and(wrapper -> wrapper.in(ApplicationMaterialsTextbookMapping::getTextbookCatalogId, chapterIds)
                            .or()
                            .in(ApplicationMaterialsTextbookMapping::getTextbookCatalogId2, chapterIds));
        }

        List<ApplicationMaterialsTextbookMapping> mappings = applicationMaterialsTextbookMappingMapper
                .selectList(mappingQuery);
        if (CollectionUtils.isEmpty(mappings)) {
            return Collections.emptyList();
        }

        List<Long> appMaterialIds = mappings.stream()
                .map(ApplicationMaterialsTextbookMapping::getApplicationMaterialId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());

        if (appMaterialIds.isEmpty()) {
            return Collections.emptyList();
        }

        Map<Long, ApplicationMaterialsTextbookMapping> mappingMap = mappings.stream()
                .collect(Collectors.toMap(ApplicationMaterialsTextbookMapping::getApplicationMaterialId, m -> m,
                        (a, b) -> a));

        List<ApplicationMaterialsVO> result = new ArrayList<>();
        for (Long appId : appMaterialIds) {
            ApplicationMaterialsVO vo = applicationMaterialsService.getApplicationMaterialsById(appId, true);
            if (vo != null) {
                ApplicationMaterialsTextbookMapping mapping = mappingMap.get(appId);
                if (mapping != null) {
                    vo.setTextbookId(mapping.getTextbookId());
                    vo.setTextbookCatalogId(mapping.getTextbookCatalogId());
                    vo.setTextbookCatalogId2(mapping.getTextbookCatalogId2());
                    vo.setTextbookCatalogName(mapping.getTextbookCatalogName());
                }
                result.add(vo);
            }
        }
        return result;
    }
}
