package com.upc.modular.materials.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.upc.common.responseparam.PageBaseReturnParam;
import com.upc.common.responseparam.R;
import com.upc.modular.materials.controller.param.dto.MaterialsTextbookMappingPageSearchParam;
import com.upc.modular.materials.controller.param.vo.MaterialsTextbookMappingReturnParam;
import com.upc.modular.materials.service.IMaterialsTextbookMappingService;
import com.upc.modular.materials.controller.param.vo.CombinedMaterialsReturnVO;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/**
 * <p>
 * 前端控制器
 * </p>
 *
 * @author xxx
 * @since 2025-11-30
 */
@Api(tags = "教材素材绑定管理")
@RestController
@RequestMapping("/materials-textbook-mapping-client")
public class MaterialsTextbookMappingController {
    @Autowired
    private IMaterialsTextbookMappingService materialsTextbookMappingService;

    @ApiOperation(value = "教材素材绑定分页查询")
    @PostMapping("/getPage")
    public R<PageBaseReturnParam<MaterialsTextbookMappingReturnParam>> getPage(
            @RequestBody MaterialsTextbookMappingPageSearchParam param) {
        Page<MaterialsTextbookMappingReturnParam> page = materialsTextbookMappingService.getPage(param);
        PageBaseReturnParam<MaterialsTextbookMappingReturnParam> result = PageBaseReturnParam.ok(page);
        return R.page(result);
    }

    @ApiOperation(value = "获取教材下的合并素材（应用素材+教学素材）")
    @GetMapping("/getCombinedMaterialsByTextbookId")
    public R<CombinedMaterialsReturnVO> getCombinedMaterialsByTextbookId(
            @RequestParam("textbookId") Long textbookId,
            @RequestParam(value = "chapterId", required = false) Long chapterId) {
        CombinedMaterialsReturnVO result = materialsTextbookMappingService.getCombinedMaterialsByTextbookId(textbookId,
                chapterId);
        return R.ok(result);
    }
}
