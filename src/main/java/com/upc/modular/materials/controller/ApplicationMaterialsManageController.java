package com.upc.modular.materials.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.upc.common.responseparam.PageBaseReturnParam;
import com.upc.common.responseparam.R;
import com.upc.modular.materials.controller.param.vo.ApplicationMaterialsVO;
import com.upc.modular.materials.service.IApplicationMaterialsService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * <p>
 * 应用素材管理控制器
 * </p>
 *
 * @author system
 * @since 2025-10-29
 */
@RestController
@RequestMapping("/application-materials-manage-client")
@Api(tags = "应用素材管理")
public class ApplicationMaterialsManageController {

    @Autowired
    private IApplicationMaterialsService applicationMaterialsService;

    @ApiOperation("查询单个应用素材详情")
    @PostMapping("/{id}")
    public R<ApplicationMaterialsVO> getApplicationMaterialsDetail(
            @ApiParam("应用素材ID") @PathVariable Long id,
            @ApiParam("是否包含关联的教学素材") @RequestParam(defaultValue = "true") boolean includeTeachingMaterials) {
        ApplicationMaterialsVO result = applicationMaterialsService.getApplicationMaterialsById(id, includeTeachingMaterials);
        return R.ok(result);
    }
}
