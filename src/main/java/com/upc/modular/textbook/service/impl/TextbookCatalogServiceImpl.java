package com.upc.modular.textbook.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.upc.common.exception.BusinessErrorEnum;
import com.upc.common.exception.BusinessException;
import com.upc.modular.textbook.entity.IdTextbookCatalog;
import com.upc.modular.textbook.entity.LearningAnnotationsAndLabels;
import com.upc.modular.textbook.entity.Textbook;
import com.upc.modular.textbook.entity.TextbookCatalog;
import com.upc.modular.textbook.mapper.IdTextbookCatalogMapper;
import com.upc.modular.textbook.mapper.TextbookCatalogMapper;
import com.upc.modular.textbook.mapper.TextbookMapper;
import com.upc.modular.textbook.param.ReadTextbookReturnParam;
import com.upc.modular.textbook.param.TextbookTree;
import com.upc.modular.textbook.service.ILearningAnnotationsAndLabelsService;
import com.upc.modular.textbook.service.ITextbookCatalogService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.upc.modular.textbook.service.ITextbookService;
import com.upc.modular.textbook.service.IUseridTextbookService;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.*;
import java.util.stream.Collectors;
import com.upc.modular.user.service.IUserLoginService;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author la
 * @since 2025-08-27
 */
@Slf4j
@Service
public class TextbookCatalogServiceImpl extends ServiceImpl<TextbookCatalogMapper, TextbookCatalog>
        implements ITextbookCatalogService {

    @Autowired
    private ILearningAnnotationsAndLabelsService labelsService;

    @Resource
    private IUseridTextbookService useridTextbookService;
    @Autowired
    private TextbookCatalogMapper textbookCatalogMapper;
    @Autowired
    private TextbookMapper textbookMapper;
    @Autowired
    private IdTextbookCatalogMapper idTextbookCatalogMapper;

    @Autowired
    private IUserLoginService userLoginService;

    @Override
    public List<TextbookCatalog> readTextbook(Long id) {
        return readTextbook(id, null);
    }

    @Override
    public List<TextbookTree> getTextbookCatalogTree(Long textbookId) {
        // 获取当前用户ID
        Long userId = userLoginService.getUserId();

        // 按 textbookId 和 userId 查询，避免多用户重复
        LambdaQueryWrapper<IdTextbookCatalog> wrapper = new LambdaQueryWrapper<IdTextbookCatalog>()
                .eq(IdTextbookCatalog::getTextbookId, textbookId)
                .orderByAsc(IdTextbookCatalog::getSort);
        if (userId != null) {
            wrapper.eq(IdTextbookCatalog::getUserId, userId);
        }
        List<IdTextbookCatalog> catalogList = idTextbookCatalogMapper.selectList(wrapper);

        // 用 catalogue_id 当节点 ID
        Map<Long, TextbookTree> nodeMap = new HashMap<>();
        for (IdTextbookCatalog record : catalogList) {
            String plainText = record.getCatalogName() != null
                    ? Jsoup.parse(record.getCatalogName()).text()
                    : null;

            TextbookTree node = new TextbookTree()
                    // 对前端暴露的 catalogId = catalogue_id
                    .setCatalogId(record.getCatalogueId())
                    .setTextbookId(record.getTextbookId())
                    .setCatalogName(plainText)
                    .setCatalogLevel(record.getCatalogLevel())
                    // father_catalog_id 里请确保存的是“父节点的 catalogue_id”
                    .setFatherCatalogId(record.getFatherCatalogId())
                    .setSort(record.getSort())
                    .setChildren(new ArrayList<>());

            nodeMap.put(record.getCatalogueId(), node);
        }

        List<TextbookTree> roots = new ArrayList<>();
        for (IdTextbookCatalog record : catalogList) {
            Long selfId = record.getCatalogueId(); // 自己的 catalogue_id
            Long parentId = record.getFatherCatalogId();// 父节点的 catalogue_id

            TextbookTree node = nodeMap.get(selfId);
            if (parentId == null || !nodeMap.containsKey(parentId)) {
                // 没父节点 / 父节点不存在 => 根
                roots.add(node);
            } else {
                nodeMap.get(parentId).getChildren().add(node);
            }
        }
        return roots;
    }

    @Override
    public List<TextbookCatalog> readTextbook(Long textbookId, Long userId) {
        if (textbookId == null) {
            throw new BusinessException(BusinessErrorEnum.PARAMETER_VALIDATION_ERROR);
        }

        // 如果提供了用户ID，则验证该用户是否有权限查看此教材
        if (userId != null) {
            LambdaQueryWrapper<com.upc.modular.textbook.entity.IdTextbook> userTextbookWrapper = new LambdaQueryWrapper<>();
            userTextbookWrapper.eq(com.upc.modular.textbook.entity.IdTextbook::getTextbookid, textbookId)
                    .eq(com.upc.modular.textbook.entity.IdTextbook::getUserid, userId);

            long count = useridTextbookService.count(userTextbookWrapper);
            if (count == 0) {
                throw new BusinessException(BusinessErrorEnum.NO_EXIT, "您没有权限查看此教材或教材不存在");
            }
        }

        // 1. 获取已按sort排好序的原始列表
        LambdaQueryWrapper<TextbookCatalog> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(TextbookCatalog::getTextbookId, textbookId);
        queryWrapper.orderBy(true, true, TextbookCatalog::getSort);
        List<TextbookCatalog> textbookCatalogList = this.list(queryWrapper);

        if (textbookCatalogList == null || textbookCatalogList.isEmpty()) {
            return new ArrayList<>();
        }

        // 2. 获取需要应用的批注内容
        List<LearningAnnotationsAndLabels> learningAnnotationsAndLabels = labelsService.selectLabels(textbookId);
        if (learningAnnotationsAndLabels == null || learningAnnotationsAndLabels.isEmpty()) {
            return textbookCatalogList;
        }

        // 3. 创建一个仅用于快速查找的Map
        Map<Long, TextbookCatalog> lookupMap = textbookCatalogList.stream()
                .collect(Collectors.toMap(TextbookCatalog::getId, catalog -> catalog));

        // 4. 遍历批注，通过lookupMap快速找到并更新原始列表中的对象
        for (LearningAnnotationsAndLabels annotationsAndLabel : learningAnnotationsAndLabels) {
            Long catalogIdToUpdate = annotationsAndLabel.getCatalogId();
            TextbookCatalog catalogToUpdate = lookupMap.get(catalogIdToUpdate);

            if (catalogToUpdate != null) {
                catalogToUpdate.setContent(annotationsAndLabel.getContent());
            }
        }

        return textbookCatalogList;
    }

    @Override
    public List<ReadTextbookReturnParam> readTextbookCatalog(Long textbookId, Long catalogueId) {
        if (textbookId == null || catalogueId == null) {
            throw new BusinessException(BusinessErrorEnum.PARAMETER_VALIDATION_ERROR);
        }

        // 获取当前用户ID
        Long userId = userLoginService.getUserId();

        // 1. 用 IdTextbookCatalogMapper 通过 catalogue_id 和 userId 找根节点
        LambdaQueryWrapper<IdTextbookCatalog> queryWrapper = Wrappers.<IdTextbookCatalog>lambdaQuery()
                .eq(IdTextbookCatalog::getTextbookId, textbookId)
                .eq(IdTextbookCatalog::getCatalogueId, catalogueId);
        if (userId != null) {
            queryWrapper.eq(IdTextbookCatalog::getUserId, userId);
        }
        IdTextbookCatalog root = idTextbookCatalogMapper.selectOne(queryWrapper);
        if (root == null) {
            return new ArrayList<>();
        }

        // 2. 在“服务端ID空间”里收集所有 catalogue_id
        Set<Long> allCatalogueIds = new HashSet<>();
        allCatalogueIds.add(catalogueId);
        collectAllChildCatalogueIds(textbookId, catalogueId, allCatalogueIds);

        // 3. 查出所有本地记录（加入userId过滤）
        LambdaQueryWrapper<IdTextbookCatalog> listWrapper = Wrappers.<IdTextbookCatalog>lambdaQuery()
                .eq(IdTextbookCatalog::getTextbookId, textbookId)
                .in(IdTextbookCatalog::getCatalogueId, allCatalogueIds)
                .orderByAsc(IdTextbookCatalog::getSort);
        if (userId != null) {
            listWrapper.eq(IdTextbookCatalog::getUserId, userId);
        }
        List<IdTextbookCatalog> catalogList = idTextbookCatalogMapper.selectList(listWrapper);
        if (catalogList == null || catalogList.isEmpty()) {
            return new ArrayList<>();
        }

        // 4. 转 DTO，并用 catalogueId 建索引（因为 LearningAnnotationsAndLabels.catalogId =
        // TextbookCatalog.catalogueId）
        List<ReadTextbookReturnParam> result = new ArrayList<>();
        Map<Long, ReadTextbookReturnParam> catalogueIdToDtoMap = new HashMap<>();

        for (IdTextbookCatalog entity : catalogList) {
            ReadTextbookReturnParam dto = new ReadTextbookReturnParam();
            BeanUtils.copyProperties(entity, dto);
            result.add(dto);

            Long catId = entity.getCatalogueId(); // 关键修改：使用服务端 ID (catalogue_id) 匹配批注
            if (catId != null) {
                catalogueIdToDtoMap.put(catId, dto);
            }
        }

        // 5. 去 HTML 标签
        for (ReadTextbookReturnParam item : result) {
            String rawHtml = item.getCatalogName();
            if (rawHtml != null) {
                item.setCatalogNameWithoutHtml(Jsoup.parse(rawHtml).text());
            }
        }

        // 6. 套上需要应用的批注内容
        List<LearningAnnotationsAndLabels> learningAnnotationsAndLabels = labelsService.selectLabels(textbookId);
        if (learningAnnotationsAndLabels != null && !learningAnnotationsAndLabels.isEmpty()) {
            for (LearningAnnotationsAndLabels annotationsAndLabel : learningAnnotationsAndLabels) {
                Long catalogIdToUpdate = annotationsAndLabel.getCatalogId();

                // 先看这个 catalogId 在 map 里能不能命中
                boolean matched = catalogueIdToDtoMap.containsKey(catalogIdToUpdate);
                String contentPreview = annotationsAndLabel.getContent();
                if (contentPreview != null && contentPreview.length() > 20) {
                    contentPreview = contentPreview.substring(0, 20) + "...";
                }

                /*
                 * // ===== 调试日志 2：每条批注是否能匹配到 DTO =====
                 * log.info("Annotation => catalogId={}, matchedDto={}, contentPreview={}",
                 * catalogIdToUpdate, matched, contentPreview);
                 */

                ReadTextbookReturnParam dto = catalogueIdToDtoMap.get(catalogIdToUpdate);
                if (dto != null) {
                    // 把批注内容覆盖到 DTO 上
                    dto.setContent(annotationsAndLabel.getContent());
                }
            }
        }

        // 如果你也想带上 creatorName，可以在这里按第一个方法再补一段

        return result;
    }

    // 递归同样用 IdTextbookCatalogMapper
    private void collectAllChildCatalogueIds(Long textbookId,
            Long parentCatalogueId,
            Set<Long> catalogueIds) {

        List<IdTextbookCatalog> children = idTextbookCatalogMapper.selectList(
                Wrappers.<IdTextbookCatalog>lambdaQuery()
                        .eq(IdTextbookCatalog::getTextbookId, textbookId)
                        .eq(IdTextbookCatalog::getFatherCatalogId, parentCatalogueId));
        if (children == null || children.isEmpty()) {
            return;
        }

        for (IdTextbookCatalog child : children) {
            Long childCatalogueId = child.getCatalogueId();
            if (childCatalogueId != null && catalogueIds.add(childCatalogueId)) {
                collectAllChildCatalogueIds(textbookId, childCatalogueId, catalogueIds);
            }
        }
    }
}