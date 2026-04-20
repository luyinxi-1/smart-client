package com.upc.modular.materials.service.impl;

import com.upc.common.exception.BusinessErrorEnum;
import com.upc.common.exception.BusinessException;
import com.upc.common.utils.UserUtils;
import com.upc.modular.materials.controller.param.vo.TeachingMaterialsReturnVo;
import com.upc.modular.materials.controller.param.vo.TeachingMaterialsReturnVo;
import com.upc.modular.materials.entity.MaterialsTextbookMapping;
import com.upc.modular.materials.entity.TeachingMaterials;
import com.upc.modular.materials.mapper.TeachingMaterialsMapper;
import com.upc.modular.materials.service.ITeachingMaterialsService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author xxx
 * @since 2025-11-30
 */
@Service
public class TeachingMaterialsServiceImpl extends ServiceImpl<TeachingMaterialsMapper, TeachingMaterials> implements ITeachingMaterialsService {

    // 移除自引用的自动注入字段
    // @Autowired
    // private ITeachingMaterialsService teachingMaterialsService;
    
    @Override
    public TeachingMaterialsReturnVo getTeachingMaterials(Long id, Long textbookId) {
        if (id == null)
            throw new BusinessException(BusinessErrorEnum.PARAMETER_VALIDATION_ERROR, "，参数 id 不能为空");

        TeachingMaterials materials = this.getById(id);
        if (ObjectUtils.isEmpty(materials))
            throw new BusinessException(BusinessErrorEnum.FILE_NOT_EXIST);

        Long currentUserId = UserUtils.get().getId();

        // 权限检查逻辑
/*        if (!materials.getIsPublic() && !materials.getCreator().equals(currentUserId) && userType != 0) {
            if (textbookId == null)
                throw new BusinessException(BusinessErrorEnum.NOT_PERMISSIONS, "，没有权限查看此文件");
            List<MaterialsTextbookMapping> textbookMappingList = materialsTextbookMappingService.list(
                    new LambdaQueryWrapper<MaterialsTextbookMapping>()
                            .eq(MaterialsTextbookMapping::getMaterialId, id)
                            .eq(MaterialsTextbookMapping::getTextbookId, textbookId));
            if (textbookMappingList.size() == 0)
                throw new BusinessException(BusinessErrorEnum.NOT_PERMISSIONS, "，没有权限查看此文件");
        }*/

        TeachingMaterialsReturnVo materialsReturnVo = new TeachingMaterialsReturnVo();
        BeanUtils.copyProperties(materials, materialsReturnVo);

        // 设置文件名
        materialsReturnVo.setFileName(materials.getFileName());

    /*    // 设置作者名
        Teacher teacher = teacherService.getById(materials.getCreator());
        if (teacher != null && ObjectUtils.isNotEmpty(teacher.getName())) {
            materialsReturnVo.setAuthorName(teacher.getName());
        }*/

        if (materials.getCreator() != null) {
            materialsReturnVo.setIsCreator(materials.getCreator().equals(currentUserId));
        } else {
            materialsReturnVo.setIsCreator(false);
        }

        return materialsReturnVo;
    }
}