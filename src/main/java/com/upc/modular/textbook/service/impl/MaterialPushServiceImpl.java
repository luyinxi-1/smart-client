package com.upc.modular.textbook.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.upc.common.responseparam.PageBaseReturnParam;
import com.upc.modular.textbook.entity.MaterialList;
import com.upc.modular.textbook.entity.MaterialPush;
import com.upc.modular.textbook.entity.TextbookCatalog;
import com.upc.modular.textbook.mapper.MaterialListMapper;
import com.upc.modular.textbook.mapper.MaterialPushMapper;
import com.upc.modular.textbook.param.PushMaterialInsertAndUpdateParam;
import com.upc.modular.textbook.service.IMaterialPushService;
import com.upc.modular.textbook.service.ITextbookCatalogService;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author JM
 * @since 2025-10-29
 */
@Service
public class MaterialPushServiceImpl extends ServiceImpl<MaterialPushMapper, MaterialPush> implements IMaterialPushService {
    @Autowired
    private MaterialListMapper materialListMapper;

    @Autowired
    private ITextbookCatalogService textbookCatalogService;
/*@Override
public PushMaterialInsertAndUpdateParam getMaterialById(Long id) {
    // id 是本地自增主键，先查出这条推送
    MaterialPush materialPush = this.getById(id);
    if (materialPush == null) {
        return null; // 或者抛异常，看你业务
    }

    // 真正关联 material_list 用的是【服务端原始 id】
    Long serverId = materialPush.getMaterialPushId();

    List<MaterialList> materialList = materialListMapper.selectList(
            new LambdaQueryWrapper<MaterialList>()
                    .eq(MaterialList::getMaterialPushId, serverId)
    );

    PushMaterialInsertAndUpdateParam param = new PushMaterialInsertAndUpdateParam();
    param.setMaterialList(materialList);
    BeanUtils.copyProperties(materialPush, param);
    return param;
}*/
    @Override
    public PushMaterialInsertAndUpdateParam getMaterialById(Long serverId) {
        // 1. 先根据 material_push_id（服务端id）查本地 material_push 记录
        MaterialPush materialPush = this.getOne(
                new LambdaQueryWrapper<MaterialPush>()
                        .eq(MaterialPush::getMaterialPushId, serverId)
        );
        if (materialPush == null) {
            // 本地还没同步这条推送，可以按你业务抛异常或返回 null
            return null;
        }

        // 2. 再根据同一个 serverId 去查 material_list
        List<MaterialList> materialList = materialListMapper.selectList(
                new LambdaQueryWrapper<MaterialList>()
                        .eq(MaterialList::getMaterialPushId, serverId)
        );

        // 3. 组装返回参数
        PushMaterialInsertAndUpdateParam param = new PushMaterialInsertAndUpdateParam();
        param.setMaterialList(materialList);
        BeanUtils.copyProperties(materialPush, param);
        return param;


    }
}