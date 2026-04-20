package com.upc.modular.textbook.mapper;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.upc.modular.textbook.entity.IdTextbookCatalog;
import com.upc.modular.textbook.entity.TextbookCatalog;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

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
public interface TextbookCatalogMapper extends BaseMapper<TextbookCatalog> {
    int insertBatchWithUserId(@Param("list") List<IdTextbookCatalog> catalogList);

    int updateBatchById(@Param("list") List<IdTextbookCatalog> catalogList);

}
