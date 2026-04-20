package com.upc.modular.textbook.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.upc.common.SysDicTypeParam.IdParam;
import com.upc.common.exception.BusinessException;
import com.upc.common.responseparam.R;
import com.upc.common.utils.RestTemplateUtil;
import com.upc.modular.textbook.entity.LearningLog;
import com.upc.modular.textbook.service.ILearningLogService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * 前端控制器
 * </p>
 *
 * @author mjh
 * @since 2025-08-26
 */
@RestController
@RequestMapping("/learning-log-client")
@Api(tags = "学生阅读记录")
public class LearningLogController {
    @Autowired
    private ILearningLogService learningLogService;

    @ApiOperation(value = "新增学生阅读记录")
    @PostMapping("/inserLearningLog")
    public R<Boolean> inserLearningLog(@RequestBody LearningLog learningLog) {
        try {
            boolean result = learningLogService.insert(learningLog);
            // 检查学习笔记的同步状态来决定返回的消息
            if (learningLog.getSyncStatus() != null && learningLog.getSyncStatus() == 0) {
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

    @ApiOperation(value = "删除学生阅读记录")
    @PostMapping("/batchDelete")
    public R<Boolean> batchDelete(@RequestBody IdParam idParam) {
        try {
            boolean result = learningLogService.batchDelete(idParam);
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

    @ApiOperation(value = "根据clientUuid删除学习日志（统一删除接口，支持未下载教材的情况）")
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
                    "/learning-log/batchDeleteByUuid",
                    null,
                    serverRequest,
                    new ParameterizedTypeReference<R<Boolean>>() {
                    });

            // 2. 如果本地有对应数据，也删除
            learningLogService.remove(
                    new LambdaQueryWrapper<LearningLog>()
                            .in(LearningLog::getClientUuid, uuidList));

            return R.ok(serverResult != null ? serverResult : true);
        } catch (Exception e) {
            // 服务端删除失败时，尝试本地标记删除
            try {
                List<String> uuidList = requestBody.get("uuidList");
                if (uuidList != null && !uuidList.isEmpty()) {
                    learningLogService.lambdaUpdate()
                            .in(LearningLog::getClientUuid, uuidList)
                            .set(LearningLog::getIsDelete, 1)
                            .set(LearningLog::getSyncStatus, 0)
                            .update();
                }
            } catch (Exception ignored) {
            }
            return R.commonReturn(200, "已做删除标记，请稍后同步", true);
        }
    }

}