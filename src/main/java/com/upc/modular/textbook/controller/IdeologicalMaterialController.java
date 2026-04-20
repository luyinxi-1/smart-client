package com.upc.modular.textbook.controller;

import com.upc.common.responseparam.R;
import com.upc.modular.textbook.entity.IdeologicalMaterial;
import com.upc.modular.textbook.service.IIdeologicalMaterialService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 教学思政 前端控制器（客户端本地查询）
 *
 * @author byh
 * @since 2025-07-08
 */
@RestController
@RequestMapping("/ideological-material-client")
@Api(tags = "教学思政（本地）")
public class IdeologicalMaterialController {

    @Autowired
    private IIdeologicalMaterialService ideologicalMaterialService;

    @ApiOperation(value = "按条件查询教学思政（本地）")
    @PostMapping("/getIdeologicalMaterialByConditions")
    public R<List<IdeologicalMaterial>> getIdeologicalMaterialByConditions(
            @RequestParam(required = false) Long textbookId,
            @RequestParam(required = false) Long textbookCatalogId,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String type) {

        List<IdeologicalMaterial> list = ideologicalMaterialService.getIdeologicalMaterialByConditions(
                textbookId, textbookCatalogId, name, type);
        return R.ok(list);
    }

    @ApiOperation(value = "根据ID查询教学思政详情（本地）")
    @GetMapping("/getById")
    public R<IdeologicalMaterial> getById(@RequestParam Long id) {
        IdeologicalMaterial material = ideologicalMaterialService.getById(id);
        return R.ok(material);
    }

}
