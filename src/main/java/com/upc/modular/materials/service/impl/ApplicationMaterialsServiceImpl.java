package com.upc.modular.materials.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.upc.common.exception.BusinessErrorEnum;
import com.upc.common.exception.BusinessException;
import com.upc.common.utils.UserUtils;
import com.upc.modular.materials.controller.param.vo.ApplicationMaterialsDetailVO;
import com.upc.modular.materials.controller.param.vo.ApplicationMaterialsVO;
import com.upc.modular.materials.entity.ApplicationMaterials;
import com.upc.modular.materials.entity.ApplicationMaterialsMapping;
import com.upc.modular.materials.entity.ApplicationMaterialsTextbookMapping;
import com.upc.modular.materials.mapper.ApplicationMaterialsMapper;
import com.upc.modular.materials.mapper.ApplicationMaterialsMappingMapper;
import com.upc.modular.materials.service.IApplicationMaterialsService;
import com.upc.modular.textbook.entity.TextbookCatalog;
import com.upc.modular.textbook.mapper.TextbookCatalogMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.time.LocalDateTime;
import java.util.*;

/**
 * <p>
 * 应用素材服务实现类
 * </p>
 *
 * @author system
 * @since 2025-10-29
 */
@Slf4j
@Service
public class ApplicationMaterialsServiceImpl extends ServiceImpl<ApplicationMaterialsMapper, ApplicationMaterials> implements IApplicationMaterialsService {

    @Autowired
    private ApplicationMaterialsMappingMapper applicationMaterialsMappingMapper;

    @Autowired
    private TextbookCatalogMapper textbookCatalogMapper;


    @Autowired
    private ApplicationMaterialsMapper applicationMaterialsMapper;


    @Override
    public ApplicationMaterialsVO getApplicationMaterialsById(Long id, boolean includeTeachingMaterials) {
        if (id == null) {
            throw new BusinessException(BusinessErrorEnum.PARAMETER_VALIDATION_ERROR, "应用素材ID不能为空");
        }

        // 查询应用素材详情
        ApplicationMaterialsVO applicationMaterialsVO = baseMapper.selectApplicationMaterialsById(id);
        if (applicationMaterialsVO == null) {
            throw new BusinessException(BusinessErrorEnum.NO_EXIT, "应用素材不存在");
        }

        // 是否需要关联教学素材信息
        if (includeTeachingMaterials) {
            List<ApplicationMaterialsDetailVO> teachingMaterials = applicationMaterialsMappingMapper.getTeachingMaterialsByApplicationId(id);
            applicationMaterialsVO.setTeachingMaterials(teachingMaterials);
        }

        return applicationMaterialsVO;
    }

}
