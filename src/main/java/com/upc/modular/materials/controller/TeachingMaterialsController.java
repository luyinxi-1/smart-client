package com.upc.modular.materials.controller;


import com.upc.common.responseparam.R;
import com.upc.modular.materials.controller.param.vo.TeachingMaterialsReturnVo;
import com.upc.modular.materials.service.ITeachingMaterialsService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * <p>
 *  前端控制器
 * </p>
 *
 * @author xxx
 * @since 2025-11-30
 */
@Api(tags = "教学素材管理")
@RestController
@RequestMapping("/teaching-materials-client")
public class TeachingMaterialsController {
    @Autowired
    private ITeachingMaterialsService teachingMaterialsService;
    @ApiOperation(value = "查看教学素材(学生查看时用到textbookId)")
    @GetMapping("/get-teaching-materials")
    public R<TeachingMaterialsReturnVo> get(@RequestParam Long id, @RequestParam Long textbookId) {
        TeachingMaterialsReturnVo teachingMaterials = teachingMaterialsService.getTeachingMaterials(id, textbookId);
        return R.ok(teachingMaterials);
    }

}
