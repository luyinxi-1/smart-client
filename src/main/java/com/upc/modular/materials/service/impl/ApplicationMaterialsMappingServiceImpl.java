package com.upc.modular.materials.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.upc.modular.materials.entity.ApplicationMaterialsMapping;
import com.upc.modular.materials.mapper.ApplicationMaterialsMappingMapper;
import com.upc.modular.materials.service.IApplicationMaterialsMappingService;
import org.springframework.stereotype.Service;

@Service
public class ApplicationMaterialsMappingServiceImpl
        extends ServiceImpl<ApplicationMaterialsMappingMapper, ApplicationMaterialsMapping>
        implements IApplicationMaterialsMappingService {
}
