package com.upc.modular.datastatistics.controller;


import com.upc.common.responseparam.R;
import com.upc.modular.datastatistics.controller.param.*;
import com.upc.modular.datastatistics.entity.StudentStatisticsData;
import com.upc.modular.datastatistics.service.IStudentDataStatistics;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Api(tags = "学生数据统计")
@RestController
@RequestMapping("/count-client")
public class StudentDataStatisticsController {

    @Autowired
    private IStudentDataStatistics iStudentDataStatistics;

    @ApiOperation("统计指定教材的阅读情况")
    @GetMapping("/textbook-situation")
    public R<StudentTextbookSituationReturnParam> countStudentTextbookSituation(
            @RequestParam Long textbookId
    ){
        return R.ok(iStudentDataStatistics.countStudentTextbookSituation(textbookId));
    }



}