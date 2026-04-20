package com.upc.modular.client.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.upc.common.responseparam.R;
import com.upc.modular.client.service.IServerStatusService;
import com.upc.modular.textbook.entity.LearningAnnotationsAndLabels;
import com.upc.modular.textbook.entity.LearningLog;
import com.upc.modular.textbook.entity.LearningNotes;
import com.upc.modular.textbook.service.ILearningAnnotationsAndLabelsService;
import com.upc.modular.textbook.service.ILearningLogService;
import com.upc.modular.textbook.service.ILearningNotesService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

/**
 * <p>
 * 数据同步状态控制器
 * </p>
 *
 * @author lingma
 * @since 2025-10-23
 */
@RestController
@RequestMapping("/sync-status")
@Api(tags = "数据同步状态")
public class SyncStatusController {

    @Autowired
    private ILearningNotesService learningNotesService;

    @Autowired
    private ILearningLogService learningLogService;

    @Autowired
    private ILearningAnnotationsAndLabelsService learningAnnotationsAndLabelsService;

    @Autowired
    private IServerStatusService serverStatusService;

    @ApiOperation(value = "检查是否存在未同步的数据")
    @GetMapping("/checkUnsyncedData")
    public R<List<String>> checkUnsyncedData() {
        List<String> unsyncedDataTypes = new ArrayList<>();

        // 检查学习笔记是否有未同步的数据
        QueryWrapper<LearningNotes> notesQueryWrapper = new QueryWrapper<>();
        notesQueryWrapper.eq("sync_status", 0);
        if (learningNotesService.count(notesQueryWrapper) > 0) {
            unsyncedDataTypes.add("存在学习笔记未同步");
        }

        // 检查学习日志是否有未同步的数据
        QueryWrapper<LearningLog> logQueryWrapper = new QueryWrapper<>();
        logQueryWrapper.eq("sync_status", 0);
        if (learningLogService.count(logQueryWrapper) > 0) {
            unsyncedDataTypes.add("存在学习日志未同步");
        }

        // 检查学习批注是否有未同步的数据
        QueryWrapper<LearningAnnotationsAndLabels> annotationsQueryWrapper = new QueryWrapper<>();
        annotationsQueryWrapper.eq("sync_status", 0);
        if (learningAnnotationsAndLabelsService.count(annotationsQueryWrapper) > 0) {
            unsyncedDataTypes.add("存在学习批注未同步");
        }

        return R.ok(unsyncedDataTypes);
    }

    @ApiOperation(value = "检查服务端是否在线")
    @GetMapping("/checkServerStatus")
    public R<Boolean> checkServerStatus() {
        boolean isOnline = serverStatusService.isServerOnline();
        return R.ok(isOnline);
    }
}