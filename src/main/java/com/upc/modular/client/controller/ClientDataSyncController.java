package com.upc.modular.client.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.upc.common.responseparam.R;
import com.upc.common.utils.RestTemplateUtil;
import com.upc.common.utils.SessionInfo;
import com.upc.common.utils.UserUtils;
import com.upc.modular.client.service.IServerStatusService;
import com.upc.modular.textbook.entity.*;
import com.upc.modular.textbook.param.BatchSyncConfirmationDto;
import com.upc.modular.textbook.param.BatchSyncRequestDto;
import com.upc.modular.textbook.service.ILearningAnnotationsAndLabelsService;
import com.upc.modular.textbook.service.ILearningLogService;
import com.upc.modular.textbook.service.ILearningNotesService;
import com.upc.modular.textbook.service.ITextbookService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Api(tags = "客户端数据同步接口")
@RestController
@RequestMapping("/clientDataSync")
public class ClientDataSyncController {

    @Autowired
    private IServerStatusService serverStatusService;
    @Autowired
    private ILearningNotesService localLearningNotesService; // 操作本地数据库
    @Autowired
    private ILearningLogService localLearningLogService;
    @Autowired
    private ILearningAnnotationsAndLabelsService localLearningAnnotationsAndLabelsService;
    @Autowired
    private ITextbookService localTextbookService;

    @PostMapping("/fetchNewDataFromServer")
    @ApiOperation("从服务端同步当前用户所有本地书籍的新数据")
    public R<String> fetchNewDataFromServer() {
        try {
            if (!serverStatusService.isServerOnline())
                return R.fail("服务端不在线");

            // 获取当前登录用户的信息
            SessionInfo sessionInfo = UserUtils.get();
            // 获取用户ID
            Long currentUserId = sessionInfo.getId();
            if (currentUserId == null)
                return R.fail("无法获取当前用户信息，请先登录");

            List<Long> localTextbookIds = getLocalTextbookIdsForUser(currentUserId);
            if (localTextbookIds.isEmpty())
                return R.ok("本地没有书籍，无需同步。");

            log.info("开始为用户[ID:{}]批量同步其本地的 {} 本书籍的数据...", currentUserId, localTextbookIds.size());

            BatchSyncRequestDto requestDto = new BatchSyncRequestDto();
            requestDto.setUserId(currentUserId);
            requestDto.setTextbookIds(localTextbookIds);

            // 批量同步所有数据类型
            int notesCount = syncNotesBatch(requestDto);
            int logsCount = syncLogsBatch(requestDto);
            int annotationsCount = syncAnnotationsBatch(requestDto);

            String successMessage = String.format("批量同步完成：同步学习笔记 %d 条，学习日志 %d 条，学习批注和标注 %d 条。",
                    notesCount, logsCount, annotationsCount);
            log.info(successMessage);
            return R.ok(successMessage);

        } catch (Exception e) {
            //log.error("批量同步数据时发生未知错误", e);
            return R.fail("数据同步失败: " + e.getMessage());
        }
    }

    private int syncNotesBatch(BatchSyncRequestDto requestDto) {
        try {
            // 1. 一次性获取所有相关书籍的新笔记
            List<LearningNotes> newNotes = RestTemplateUtil.postForObject("/learning-notes/getNewNotesBatch",
                    requestDto, new ParameterizedTypeReference<R<List<LearningNotes>>>() {
                    });
            if (newNotes == null || newNotes.isEmpty())
                return 0;
            //log.info("获取到 {} 条新的学习笔记", newNotes.size());

            List<Long> serverIds = newNotes.stream()
                    .map(LearningNotes::getId)
                    .collect(Collectors.toList());
            // 2. 保存到本地
            for (LearningNotes note : newNotes) {
                // 关键修改：根据 clientUuid 查找本地是否存在
                LearningNotes localNote = localLearningNotesService.getNoteByClientUuid(note.getClientUuid());
                if (localNote != null) {
                    // 如果本地已存在，复用本地ID以执行更新
                    note.setId(localNote.getId());
                } else {
                    // 如果是真正的新数据，清空ID让数据库自动生成（避免使用服务端ID导致主键冲突）
                    note.setId(null);
                }

                note.setSyncStatus(1);
                note.setIsDelete(0);
                localLearningNotesService.saveOrUpdate(note);
            }

            // 3. 一次性确认所有已同步的笔记
            BatchSyncConfirmationDto confirmDto = new BatchSyncConfirmationDto();
            confirmDto.setUserId(requestDto.getUserId());
            confirmDto.setTextbookIds(requestDto.getTextbookIds());
            // 使用服务端 ID确认同步，服务端同步状态变为1
            confirmDto.setSyncedIds(serverIds);
            //confirmDto.setSyncedIds(newNotes.stream().map(LearningNotes::getId).collect(Collectors.toList()));
            RestTemplateUtil.postForObject("/learning-notes/confirmNotesSyncBatch", confirmDto,
                    new ParameterizedTypeReference<R<Void>>() {
                    });

            return newNotes.size();
        } catch (Exception e) {
            log.error("批量同步学习笔记失败", e);
            return 0;
        }
    }

    // syncLogsBatch 和 syncAnnotationsBatch 方法与 syncNotesBatch 结构完全相同，只是实体和URL不同
    private int syncLogsBatch(BatchSyncRequestDto requestDto) {
        try {
            List<LearningLog> newLogs = RestTemplateUtil.postForObject("/learning-log/getNewLogsBatch", requestDto,
                    new ParameterizedTypeReference<R<List<LearningLog>>>() {
                    });
            if (newLogs == null || newLogs.isEmpty())
                return 0;
            //log.info("获取到 {} 条新的学习日志", newLogs.size());

            List<Long> serverIds = newLogs.stream()
                    .map(LearningLog::getId)
                    .collect(Collectors.toList());
            for (LearningLog log : newLogs) {
                // 关键修改：根据 clientUuid 查找本地是否存在
                LearningLog localLog = localLearningLogService.getOne(
                        new LambdaQueryWrapper<LearningLog>()
                                .eq(LearningLog::getClientUuid, log.getClientUuid())
                                .last("LIMIT 1"));

                if (localLog != null) {
                    log.setId(localLog.getId());
                } else {
                    log.setId(null);
                }

                log.setSyncStatus(1);
                log.setIsDelete(0);
                localLearningLogService.saveOrUpdate(log);
            }

            BatchSyncConfirmationDto confirmDto = new BatchSyncConfirmationDto();
            confirmDto.setUserId(requestDto.getUserId());
            confirmDto.setTextbookIds(requestDto.getTextbookIds());
            // 使用服务端 ID确认同步，服务端同步状态变为1
            confirmDto.setSyncedIds(serverIds);
            //confirmDto.setSyncedIds(newLogs.stream().map(LearningLog::getId).collect(Collectors.toList()));
            RestTemplateUtil.postForObject("/learning-log/confirmLogsSyncBatch", confirmDto,
                    new ParameterizedTypeReference<R<Void>>() {
                    });

            return newLogs.size();
        } catch (Exception e) {
            //log.error("批量同步学习日志失败", e);
            return 0;
        }
    }

    private int syncAnnotationsBatch(BatchSyncRequestDto requestDto) {
        try {
            List<LearningAnnotationsAndLabels> newAnnotations = RestTemplateUtil.postForObject(
                    "/learning-annotations-and-labels/getNewAnnotationsBatch", requestDto,
                    new ParameterizedTypeReference<R<List<LearningAnnotationsAndLabels>>>() {
                    });
            if (newAnnotations == null || newAnnotations.isEmpty())
                return 0;
           // log.info("获取到 {} 条新的学习批注和标注", newAnnotations.size());

            List<Long> serverIds = newAnnotations.stream()
                    .map(LearningAnnotationsAndLabels::getId)
                    .collect(Collectors.toList());
            for (LearningAnnotationsAndLabels annotation : newAnnotations) {
                // 关键修改：根据 clientUuid 查找本地是否存在
                LearningAnnotationsAndLabels localAnnotation = localLearningAnnotationsAndLabelsService.getOne(
                        new LambdaQueryWrapper<LearningAnnotationsAndLabels>()
                                .eq(LearningAnnotationsAndLabels::getClientUuid, annotation.getClientUuid())
                                .last("LIMIT 1"));

                if (localAnnotation != null) {
                    annotation.setId(localAnnotation.getId());
                } else {
                    annotation.setId(null);
                }

                annotation.setSyncStatus(1);
                annotation.setIsDelete(0);
                localLearningAnnotationsAndLabelsService.saveOrUpdate(annotation);
            }

            BatchSyncConfirmationDto confirmDto = new BatchSyncConfirmationDto();
            confirmDto.setUserId(requestDto.getUserId());
            confirmDto.setTextbookIds(requestDto.getTextbookIds());
            // 使用服务端 ID确认同步，服务端同步状态变为1
            confirmDto.setSyncedIds(serverIds);
            //confirmDto.setSyncedIds(newAnnotations.stream().map(LearningAnnotationsAndLabels::getId).collect(Collectors.toList()));
            RestTemplateUtil.postForObject("/learning-annotations-and-labels/confirmAnnotationsSyncBatch", confirmDto,
                    new ParameterizedTypeReference<R<Void>>() {
                    });

            return newAnnotations.size();
        } catch (Exception e) {
            //log.error("批量同步学习批注和标注失败", e);
            return 0;
        }
    }

    private List<Long> getLocalTextbookIdsForUser(Long userId) {
        return localTextbookService.lambdaQuery()
                .select(IdTextbook::getTextbookid)
                .eq(IdTextbook::getUserid, userId)
                .list()
                .stream()
                .map(IdTextbook::getTextbookid)
                .collect(Collectors.toList());
    }
}
