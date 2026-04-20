package com.upc.modular.textbook.controller;

import com.upc.common.exception.BusinessErrorEnum;
import com.upc.common.exception.BusinessException;
import com.upc.common.responseparam.R;
import com.upc.modular.textbook.param.PushMaterialInsertAndUpdateParam;
import com.upc.modular.textbook.service.IMaterialPushService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * <p>
 *  前端控制器
 * </p>
 *
 * @author MJ
 * @since 2025-10-28
 */
@RestController
@RequestMapping("/material-push-client")
@Api(tags = "资料推送")
public class MaterialPushController {
    @Autowired
    private IMaterialPushService iMaterialPushService;

    @ApiOperation(value = "查询推送资料")
    @PostMapping("/getPushMaterialById")
    public R getPushMaterialById(@RequestParam Long id) {
        if (id == null || id == 0L) {
            throw new BusinessException(BusinessErrorEnum.PARAMETER_VALIDATION_ERROR);
        }
        PushMaterialInsertAndUpdateParam pushMaterial = iMaterialPushService.getMaterialById(id);
        return R.commonReturn(200, "查询成功",pushMaterial);
    }



}
