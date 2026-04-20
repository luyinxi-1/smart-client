package com.upc.modular.materials.controller.param.vo;

import lombok.Data;
import java.util.List;

@Data
public class CombinedMaterialsReturnVO {

    /**
     * 应用素材（包含章节信息）
     */
    private List<ApplicationMaterialsVO> applicationMaterials;

    /**
     * 教学素材（包含章节信息）
     */
    private List<TeachingMaterialsReturnVo> teachingMaterials;

}
