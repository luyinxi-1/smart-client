package com.upc.modular.textbook.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.upc.common.responseparam.PageBaseReturnParam;
import com.upc.modular.textbook.entity.MaterialList;
import com.upc.modular.textbook.param.MaterialListPageSearchParam;

public interface IMaterialListService extends IService<MaterialList> {

    /**
     * 根据教材ID分页查询资料列表
     * 注意：material_push_id 字段现在直接存储教材ID
     * 
     * @param param 分页查询参数
     * @return 分页结果
     */
    PageBaseReturnParam<MaterialList> getMaterialPageByTextbookId(MaterialListPageSearchParam param);

    /**
     * 根据教材ID单个新增资料
     * 
     * @param materialList 资料信息
     * @return 是否成功
     */
    boolean insertMaterialList(MaterialList materialList);

    /**
     * 根据 material_list_id 单个删除资料
     * 
     * @param id 资料ID
     * @return 是否成功
     */
    boolean deleteMaterialListById(Long id);
}
