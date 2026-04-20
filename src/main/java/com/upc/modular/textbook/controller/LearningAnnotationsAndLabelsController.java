package com.upc.modular.textbook.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.upc.common.SysDicTypeParam.IdParam;
import com.upc.common.exception.BusinessException;
import com.upc.common.responseparam.R;
import com.upc.common.utils.RestTemplateUtil;
import com.upc.modular.client.service.IServerStatusService;
import com.upc.modular.textbook.entity.LearningAnnotationsAndLabels;
import com.upc.modular.textbook.service.ILearningAnnotationsAndLabelsService;
import com.upc.modular.textbook.service.ITextbookService;
import com.upc.modular.user.service.IUserLoginService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * 前端控制器
 * </p>
 *
 * @author la
 * @since 2025-08-27
 */
@RestController
@RequestMapping("/learning-annotations-and-labels-client")
@Api(tags = "学习批注和标注")
public class LearningAnnotationsAndLabelsController {

    @Autowired
    private ILearningAnnotationsAndLabelsService learningAnnotationsAndLabelsService;

    @Autowired
    private ITextbookService textbookService;

    @Autowired
    private IServerStatusService serverStatusService;

    @Autowired
    private IUserLoginService userLoginService;

    @ApiOperation(value = "删除学习标注和批注")
    @PostMapping("/batchDetele")
    public R<Boolean> batchDetele(@RequestBody IdParam idParam) {
        try {
            boolean result = learningAnnotationsAndLabelsService.batchDetele(idParam);
            // 如果返回false，说明是标记删除而不是实际删除
            if (!result) {
                return R.commonReturn(200, "已做删除标记，但尚未同步到服务端", true);
            }
            return R.ok(result);
        } catch (BusinessException e) {
            // 当服务器离线或出现其他异常时，仍然在客户端标记删除
            if (e.getCommonError().getErrCode() == 50004) { // SERVER_OFFLINE
                return R.commonReturn(200, "已做删除标记，请稍后同步", true);
            }
            return R.commonReturn(e.getCommonError().getErrCode(), e.getMessage(), false);
        } catch (Exception e) {
            // 其他异常情况也标记客户端删除
            return R.commonReturn(200, "已做删除标记，请稍后同步", true);
        }
    }

    @ApiOperation(value = "根据clientUuid删除学习批注和标注（统一删除接口，支持未下载教材的情况）")
    @PostMapping("/batchDeleteByClientUuid")
    public R<Boolean> batchDeleteByClientUuid(@RequestBody Map<String, List<String>> requestBody) {
        try {
            List<String> uuidList = requestBody.get("uuidList");
            if (uuidList == null || uuidList.isEmpty()) {
                return R.commonReturn(400, "UUID列表不能为空", false);
            }

            // 1. 调用服务端按UUID删除
            Map<String, Object> serverRequest = new HashMap<>();
            serverRequest.put("uuidList", uuidList);
            Boolean serverResult = RestTemplateUtil.postForObject(
                    "/learning-annotations-and-labels/batchDeleteByUuid",
                    null,
                    serverRequest,
                    new ParameterizedTypeReference<R<Boolean>>() {
                    });

            // 2. 如果本地有对应数据，也删除
            learningAnnotationsAndLabelsService.remove(
                    new LambdaQueryWrapper<LearningAnnotationsAndLabels>()
                            .in(LearningAnnotationsAndLabels::getClientUuid, uuidList));

            return R.ok(serverResult != null ? serverResult : true);
        } catch (Exception e) {
            // 服务端删除失败时，尝试本地标记删除
            try {
                List<String> uuidList = requestBody.get("uuidList");
                if (uuidList != null && !uuidList.isEmpty()) {
                    learningAnnotationsAndLabelsService.lambdaUpdate()
                            .in(LearningAnnotationsAndLabels::getClientUuid, uuidList)
                            .set(LearningAnnotationsAndLabels::getIsDelete, 1)
                            .set(LearningAnnotationsAndLabels::getSyncStatus, 0)
                            .update();
                }
            } catch (Exception ignored) {
            }
            return R.commonReturn(200, "已做删除标记，请稍后同步", true);
        }
    }

    @ApiOperation(value = "新增或修改学习标注和批注")
    @PostMapping("/saveOrUpdateLabels")
    public R<Boolean> saveOrUpdateLabels(@RequestBody LearningAnnotationsAndLabels param) {
        try {
            boolean result = learningAnnotationsAndLabelsService.saveOrUpdateLabels(param);
            // 检查学习笔记的同步状态来决定返回的消息
            if (param.getSyncStatus() != null && param.getSyncStatus() == 0) {
                return R.commonReturn(200, "已保存到客户端，但尚未同步到服务端", result);
            } else {
                return R.ok(result);
            }
        } catch (BusinessException e) {
            return R.commonReturn(e.getCommonError().getErrCode(), e.getMessage(), false);
        } catch (Exception e) {
            return R.commonReturn(500, "操作失败: " + e.getMessage(), false);
        }
    }

    @ApiOperation(value = "查询批注和标注")
    @PostMapping("/selectLabels")
    public R<List<LearningAnnotationsAndLabels>> selectLabels(@RequestParam("textbokkId") Long textbookId) {
        try {
            // 检查本地是否有这本书
            Long userId = userLoginService.getUserId();
            if (userId != null && textbookService.findTextbookIfOwnedBy(textbookId, userId) != null) {
                // 本地有这本书，从本地获取数据
                return R.ok(learningAnnotationsAndLabelsService.selectLabels(textbookId));
            } else if (serverStatusService.isServerOnline()) {
                // 本地没有这本书，但服务端在线，从服务端获取数据
                Map<String, Object> params = new HashMap<>();
                params.put("textbokkId", textbookId);
                List<LearningAnnotationsAndLabels> result = RestTemplateUtil.postForObject(
                        "/learning-annotations-and-labels/selectLabels",
                        params,
                        null,
                        new ParameterizedTypeReference<R<List<LearningAnnotationsAndLabels>>>() {
                        });
                return R.ok(result);
            } else {
                // 本地没有这本书，服务端也不在线，返回空列表
                return R.ok(new ArrayList<>());
            }
        } catch (BusinessException e) {
            return R.commonReturn(e.getCommonError().getErrCode(), e.getMessage(), null);
        } catch (Exception e) {
            return R.commonReturn(500, "操作失败: " + e.getMessage(), null);
        }
    }

}