package com.upc.modular.datastatistics.service.impl;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.upc.common.utils.UserUtils;
import com.upc.modular.datastatistics.controller.param.StudentTextbookSituationReturnParam;
import com.upc.modular.datastatistics.entity.StudentStatisticsData;
import com.upc.modular.datastatistics.mapper.StudentDataStatisticsMapper;
import com.upc.modular.datastatistics.service.IStudentDataStatistics;
import com.upc.modular.textbook.entity.LearningLog;
import com.upc.modular.textbook.entity.Textbook;
import com.upc.modular.textbook.param.TextbookTree;
import com.upc.modular.textbook.service.ITextbookCatalogService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class StudentDataStatisticsImpl extends ServiceImpl<StudentDataStatisticsMapper,StudentStatisticsData> implements IStudentDataStatistics {
    // 完成度阈值（完成阅读）
    private static final long COMPLETION_THRESHOLD = 70L;
    @Autowired
    private StudentDataStatisticsMapper studentDataStatisticsMapper;



    @Override
    public StudentTextbookSituationReturnParam countStudentTextbookSituation(Long textbookId) {
        Long userId = UserUtils.get().getId();
        StudentTextbookSituationReturnParam returnParam = new StudentTextbookSituationReturnParam();
        returnParam.setStudyCount(studentDataStatisticsMapper.countStudySessionsByTextbook(userId, textbookId));

        //统计最后阅读的目录id
        returnParam.setLastReadingCatalogueId(studentDataStatisticsMapper.findLastReadingCatalogueId(userId, textbookId));

        //阅读过的目录id列表
        returnParam.setReadingCatalogueIdList(studentDataStatisticsMapper.findCatalogueIdList(userId,textbookId));

        // 计算该教材的阅读总时长（分钟）
        returnParam.setReadingDurationMinutes(calculateReadingDurationMinutesByTextbook(userId, textbookId));

        return returnParam;
    }
    private Long calculateReadingDurationMinutesByTextbook(Long userId, Long textbookId) {
        final long MIN_DIFF_SECONDS = 55;
        final long MAX_DIFF_SECONDS = 65;
        List<LearningLog> logs = studentDataStatisticsMapper.findAddDatetime(userId);
        if (logs == null) {
            return 0L;
        }
        // 仅保留该教材的日志，并确保按时间升序
        List<LearningLog> textbookLogs = logs.stream()
                .filter(l -> Objects.equals(l.getTextbookId(), textbookId))
                .sorted(Comparator.comparing(LearningLog::getAddDatetime, Comparator.nullsLast(Comparator.naturalOrder())))
                .collect(Collectors.toList());
        if (textbookLogs.size() < 2) {
            return 0L;
        }
        long minutes = 0L;
        for (int i = 0; i < textbookLogs.size() - 1; i++) {
            LearningLog a = textbookLogs.get(i);
            LearningLog b = textbookLogs.get(i + 1);
            LocalDateTime t1 = a.getAddDatetime();
            LocalDateTime t2 = b.getAddDatetime();
            if (t1 == null || t2 == null) {
                continue;
            }
            long seconds = Duration.between(t1, t2).getSeconds();
            if (seconds >= MIN_DIFF_SECONDS && seconds <= MAX_DIFF_SECONDS) {
                minutes += 1;
            }
        }
        return minutes;
    }


}
