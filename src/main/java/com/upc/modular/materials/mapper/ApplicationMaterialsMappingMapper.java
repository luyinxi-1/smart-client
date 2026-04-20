package com.upc.modular.materials.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.upc.modular.materials.controller.param.vo.ApplicationMaterialsDetailVO;
import com.upc.modular.materials.entity.ApplicationMaterialsMapping;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 * 应用素材与教学素材关联Mapper接口
 * </p>
 *
 * @author system
 * @since 2025-10-29
 */
@Mapper
public interface ApplicationMaterialsMappingMapper extends BaseMapper<ApplicationMaterialsMapping> {

    /**
     * 获取应用素材关联的教学素材详情列表
     *
     * @param applicationMaterialId 应用素材ID
     * @return 教学素材详情列表
     */
    List<ApplicationMaterialsDetailVO> getTeachingMaterialsByApplicationId(@Param("applicationMaterialId") Long applicationMaterialId);
}
