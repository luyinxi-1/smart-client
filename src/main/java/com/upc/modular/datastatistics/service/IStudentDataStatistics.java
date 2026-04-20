package com.upc.modular.datastatistics.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.upc.modular.datastatistics.controller.param.StudentTextbookSituationReturnParam;
import com.upc.modular.datastatistics.entity.StudentStatisticsData;

import java.util.List;

public interface IStudentDataStatistics extends IService<StudentStatisticsData> {
  
    StudentTextbookSituationReturnParam countStudentTextbookSituation(Long textbookId);

}
