package com.upc.modular.materials.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.upc.modular.materials.entity.ApplicationMaterialsTextbookMapping;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * <p>
 * 应用素材与教材关联Mapper接口
 * </p>
 *
 * @author system
 * @since 2025-10-31
 */
@Mapper
public interface ApplicationMaterialsTextbookMappingMapper extends BaseMapper<ApplicationMaterialsTextbookMapping> {

}

