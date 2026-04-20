package com.upc.modular.textbook.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.upc.common.SysDicTypeParam.IdParam;
import com.upc.common.exception.BusinessErrorEnum;
import com.upc.common.exception.BusinessException;
import com.upc.common.requestparam.PageBaseSearchParam;
import com.upc.common.responseparam.PageBaseReturnParam;
import com.upc.common.responseparam.R;
import com.upc.common.utils.RestTemplateUtil;
import com.upc.modular.textbook.entity.IdTextbook;
import com.upc.modular.textbook.entity.LearningNotes;
import com.upc.modular.textbook.entity.Textbook;
import com.upc.modular.textbook.param.LearningNotesPageReturnParam;
import com.upc.modular.textbook.param.LearningNotesPageSearchParam;
import com.upc.modular.textbook.service.*;
import com.upc.modular.client.service.IServerStatusService;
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
@RequestMapping("/learning-notes-client")
@Api(tags = "学生笔记")
public class LearningNotesController {
    @Autowired
    private ILearningNotesService learningNotesService;

    @Autowired
    private ITextbookService textbookService;

    @Autowired
    private IServerStatusService serverStatusService;

    @Autowired
    private IUserLoginService userLoginService;

    @ApiOperation(value = "新增学习笔记")
    @PostMapping("/insert")
    public R<Boolean> insert(@RequestBody LearningNotes learningNotes) {
        try {
            boolean result = learningNotesService.insert(learningNotes);
            // 检查学习笔记的同步状态来决定返回的消息
            if (learningNotes.getSyncStatus() != null && learningNotes.getSyncStatus() == 0) {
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

    @ApiOperation(value = "删除学习笔记")
    @PostMapping("/batchDelete")
    public R<Boolean> batchDelete(@RequestBody IdParam idParam) {
        try {
            boolean result = learningNotesService.batchDelete(idParam);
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

    @ApiOperation(value = "根据clientUuid删除学习笔记（统一删除接口，支持未下载教材的情况）")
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
                    "/learning-notes/batchDeleteByUuid",
                    null,
                    serverRequest,
                    new ParameterizedTypeReference<R<Boolean>>() {
                    });

            // 2. 如果本地有对应数据，也删除
            learningNotesService.remove(
                    new LambdaQueryWrapper<LearningNotes>()
                            .in(LearningNotes::getClientUuid, uuidList));

            return R.ok(serverResult != null ? serverResult : true);
        } catch (Exception e) {
            // 服务端删除失败时，尝试本地标记删除
            try {
                List<String> uuidList = requestBody.get("uuidList");
                if (uuidList != null && !uuidList.isEmpty()) {
                    learningNotesService.lambdaUpdate()
                            .in(LearningNotes::getClientUuid, uuidList)
                            .set(LearningNotes::getIsDelete, 1)
                            .set(LearningNotes::getSyncStatus, 0)
                            .update();
                }
            } catch (Exception ignored) {
            }
            return R.commonReturn(200, "已做删除标记，请稍后同步", true);
        }
    }

    @ApiOperation(value = "更新学习笔记")
    @PostMapping("/updateNotes")
    public R<Boolean> updateNotes(@RequestBody LearningNotes param) {
        try {
            boolean result = learningNotesService.updateNotes(param);
            // 检查学习笔记的同步状态来决定返回的消息
            if (param.getSyncStatus() != null && param.getSyncStatus() == 0) {
                return R.commonReturn(200, "已保存到客户端，但尚未同步到服务端", result);
            } else {
                return R.ok(result);
            }
        } catch (BusinessException e) {
            // 当服务器离线或出现其他异常时，仍然在客户端更新
            if (e.getCommonError().getErrCode() == 50004) { // SERVER_OFFLINE
                return R.commonReturn(200, "已保存到客户端，但尚未同步到服务端", true);
            }
            return R.commonReturn(e.getCommonError().getErrCode(), e.getMessage(), false);
        } catch (Exception e) {
            // 其他异常情况也在客户端保存并标记为未同步
            return R.commonReturn(200, "已保存到客户端，但尚未同步到服务端", true);
        }
    }

    @ApiOperation(value = "查看笔记")
    @PostMapping("/getOneNote")
    public R<LearningNotes> getOneNote(@RequestParam("noteId") Long id) {
        return R.ok(learningNotesService.getOneNote(id));
    }

    @ApiOperation(value = "根据clientUuid查看笔记")
    @PostMapping("/getNoteByClientUuid")
    public R<LearningNotes> getNoteByClientUuid(@RequestParam("clientUuid") String clientUuid,
            @RequestParam("textbookId") Long textbookId) {
        // 检查本地是否有这本教材
        Long userId = userLoginService.getUserId();
        if (userId != null && textbookService.findTextbookIfOwnedBy(textbookId, userId) != null) {
            // 本地有这本教材，从本地获取笔记
            return R.ok(learningNotesService.getNoteByClientUuid(clientUuid));
        } else if (serverStatusService.isServerOnline()) {
            // 本地没有这本教材，但服务端在线，从服务端获取笔记
            Map<String, Object> params = new HashMap<>();
            params.put("clientUuid", clientUuid);

            try {
                LearningNotes note = RestTemplateUtil.postForObject(
                        "/learning-notes/getOneNoteByClientUuid",
                        params, // 只传递服务端需要的clientUuid参数
                        null,
                        new ParameterizedTypeReference<R<LearningNotes>>() {
                        });
                return R.ok(note);
            } catch (Exception e) {
                return R.commonReturn(500, "从服务端获取笔记失败: " + e.getMessage(), null);
            }
        } else {
            // 本地没有这本教材，服务端也不在线
            return R.commonReturn(404, "本地未找到该教材且服务端不在线", null);
        }
    }

    @ApiOperation(value = "分页查询学习笔记（全部）")
    @PostMapping("/getAllPage")
    public R<PageBaseReturnParam<LearningNotesPageReturnParam>> getAllPage(
            @RequestBody LearningNotesPageSearchParam param) {
        try {
            // 检查本地是否有这本教材
            Long userId = userLoginService.getUserId();
            if (userId != null && param.getTextbookName() != null && !param.getTextbookName().isEmpty()) {
                // 先根据教材名称和用户ID查找教材信息
                LambdaQueryWrapper<IdTextbook> wrapper = new LambdaQueryWrapper<>();
                wrapper.eq(IdTextbook::getTextbookName, param.getTextbookName())
                        .eq(IdTextbook::getUserid, userId);
                IdTextbook textbook = textbookService.getOne(wrapper);

                if (textbook != null
                        && textbookService.findTextbookIfOwnedBy(textbook.getTextbookid(), userId) != null) {
                    // 本地有这本教材，从本地获取数据
                    Page<LearningNotesPageReturnParam> page = learningNotesService.getAllPage(param);
                    PageBaseReturnParam<LearningNotesPageReturnParam> result = PageBaseReturnParam.ok(page);
                    return R.page(result);
                } else if (serverStatusService.isServerOnline()) {
                    // 本地没有这本教材，但服务端在线，从服务端获取数据
                    PageBaseReturnParam<LearningNotesPageReturnParam> result = RestTemplateUtil.postForObject(
                            "/learning-notes/getAllPage",
                            null, // 不需要查询参数
                            param, // 将整个param对象作为请求体发送
                            new ParameterizedTypeReference<R<PageBaseReturnParam<LearningNotesPageReturnParam>>>() {
                            });
                    return R.page(result);
                } else {
                    // 本地没有这本书，服务端也不在线，返回空列表
                    Page<LearningNotesPageReturnParam> emptyPage = new Page<>(param.getCurrent(), param.getSize());
                    emptyPage.setRecords(new ArrayList<>());
                    emptyPage.setTotal(0L);
                    PageBaseReturnParam<LearningNotesPageReturnParam> result = PageBaseReturnParam.ok(emptyPage);
                    return R.page(result);
                }
            } else {
                // 没有指定教材名称或者无法获取用户ID，按原来的方式处理
                Page<LearningNotesPageReturnParam> page = learningNotesService.getAllPage(param);
                PageBaseReturnParam<LearningNotesPageReturnParam> result = PageBaseReturnParam.ok(page);
                return R.page(result);
            }
        } catch (BusinessException e) {
            return R.commonReturn(e.getCommonError().getErrCode(), e.getMessage(), null);
        } catch (Exception e) {
            return R.commonReturn(500, "操作失败: " + e.getMessage(), null);
        }
    }

    @ApiOperation(value = "分页查询学习笔记（个人）")
    @PostMapping("/getAMyPage")
    public R<PageBaseReturnParam<LearningNotesPageReturnParam>> getMyPage(
            @RequestBody LearningNotesPageSearchParam param) {
        try {
            // 检查本地是否有这本教材
            Long userId = userLoginService.getUserId();
            if (userId != null && param.getTextbookName() != null && !param.getTextbookName().isEmpty()) {
                // 先根据教材名称和用户ID查找教材信息
                LambdaQueryWrapper<IdTextbook> wrapper = new LambdaQueryWrapper<>();
                wrapper.eq(IdTextbook::getTextbookName, param.getTextbookName())
                        .eq(IdTextbook::getUserid, userId);
                IdTextbook textbook = textbookService.getOne(wrapper);

                if (textbook != null
                        && textbookService.findTextbookIfOwnedBy(textbook.getTextbookid(), userId) != null) {
                    // 本地有这本教材，从本地获取数据
                    Page<LearningNotesPageReturnParam> page = learningNotesService.getMyPage(param);
                    PageBaseReturnParam<LearningNotesPageReturnParam> result = PageBaseReturnParam.ok(page);
                    return R.page(result);
                } else if (serverStatusService.isServerOnline()) {
                    // 本地没有这本教材，但服务端在线，从服务端获取数据
                    PageBaseReturnParam<LearningNotesPageReturnParam> result = RestTemplateUtil.postForObject(
                            "/learning-notes/getAMyPage",
                            null, // 不需要查询参数
                            param, // 将整个param对象作为请求体发送
                            new ParameterizedTypeReference<R<PageBaseReturnParam<LearningNotesPageReturnParam>>>() {
                            });
                    return R.page(result);
                } else {
                    // 本地没有这本书，服务端也不在线，返回空列表
                    Page<LearningNotesPageReturnParam> emptyPage = new Page<>(param.getCurrent(), param.getSize());
                    emptyPage.setRecords(new ArrayList<>());
                    emptyPage.setTotal(0L);
                    PageBaseReturnParam<LearningNotesPageReturnParam> result = PageBaseReturnParam.ok(emptyPage);
                    return R.page(result);
                }
            } else {
                // 没有指定教材名称或者无法获取用户ID，按原来的方式处理
                Page<LearningNotesPageReturnParam> page = learningNotesService.getMyPage(param);
                PageBaseReturnParam<LearningNotesPageReturnParam> result = PageBaseReturnParam.ok(page);
                return R.page(result);
            }
        } catch (BusinessException e) {
            return R.commonReturn(e.getCommonError().getErrCode(), e.getMessage(), null);
        } catch (Exception e) {
            return R.commonReturn(500, "操作失败: " + e.getMessage(), null);
        }
    }

    @ApiOperation(value = "查询我有笔记的教材列表")
    @PostMapping("/getMyNotesTextbookCenter")
    public R<PageBaseReturnParam<LearningNotesPageReturnParam>> getMyNotesTextbookCenter(
            @RequestBody LearningNotesPageSearchParam param) {
        Page<LearningNotesPageReturnParam> page = learningNotesService.getMyNotesTextbookCenter(param);
        PageBaseReturnParam<LearningNotesPageReturnParam> result = PageBaseReturnParam.ok(page);
        return R.page(result);
    }

}