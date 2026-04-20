package com.upc.modular.textbook.controller;

import com.upc.common.responseparam.PageBaseReturnParam;
import com.upc.common.responseparam.R;
import com.upc.common.exception.BusinessErrorEnum;
import com.upc.common.exception.BusinessException;
import com.upc.modular.textbook.entity.MaterialList;
import com.upc.modular.textbook.param.MaterialListPageSearchParam;
import com.upc.modular.textbook.service.IMaterialListService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/material-list-client")
@Api(tags = "教学资料")
public class MaterialListController {
    @Autowired
    private IMaterialListService iMaterialListService;

    /**
     * 根据教材ID分页查询资料列表
     * 注意：material_push_id 字段现在直接存储教材ID
     */
    @ApiOperation(value = "根据教材ID分页查询教学资料")
    @PostMapping("/page")
    public R<PageBaseReturnParam<MaterialList>> getMateriaPagetByTextbookId(
            @RequestBody MaterialListPageSearchParam param) {
        if (param.getTextbookId() == null || param.getTextbookId() == 0L) {
            throw new BusinessException(BusinessErrorEnum.PARAMETER_VALIDATION_ERROR);
        }
        return R.page(iMaterialListService.getMaterialPageByTextbookId(param));
    }

    /**
     * 根据教材ID单个新增资料
     * 注意：请求体中的 materialPushId 字段存储教材ID
     */
    @ApiOperation(value = "根据教材ID单个新增教学资料")
    @PostMapping("/insert")
    public R insertMaterialList(@RequestBody MaterialList materialList) {
        if (materialList.getMaterialPushId() == null || materialList.getMaterialPushId() == 0L) {
            throw new BusinessException(BusinessErrorEnum.PARAMETER_VALIDATION_ERROR, "教材ID不能为空");
        }
        if (iMaterialListService.insertMaterialList(materialList)) {
            return R.ok();
        } else {
            return R.fail();
        }
    }

    /**
     * 根据 material_list_id 单个删除资料
     */
    @ApiOperation(value = "根据ID删除教学资料")
    @DeleteMapping("/delete/{id}")
    public R deleteMaterialListById(@PathVariable Long id) {
        if (id == null || id == 0L) {
            throw new BusinessException(BusinessErrorEnum.PARAMETER_VALIDATION_ERROR, "ID不能为空");
        }
        if (iMaterialListService.deleteMaterialListById(id)) {
            return R.ok();
        } else {
            return R.fail();
        }
    }
}
