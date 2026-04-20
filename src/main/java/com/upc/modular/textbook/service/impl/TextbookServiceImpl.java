package com.upc.modular.textbook.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.upc.common.SysDicTypeParam.IdParam;
import com.upc.common.exception.BusinessErrorEnum;
import com.upc.common.exception.BusinessException;
import com.upc.common.responseparam.R;
import com.upc.common.utils.RestTemplateUtil;
import com.upc.common.utils.SessionInfo;
import com.upc.common.utils.UserUtils;
import com.upc.modular.materials.entity.*;
import com.upc.modular.materials.mapper.MaterialsTextbookMappingMapper;
import com.upc.modular.materials.mapper.TeachingMaterialsMapper;
import com.upc.modular.materials.service.IApplicationMaterialsMappingService;
import com.upc.modular.materials.service.IApplicationMaterialsService;
import com.upc.modular.materials.service.IApplicationMaterialsTextbookMappingService;
import com.upc.modular.materials.service.impl.MaterialsTextbookMappingServiceImpl;
import com.upc.modular.materials.service.impl.TeachingMaterialsServiceImpl;
import com.upc.modular.textbook.dto.VersionCheckResultDto;
import com.upc.modular.textbook.entity.*;
import com.upc.modular.textbook.mapper.TextbookCatalogMapper;
import com.upc.modular.textbook.mapper.TextbookMapper;
import com.upc.modular.textbook.param.TextbookPageReturnParam;
import com.upc.modular.textbook.service.*;
import com.upc.modular.user.service.IUserLoginService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.json.JSONObject;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static com.upc.common.utils.RestTemplateUtil.getForObject;
import static com.upc.common.utils.RestTemplateUtil.postForObject;

@Slf4j
@Service
public class TextbookServiceImpl extends ServiceImpl<TextbookMapper, IdTextbook>
        implements ITextbookService, ApplicationContextAware {

    @Autowired
    private TextbookMapper textbookMapper;
    @Autowired
    private ITextbookCatalogService textbookCatalogService;
    @Autowired
    private ILearningNotesService learningNotesService;
    @Autowired
    private ILearningAnnotationsAndLabelsService learningAnnotationsAndLabelsService;
    @Autowired
    private IUseridTextbookService useridTextbookService;
    @Autowired
    private IUserLoginService userLoginService;
    @Autowired
    private TextbookCatalogMapper textbookCatalogMapper;

    // 移除直接的 IUserFavoritesService 依赖，改为通过 ApplicationContext 获取
    private ApplicationContext applicationContext;

    @Autowired
    private MaterialsTextbookMappingServiceImpl materialsTextbookMappingService;

    @Autowired
    private TeachingMaterialsServiceImpl teachingMaterialsService;
    @Autowired
    private IMaterialPushService materialPushService;
    @Autowired
    private IMaterialListService materialListService;
    @Autowired
    private IApplicationMaterialsService applicationMaterialsService;
    @Autowired
    private IApplicationMaterialsTextbookMappingService applicationMaterialsTextbookMappingService;

    @Autowired
    private IApplicationMaterialsMappingService applicationMaterialsMappingService;

    @Autowired
    private IIdeologicalMaterialService ideologicalMaterialService;

    @Value("${baseurl}")
    private String baseurl;

    @Value("${server.port}")
    private String serverPort;

    @Override
    public void setApplicationContext(ApplicationContext applicationContext) {
        this.applicationContext = applicationContext;
    }

    // 通过 ApplicationContext 获取 IUserFavoritesService 实例
    private IUserFavoritesService getUserFavoritesService() {
        return applicationContext.getBean(IUserFavoritesService.class);
    }

    @Override
    @Transactional
    public void downloadTextbook(Long textbookId) {
        System.out.println("flag1:进入下载函数");
        // 检查本地是否已存在该教材，如果存在则检查是否属于当前用户
        // 修复：使用LambdaQueryWrapper查询textbookid字段而不是id字段
        LambdaQueryWrapper<IdTextbook> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(IdTextbook::getTextbookid, textbookId);
        IdTextbook existingTextbook = textbookMapper.selectOne(queryWrapper);

        SessionInfo sessionInfo = UserUtils.get();
        Long currentUserId = sessionInfo.getId();

        // 如果本地已存在该教材，检查是否属于当前用户
        if (existingTextbook != null) {
            if (!existingTextbook.getUserid().equals(currentUserId)) {
                // 不属于当前用户，可以下载
                log.info("教材存在但不属于当前用户，允许重新下载 textbookId={}, currentUserId={}", textbookId, currentUserId);
            } else {
                // 属于当前用户，抛出异常
                throw new BusinessException(BusinessErrorEnum.BUSINESS_ERROR, "，本地已存在，请先删除");
            }
        }
        System.out.println("flag2:开始下载教材表");
        Map<String, Long> map = new HashMap<>();
        map.put("textbookId", textbookId);
        try {
            Textbook textbook = getForObject("/textbook/downloadTextbookInfo",
                    map, new ParameterizedTypeReference<R<Textbook>>() {
                    });
            if (textbook == null)
                throw new BusinessException(BusinessErrorEnum.UNKNOWN_ERROR, "，下载失败");
            IdTextbook idTextbook = new IdTextbook();
            BeanUtils.copyProperties(textbook, idTextbook);
            idTextbook.setId(null);
            idTextbook.setUserid(currentUserId);
            idTextbook.setTextbookid(textbook.getId());
            if (!this.save(idTextbook))
                throw new BusinessException(BusinessErrorEnum.UNKNOWN_ERROR, "，下载失败");
            System.out.println("flag3:开始下载目录");
            List<TextbookCatalog> textbookCatalogsFromServer = getForObject("/textbook-catalog/downloadTextbookCatalog",
                    map, new ParameterizedTypeReference<R<List<TextbookCatalog>>>() {
                    });
            if (ObjectUtils.isEmpty(textbookCatalogsFromServer))
                throw new BusinessException(BusinessErrorEnum.UNKNOWN_ERROR, "，下载失败");

            // 1. 获取当前用户信息
            // SessionInfo sessionInfo = UserUtils.get();
            Long userId = sessionInfo.getId();
            System.out.println("flag4:开始保存教材表");
            // 2. 将 List<TextbookCatalog> 转换为 List<IdTextbookCatalog> 并设置 user_id
            List<IdTextbookCatalog> catalogsToSave = new ArrayList<>();
            for (TextbookCatalog catalogFromServer : textbookCatalogsFromServer) {
                IdTextbookCatalog idTextbookCatalog = new IdTextbookCatalog();
                BeanUtils.copyProperties(catalogFromServer, idTextbookCatalog);
                idTextbookCatalog.setCatalogueId(catalogFromServer.getId());
                idTextbookCatalog.setId(null);
                idTextbookCatalog.setUserId(userId);
                catalogsToSave.add(idTextbookCatalog);
            }

            // 3. 批量保存转换后的列表 (调用我们自定义的Mapper方法)
            if (!catalogsToSave.isEmpty()) { // 最好加一个非空判断
                textbookCatalogMapper.insertBatchWithUserId(catalogsToSave);
            }

            // 下载素材mapping表
            System.out.println("flag5:开始下载素材mapping表");
            List<MaterialsTextbookMapping> materialsTextbookMappings = getForObject(
                    "/materials-textbook-mapping/selectMaterialsTextbookMappingByTextbookId",
                    map, new ParameterizedTypeReference<R<List<MaterialsTextbookMapping>>>() {
                    });
            materialsTextbookMappingService.saveOrUpdateBatch(materialsTextbookMappings);

            // 收集materialId字段
            List<Integer> idList = materialsTextbookMappings.stream()
                    .map(MaterialsTextbookMapping::getMaterialId)
                    .collect(Collectors.toList());

            // 下载素材表
            System.out.println("flag6:开始下载素材表");
            List<TeachingMaterials> materials = getForObject("/teaching-materials/getTeachingMaterialsByIds",
                    map, new ParameterizedTypeReference<R<List<TeachingMaterials>>>() {
                    });
            teachingMaterialsService.saveOrUpdateBatch(materials);

            // 收集文件路径filePath字段，除了type=link 的
            List<String> filePaths = materials.stream()
                    .filter(m -> !m.getType().equals("link"))
                    .map(TeachingMaterials::getFilePath).collect(Collectors.toList());

            this.addToLocalBookshelf(textbookId);
            // ========================== 下载资源start ==========================
            // ================== 新增：下载学习笔记 ==================
            System.out.println("flag11:开始下载学习笔记");
            List<LearningNotes> learningNotesList = getForObject(
                    "/learning-notes/downloadByTextbookId",
                    map,
                    new ParameterizedTypeReference<R<List<LearningNotes>>>() {
                    });
            if (!ObjectUtils.isEmpty(learningNotesList)) {
                for (LearningNotes note : learningNotesList) {
                    // 本地使用自增主键，避免和现有数据冲突
                    note.setId(null);
                    // 确保标记为“未删除”
                    note.setIsDelete(0);
                    // 从服务端拉下来的，天然就是“已同步”
                    note.setSyncStatus(1);
                }
                learningNotesService.saveBatch(learningNotesList);
            }

            // ================== 新增：下载学习标注/批注 ==================
            System.out.println("flag12:开始下载学习批注");
            List<LearningAnnotationsAndLabels> labelList = getForObject(
                    "/learning-annotations-and-labels/downloadByTextbookId",
                    map,
                    new ParameterizedTypeReference<R<List<LearningAnnotationsAndLabels>>>() {
                    });
            if (!ObjectUtils.isEmpty(labelList)) {
                for (LearningAnnotationsAndLabels label : labelList) {
                    label.setId(null);
                    label.setIsDelete(0);
                    label.setSyncStatus(1);
                }
                learningAnnotationsAndLabelsService.saveBatch(labelList);
            }

            this.addToLocalBookshelf(textbookId);
            // ================== 原资料推送下载逻辑（已废弃） ==================
            // 注意：服务端已取消 material_push 表的使用，material_list.material_push_id 现在直接存储教材ID
            // 以下代码已注释保留，不再下载 MaterialPush 表数据
            /*
             * System.out.println("flag13:开始下载资料推送");
             * List<MaterialPush> pushList = getForObject(
             * "/material-push/downloadByTextbookId",
             * map,
             * new ParameterizedTypeReference<R<List<MaterialPush>>>() {}
             * );
             * if (!ObjectUtils.isEmpty(pushList)) {
             * for (MaterialPush push : pushList) {
             * 
             * Long serverId = push.getId();
             * 
             * // 1. 备份到 materialPushId（客户端新加字段）
             * push.setMaterialPushId(serverId);
             * push.setId(null); // 本地自增主键
             * }
             * materialPushService.saveBatch(pushList);
             * }
             */

            // ================== 新增：下载资料列表（material_push_id = textbookId）
            // ==================
            System.out.println("flag14:开始下载资料列表");
            List<MaterialList> materialList = getForObject(
                    "/material-list/downloadByTextbookId", // 使用新接口
                    map,
                    new ParameterizedTypeReference<R<List<MaterialList>>>() {
                    });
            List<String> materialFilePaths = new ArrayList<>();
            if (!ObjectUtils.isEmpty(materialList)) {
                for (MaterialList ml : materialList) {
                    ml.setId(null);
                    // 同样，如果本地有 userId / syncStatus / isDelete 等，在这里设

                    if (ml.getAddress() != null && !ml.getAddress().isEmpty()) {
                        materialFilePaths.add(ml.getAddress());
                    }
                }
                materialListService.saveBatch(materialList);
            }

            // ================== 新增：下载教学思政 ==================
            System.out.println("flag16:开始下载教学思政");
            List<IdeologicalMaterial> ideologicalMaterialList = getForObject(
                    "/ideological-material/downloadByTextbookId",
                    map,
                    new ParameterizedTypeReference<R<List<IdeologicalMaterial>>>() {
                    });
            if (!ObjectUtils.isEmpty(ideologicalMaterialList)) {
                for (IdeologicalMaterial material : ideologicalMaterialList) {
                    material.setId(null); // 本地自增主键
                }
                ideologicalMaterialService.saveBatch(ideologicalMaterialList);
            }

            // ========== 1. 应用素材主表 application_materials ==========
            System.out.println("flagX:开始下载应用素材主表");
            List<ApplicationMaterials> appList = getForObject(
                    "/application-materials-manage/downloadByTextbookId",
                    map,
                    new ParameterizedTypeReference<R<List<ApplicationMaterials>>>() {
                    });
            if (!ObjectUtils.isEmpty(appList)) {
                for (ApplicationMaterials am : appList) {
                    // 服务端主键
                    Long serverId = am.getId();

                    // 1) 备份到客户端新增字段 applicationMaterialsId
                    am.setApplicationMaterialsId(serverId);

                    // 2) 本地 id 置空，走自增
                    am.setId(null);

                }
                applicationMaterialsService.saveBatch(appList);
            }

            // ========== 2. 应用素材-教材关联表 application_materials_textbook_mapping ==========
            System.out.println("flagY:开始下载应用素材-教材关联表");
            List<ApplicationMaterialsTextbookMapping> appTbList = getForObject(
                    "/application-materials-manage/downloadTextbookMappingByTextbookId",
                    map,
                    new ParameterizedTypeReference<R<List<ApplicationMaterialsTextbookMapping>>>() {
                    });
            if (!ObjectUtils.isEmpty(appTbList)) {
                for (ApplicationMaterialsTextbookMapping at : appTbList) {
                    at.setId(null);

                }
                applicationMaterialsTextbookMappingService.saveBatch(appTbList);
            }

            // ========== 3. 应用素材-教学素材关联表 application_materials_mapping ==========
            System.out.println("flagZ:开始下载应用素材-教学素材关联表");
            List<ApplicationMaterialsMapping> appMapList = getForObject(
                    "/application-materials-manage/downloadMappingByTextbookId",
                    map,
                    new ParameterizedTypeReference<R<List<ApplicationMaterialsMapping>>>() {
                    });
            if (!ObjectUtils.isEmpty(appMapList)) {
                for (ApplicationMaterialsMapping m : appMapList) {
                    m.setId(null); // 同样，只改主键
                }
                applicationMaterialsMappingService.saveBatch(appMapList);
            }

            // ========================== 下载资源start ==========================

            // 下载教材封面
            System.out.println("flag7:开始下载教材封面");
            if (textbook.getTextbookPicture() != null && !textbook.getTextbookPicture().isEmpty())
                RestTemplateUtil.downloadFile(textbook.getTextbookPicture());
            // 获取教材中的插图及教学素材
            List<String> imgUrls = new ArrayList<>();
            List<Integer> materialIds = new ArrayList<>();
            List<TextbookCatalog> updatedCatalogs = new ArrayList<>();
            System.out.println("flag8:开始提取教材图片");
            List<TextbookCatalog> catalogList = textbookCatalogService.list(
                    new LambdaQueryWrapper<TextbookCatalog>()
                            .eq(TextbookCatalog::getTextbookId, textbookId)
                            .eq(TextbookCatalog::getUserId, userId));
            // 循环外：只编译一次 Pattern
            Pattern pattern = Pattern.compile("src\\s*=\\s*[\"'](https?://[^\"']*/upload/[^\"']*)[\"']");

            for (TextbookCatalog catalog : catalogList) {

                if (catalog.getCatalogName() != null) {
                    String modifiedName = replaceSrcHost(catalog.getCatalogName(), pattern, imgUrls, this.serverPort);
                    catalog.setCatalogName(modifiedName);
                }

                if (catalog.getContent() != null) {
                    String modifiedContent = replaceSrcHost(catalog.getContent(), pattern, imgUrls, this.serverPort);
                    catalog.setContent(modifiedContent);
                }

                updatedCatalogs.add(catalog);
            }

            if (!updatedCatalogs.isEmpty()) {
                textbookCatalogService.updateBatchById(updatedCatalogs);
            }
            System.out.println("flag9:开始下载教材图片");
            RestTemplateUtil.downloadFiles(imgUrls);
            System.out.println("flag10:开始下载教材素材");
            List<String> finalFilePaths = new ArrayList<>();
            for (String path : filePaths) {
                // 没有后缀 -> 认为是目录
                if (!hasExtension(path)) {
                    Map<String, Object> param = new HashMap<>();
                    param.put("path", path);

                    try {
                        // 注意：这里的类型是 List<String>，不是 R<List<String>>
                        List<String> resp = RestTemplateUtil.getForObject(
                                "/teaching-materials/getFilelist",
                                param,
                                new ParameterizedTypeReference<R<List<String>>>() {
                                });

                        if (resp != null && !resp.isEmpty()) {
                            finalFilePaths.addAll(resp);
                        } else {
                            System.out.println("warn: getFilelist 返回为空，path=" + path);
                        }
                    } catch (Exception e) {
                        System.out.println("error: 调用 getFilelist 异常，path=" + path + "，原因：" + e.getMessage());
                    }

                } else {
                    // 有后缀 -> 直接当文件
                    finalFilePaths.add(path);
                }
            }
            RestTemplateUtil.downloadFiles(finalFilePaths);
            // 新增：下载资料推送附件
            if (!materialFilePaths.isEmpty()) {
                System.out.println("flag15:开始下载资料推送附件文件");
                RestTemplateUtil.downloadFiles(materialFilePaths);
            }

            // ========================== 下载资源end ==========================
        } catch (Exception e) {
            e.printStackTrace();
            if (e instanceof BusinessException) {
                int errCode = ((BusinessException) e).getCommonError().getErrCode();
                if (errCode == BusinessErrorEnum.BUSINESS_ERROR.getErrCode())
                    throw e;
            }
            throw new BusinessException(BusinessErrorEnum.UNKNOWN_ERROR, "，下载失败");
        }
    }

    @Override
    public void addToLocalBookshelf(Long textbookId) {
        try {
            // 检查是否已经存在于本地书架
            Boolean isFavorite = getUserFavoritesService().isFavoriteTextbook(textbookId);
            // 如果本地书架没有这本书或者检查结果为null（出现异常），都尝试添加到本地书架
            if (isFavorite == null || !isFavorite) {
                // 添加到本地书架
                getUserFavoritesService().insertUserFavorites(textbookId);
            } else {
                // 如果已经在书架上，需要确认是否属于当前用户
                // 这里isFavorite为true表示已经在当前用户的书架上，不需要额外操作
                log.info("教材已在当前用户的书架上 textbookId={}", textbookId);
            }
        } catch (Exception e) {
            log.error("添加教材到本地书架时出错: textbookId={}, error={}", textbookId, e.getMessage(), e);
            // 不抛出异常，因为即使添加书架失败，下载本身已经成功
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteTextbook(Long textbookId) {
        SessionInfo sessionInfo = UserUtils.get();
        if (sessionInfo == null || sessionInfo.getId() == null) {
            throw new BusinessException(BusinessErrorEnum.NOT_PERMISSIONS, "，无法获取当前用户信息，请重新登录");
        }
        Long currentUserId = sessionInfo.getId();

        LambdaQueryWrapper<IdTextbook> userTextbookWrapper = new LambdaQueryWrapper<>();
        userTextbookWrapper.eq(IdTextbook::getTextbookid, textbookId)
                .eq(IdTextbook::getUserid, currentUserId);

        long relationCount = useridTextbookService.count(userTextbookWrapper);

        if (relationCount == 0) {
            log.warn("无需操作：用户 {} 与教材 {} 本就不存在关联关系", currentUserId, textbookId);
            return;
        }
        try {
            log.info("开始清理用户 {} 在教材 {}下的个人数据...", currentUserId, textbookId);
            QueryWrapper<TextbookCatalog> catalogWrapper = new QueryWrapper<>();
            catalogWrapper.eq("textbook_id", textbookId);
            catalogWrapper.eq("user_id", currentUserId);
            textbookCatalogService.remove(catalogWrapper);
            log.info("已删除用户 {} 在教材 {} 下的个人目录", currentUserId, textbookId);

            LambdaQueryWrapper<LearningNotes> notesWrapper = new LambdaQueryWrapper<>();
            notesWrapper.eq(LearningNotes::getTextbookId, textbookId)
                    .eq(LearningNotes::getCreator, currentUserId);
            learningNotesService.remove(notesWrapper);
            log.info("已删除用户 {} 在教材 {} 下的个人学习笔记", currentUserId, textbookId);

            // 3.3 删除当前用户创建的注解和标签
            LambdaQueryWrapper<LearningAnnotationsAndLabels> annotationsWrapper = new LambdaQueryWrapper<>();
            annotationsWrapper.eq(LearningAnnotationsAndLabels::getTextbookId, textbookId)
                    .eq(LearningAnnotationsAndLabels::getCreator, currentUserId);
            learningAnnotationsAndLabelsService.remove(annotationsWrapper);
            log.info("已删除用户 {} 在教材 {} 下的个人注解和标签", currentUserId, textbookId);

            // 3.4 删除当前用户的教学素材
            /*
             * List<Integer> materialIds = materialsTextbookMappingService.list(
             * new
             * LambdaQueryWrapper<MaterialsTextbookMapping>().eq(MaterialsTextbookMapping::
             * getTextbookId, textbookId))
             * .stream().map(MaterialsTextbookMapping::getMaterialId).collect(Collectors.
             * toList());
             * teachingMaterialsService.removeBatchByIds(materialIds);
             * materialsTextbookMappingService.remove(
             * new
             * LambdaQueryWrapper<MaterialsTextbookMapping>().eq(MaterialsTextbookMapping::
             * getTextbookId, textbookId));
             * log.info("已删除教材 {} 下的教学素材", textbookId);
             */

            boolean removed = useridTextbookService.remove(userTextbookWrapper);
            if (!removed) {
                throw new BusinessException(BusinessErrorEnum.UNKNOWN_ERROR, "，解除教材关联失败");
            }
            log.info("用户 {} 成功解除了与教材 {} 的关联", currentUserId, textbookId);
        } catch (Exception e) {
            log.error("清理用户个人教材数据时发生未知错误，textbookId={}, userId={}", textbookId, currentUserId, e);
            throw new BusinessException(BusinessErrorEnum.UNKNOWN_ERROR, "，操作过程中发生未知错误");
        }
    }

    @Override
    public VersionCheckResultDto checkVersionForUser(Long textbookId, Long userId) {
        log.info("Service: 收到版本检查请求，教材ID: {}, 当前用户ID: {}", textbookId, userId);
        Textbook localTextbook = this.findTextbookIfOwnedBy(textbookId, userId);
        if (localTextbook == null) {
            throw new BusinessException(BusinessErrorEnum.NO_EXIT, "教材不存在或无权访问。");
        }

        String localVersion = localTextbook.getTextbookVersion();
        Map<String, Object> params = new HashMap<>();
        params.put("textbookId", textbookId);
        params.put("clientVersion", localVersion);

        // 修改这里，使用Map来接收响应数据，而不是JSONObject
        Map<String, Object> response = postForObject("/textbook/checkVersion", params, new Textbook(),
                new ParameterizedTypeReference<R<Map<String, Object>>>() {
                });
        log.info("Service: 收到服务器版本校验响应: {}", response);

        // 直接使用Map中的数据，而不是转换为JSONObject
        String serverStatus = (String) response.get("status");

        VersionCheckResultDto resultDto = new VersionCheckResultDto();

        switch (serverStatus) {
            case "MISMATCH":
                Integer localReleaseStatus = localTextbook.getReleaseStatus();
                log.info("Service: 版本不一致，检查本地发布状态: {}", localReleaseStatus);
                if (localReleaseStatus != null && localReleaseStatus == 1) {
                    resultDto.setUpdateAction("REQUIRE_UPDATE");
                    resultDto.setServerVersion((String) response.get("serverVersion"));
                    resultDto.setMessage("检测到新版本，建议更新。");
                } else {
                    resultDto.setUpdateAction("UP_TO_DATE_UNPUBLISHED");
                    resultDto.setMessage("当前教材未发布，无需更新。");
                }
                break;
            case "MATCH":
                resultDto.setUpdateAction("UP_TO_DATE");
                resultDto.setMessage("当前已是最新版本。");
                break;
            case "UNAVAILABLE":
                resultDto.setUpdateAction("UNAVAILABLE");
                resultDto.setMessage((String) response.get("message"));
                break;
            default:
                resultDto.setUpdateAction("UNKNOWN_STATUS");
                resultDto.setMessage("收到未知的服务器状态。");
                break;
        }

        return resultDto;
    }

    public Textbook findTextbookIfOwnedBy(Long textbookId, Long userId) {
        return baseMapper.selectByIdAndUserId(textbookId, userId);
    }

    @Override
    public TextbookPageReturnParam getOneTextbookDetails(Long textbookId) {
        // 3. 从用户信息中获取ID和类型
        // 获取当前登录用户的信息
        SessionInfo sessionInfo = UserUtils.get();
        // 获取用户ID
        Long currentUserId = sessionInfo.getId();

        // 验证用户是否有权限查看该教材
        Textbook textbook = findTextbookIfOwnedBy(textbookId, currentUserId);
        if (textbook == null) {
            throw new BusinessException(BusinessErrorEnum.NO_EXIT, "教材不存在或无权访问");
        }

        // 4. 调用 Mapper 方法，传入所有必需的参数
        // 现在，我们将当前用户的ID也传给了Mapper
        return textbookMapper.getOneTextbookDetails(textbookId, currentUserId);
    }

    private String replaceSrcHost(String text, Pattern pattern, List<String> imgUrls, String serverPort) {
        Matcher matcher = pattern.matcher(text);
        StringBuffer modified = new StringBuffer();

        while (matcher.find()) {
            String originalSrc = matcher.group(1);
            imgUrls.add(originalSrc);

            String newSrc = originalSrc.replaceFirst(
                    "^https?://[^/]+",
                    "http://127.0.0.1:" + serverPort);

            matcher.appendReplacement(
                    modified,
                    matcher.group(0).replace(originalSrc, newSrc));
        }
        matcher.appendTail(modified);
        return modified.toString();
    }

    /**
     * 判断 path 是否“看起来像文件”
     * 规则：最后一个 / 或 \ 之后如果包含 '.'，就认为是文件，否则认为是目录
     */
    private boolean hasExtension(String path) {
        if (path == null) {
            return false;
        }
        String p = path.trim();
        if (p.isEmpty()) {
            return false;
        }

        // 统一分隔符
        p = p.replace('\\', '/');

        int lastSlash = p.lastIndexOf('/');
        String name = (lastSlash >= 0) ? p.substring(lastSlash + 1) : p;

        return name.contains(".");
    }

}