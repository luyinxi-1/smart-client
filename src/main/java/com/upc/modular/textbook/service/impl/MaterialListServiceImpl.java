package com.upc.modular.textbook.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.upc.common.exception.BusinessErrorEnum;
import com.upc.common.exception.BusinessException;
import com.upc.common.responseparam.PageBaseReturnParam;
import com.upc.modular.textbook.entity.MaterialList;
import com.upc.modular.textbook.mapper.MaterialListMapper;
import com.upc.modular.textbook.param.MaterialListPageSearchParam;
import com.upc.modular.textbook.service.IMaterialListService;
import org.springframework.stereotype.Service;

@Service
public class MaterialListServiceImpl
        extends ServiceImpl<MaterialListMapper, MaterialList>
        implements IMaterialListService {

    /**
     * 根据教材ID分页查询资料列表
     * 注意：material_push_id 字段现在直接存储教材ID
     * 
     * @param param 分页查询参数
     * @return 分页结果
     */
    @Override
    public PageBaseReturnParam<MaterialList> getMaterialPageByTextbookId(MaterialListPageSearchParam param) {
        if (param == null) {
            throw new BusinessException(BusinessErrorEnum.PARAMETER_VALIDATION_ERROR);
        }
        Page<MaterialList> page = new Page<>(param.getCurrent(), param.getSize());
        LambdaQueryWrapper<MaterialList> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(MaterialList::getMaterialPushId, param.getTextbookId());
        Page<MaterialList> resultPage = this.page(page, queryWrapper);
        PageBaseReturnParam<MaterialList> returnParam = new PageBaseReturnParam<>();
        returnParam.setPageNo(resultPage.getCurrent());
        returnParam.setTotal(resultPage.getTotal());
        returnParam.setData(resultPage.getRecords());

        return returnParam;
    }

    /**
     * 根据教材ID单个新增资料
     * 
     * @param materialList 资料信息
     * @return 是否成功
     */
    @Override
    public boolean insertMaterialList(MaterialList materialList) {
        if (materialList == null || materialList.getMaterialPushId() == null) {
            throw new BusinessException(BusinessErrorEnum.PARAMETER_VALIDATION_ERROR, "教材ID不能为空");
        }
        return this.save(materialList);
    }

    /**
     * 根据 material_list_id 单个删除资料
     * 
     * @param id 资料ID
     * @return 是否成功
     */
    @Override
    public boolean deleteMaterialListById(Long id) {
        if (id == null) {
            throw new BusinessException(BusinessErrorEnum.PARAMETER_VALIDATION_ERROR, "ID不能为空");
        }
        return this.removeById(id);
    }
}
