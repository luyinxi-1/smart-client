package com.upc.modular.textbook.mapper;

import com.upc.modular.textbook.entity.IdTextbook;
import com.upc.modular.textbook.entity.Textbook;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.upc.modular.textbook.param.TextbookPageReturnParam;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * <p>
 *  Mapper 接口
 * </p>
 *
 * @author la
 * @since 2025-08-27
 */
@Mapper
public interface TextbookMapper extends BaseMapper<IdTextbook> {
    // --- 新增这个方法 ---
    /**
     * 根据教材ID和用户ID查询教材信息。
     * 这个方法确保了只有当教材ID存在且user_id匹配时，才会返回结果。
     * @param textbook_id 教材ID (对应数据库的 textbook_id 字段)
     * @param userId 用户ID (对应数据库的 user_id 字段)
     * @return 如果匹配，返回 Textbook 对象；否则返回 null
     */
    @Select("SELECT * FROM textbook WHERE textbook_id = #{textbookId} AND user_id = #{userId}")
    Textbook selectByIdAndUserId(@Param("textbookId") Long textbookId, @Param("userId") Long userId);

    /**
     * 查询单本教材详情
     *
     * @param textbookId     教材ID
     * @param currentUserId  当前登录用户ID (新增参数)
     * @return 教材详情
     */
    TextbookPageReturnParam getOneTextbookDetails(
            @Param("textbookId") Long textbookId,
            @Param("currentUserId") Long currentUserId// <-- 新增参数
    );

    List<IdTextbook> selectByTextbookIds(@Param("ids") List<Long> ids);
}