package com.upc.modular.datastatistics.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.upc.modular.datastatistics.entity.StudentStatisticsData;
import com.upc.modular.textbook.entity.LearningLog;
import com.upc.modular.textbook.entity.Textbook;
import org.apache.ibatis.annotations.MapKey;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface StudentDataStatisticsMapper  extends BaseMapper<StudentStatisticsData>{

    @Select("SELECT * FROM learning_log WHERE creator = #{userId} ORDER BY add_datetime ASC")
    List<LearningLog> findAddDatetime(
            @Param("userId") Long currentUserId);

    @Select("SELECT catalogue_id from learning_log where creator = #{userId} and textbook_id = #{textbookId} order by add_datetime desc limit 1")
    Long findLastReadingCatalogueId(Long userId, Long textbookId);

    @Select("SELECT catalogue_id FROM learning_log WHERE creator = #{userId} AND textbook_id = #{textbookId}")
    List<Long> findCatalogueIdList(Long userId, Long textbookId);

    Long countStudySessionsByTextbook(@Param("userId") Long userId, @Param("textbookId") Long textbookId);
}