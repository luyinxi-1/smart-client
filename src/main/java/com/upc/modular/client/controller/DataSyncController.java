package com.upc.modular.client.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
import com.baomidou.mybatisplus.extension.service.IService;
import com.upc.common.responseparam.R;
import com.upc.modular.client.controller.param.SyncInfoReceiveParam;
import com.upc.modular.textbook.entity.LearningAnnotationsAndLabels;
import com.upc.modular.textbook.entity.LearningLog;
import com.upc.modular.textbook.entity.LearningNotes;
import com.upc.modular.textbook.service.ILearningAnnotationsAndLabelsService;
import com.upc.modular.textbook.service.ILearningLogService;
import com.upc.modular.textbook.service.ILearningNotesService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.*;
import java.util.stream.Collectors;

import static com.upc.common.utils.RestTemplateUtil.postForSync;

@Api(tags = "数据同步接口")
@RestController
@RequestMapping("/dataSync")
public class DataSyncController {

    @Autowired
    private ILearningLogService learningLogService;
   /* @Autowired
    private LearningLogServiceImpl learningLogService;*/
    @Autowired
    private ILearningAnnotationsAndLabelsService learningAnnotationsAndLabelsService;
    @Autowired
    private ILearningNotesService learningNotesService;
    @ApiOperation("同步学习记录")
    @PostMapping("/learningLog")
    public R<String> learningLog() {
        return syncData(
                "/dataSync/learningLog",
                learningLogService,
                LearningLog::getId,
                LearningLog::getSyncStatus
        );
    }
    // 2. 添加新的同步接口方法
    @ApiOperation("同步学习批注和标注")
    @PostMapping("/learningAnnotationsAndLabels")
    public R<String> syncLearningAnnotationsAndLabels() {
        return syncData(
                "/dataSync/learningAnnotationsAndLabels",           // 远程接口地址
                learningAnnotationsAndLabelsService,                // 使用新的Service
                LearningAnnotationsAndLabels::getId,                // 传入新实体的ID列方法引用
                LearningAnnotationsAndLabels::getSyncStatus         // 传入新实体的同步状态列方法引用
        );
    }
    @ApiOperation("同步学习笔记")
    @PostMapping("/learningNotes")
    public R<String> syncLearningNotes() {
        return syncData(
                "/dataSync/learningNotes",           // 远程服务端的接口地址
                learningNotesService,                // 使用操作本地学习笔记的 Service
                LearningNotes::getId,                // 传入学习笔记实体的 ID getter
                LearningNotes::getSyncStatus         // 传入学习笔记实体的同步状态 getter
        );
    }

    /**
     * 通用同步方法
     *
     * @param apiUrl           远程接口地址
     * @param service          MyBatis-Plus Service
     * @param idColumn         实体 ID 列
     * @param syncStatusColumn 同步状态列
     * @param <T>              实体类型
     * @return R<String>
     */
    public static <T> R<String> syncData(
            String apiUrl,
            IService<T> service,
            SFunction<T, Long> idColumn,                // MyBatis-Plus 列引用：T::getId
            SFunction<T, Integer> syncStatusColumn      // MyBatis-Plus 列引用：T::getSyncStatus
    ) {
        try {
            // 1. 查询 syncStatus = 0 的数据
            List<T> dataList = service.list(new LambdaQueryWrapper<T>()
                    .eq(syncStatusColumn, 0));

            // 如果是学习批注和标注、学习日志或学习笔记，需要额外过滤掉那些在客户端新增后立即删除且服务端不存在的数据
            List<Long> toDeleteLocally = new ArrayList<>(); // 存储需要在客户端直接删除的记录ID
            if (service instanceof ILearningAnnotationsAndLabelsService ||
                    service instanceof ILearningLogService ||
                    service instanceof ILearningNotesService) {

                Iterator<T> iterator = dataList.iterator();
                while (iterator.hasNext()) {
                    T record = iterator.next();
                    // 检查是否为已删除(is_delete=1)且未同步(sync_status=0)的数据
                    Integer isDelete = null;
                    Integer syncStatus = null;
                    String clientUuid = null;

                    if (record instanceof LearningAnnotationsAndLabels) {
                        LearningAnnotationsAndLabels annotationRecord = (LearningAnnotationsAndLabels) record;
                        isDelete = annotationRecord.getIsDelete();
                        syncStatus = annotationRecord.getSyncStatus();
                        clientUuid = annotationRecord.getClientUuid();
                    } else if (record instanceof LearningLog) {
                        LearningLog logRecord = (LearningLog) record;
                        isDelete = logRecord.getIsDelete();
                        syncStatus = logRecord.getSyncStatus();
                        clientUuid = logRecord.getClientUuid();
                    } else if (record instanceof LearningNotes) {
                        LearningNotes notesRecord = (LearningNotes) record;
                        isDelete = notesRecord.getIsDelete();
                        syncStatus = notesRecord.getSyncStatus();
                        clientUuid = notesRecord.getClientUuid();
                    }

                    if (isDelete != null && isDelete == 1
                            && syncStatus != null && syncStatus == 0
                            && clientUuid != null) {

                        // 检查服务端是否存在该数据
                        boolean existsOnServer = false;
                        if (service instanceof ILearningAnnotationsAndLabelsService) {
                            ILearningAnnotationsAndLabelsService annotationsService = (ILearningAnnotationsAndLabelsService) service;
                            existsOnServer = annotationsService.checkExistOnServer(clientUuid);
                        } else if (service instanceof ILearningLogService) {
                            ILearningLogService logService = (ILearningLogService) service;
                            existsOnServer = logService.checkExistOnServer(clientUuid);
                        } else if (service instanceof ILearningNotesService) {
                            ILearningNotesService notesService = (ILearningNotesService) service;
                            existsOnServer = notesService.checkExistOnServer(clientUuid);
                        }
                        // 如果服务端不存在该数据，则不进行同步，直接在客户端物理删除
                        if (!existsOnServer) {
                            // 获取记录ID
                            Long id = null;
                            if (record instanceof LearningAnnotationsAndLabels) {
                                id = ((LearningAnnotationsAndLabels) record).getId();
                            } else if (record instanceof LearningLog) {
                                id = ((LearningLog) record).getId();
                            } else if (record instanceof LearningNotes) {
                                id = ((LearningNotes) record).getId();
                            }

                            if (id != null) {
                                toDeleteLocally.add(id); // 记录需要删除的ID
                                iterator.remove(); // 从同步列表中移除
                            }
                        }
                    }
                }
            }


            // 对于需要在客户端直接删除的记录，执行删除操作
            if (!toDeleteLocally.isEmpty()) {
                service.removeBatchByIds(toDeleteLocally);
            }
            
            if (dataList.isEmpty())
                return R.ok("无数据需要同步");

            // 2. 提取 ID 列表
            List<Long> idList = dataList.stream()
                    .map(idColumn)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());

            // 3. 调用远程同步
            R<SyncInfoReceiveParam> syncInfo = postForSync(apiUrl, dataList);
            if (syncInfo == null || syncInfo.getCode() != 200)
                return R.fail("同步请求失败");

            SyncInfoReceiveParam data = syncInfo.getData();
            Map<Long, String> failMap = (data == null || data.getFailMap() == null)
                    ? Collections.emptyMap()
                    : data.getFailMap();

            Set<Long> failIdSet = new HashSet<>(failMap.keySet());
            // 成功ID：idList - failIdSet
            List<Long> successIds = idList.stream()
                    .filter(id -> !failIdSet.contains(id))
                    .collect(Collectors.toList());

            if (failMap.isEmpty()) {
                // 全部成功
                boolean ok = service.update(
                        new LambdaUpdateWrapper<T>()
                                .in(idColumn, idList)
                                .set(syncStatusColumn, 1));
                // 若更新状态失败，则直接按同步失败处理
                if (!ok) return R.fail("同步失败");
                
                // 删除客户端中已标记为删除(is_delete=1)且已同步(sync_status=1)的数据
                deleteMarkedRecords(service);
                
                return R.ok("同步成功");
            }
            if (failIdSet.containsAll(idList)) {
                // 全失败
                return R.fail("同步失败");
            }

            if (!successIds.isEmpty()) {
                boolean ok = service.update(
                        new LambdaUpdateWrapper<T>()
                                .in(idColumn, successIds)
                                .set(syncStatusColumn, 1));
                // 若更新状态失败，则直接按同步失败处理
                if (!ok) return R.fail("同步失败");
                
                // 删除客户端中已标记为删除(is_delete=1)且已同步(sync_status=1)的数据
                deleteMarkedRecords(service);
            }
            return R.fail("部分同步失败");

        } catch (Exception e) {
            e.printStackTrace();
            return R.fail("同步异常");
        }
    }
    
    /**
     * 删除已标记为删除(is_delete=1)且已同步(sync_status=1)的记录
     *
     * @param service  MyBatis-Plus Service
     * @param <T>      实体类型
     */
    private static <T> void deleteMarkedRecords(IService<T> service) {
        try {
            // 检查service是否为LearningNotesService的实例
            if (service instanceof ILearningNotesService) {
                // 对于学习笔记，删除已标记且已同步的记录
                ILearningNotesService learningNotesService = (ILearningNotesService) service;
                int deletedCount = learningNotesService.deleteSyncedDeletedNotes();
                //System.out.println("已删除 " + deletedCount + " 条已同步的学习笔记记录");
            }
            // 检查service是否为LearningAnnotationsAndLabelsService的实例
            else if (service instanceof ILearningAnnotationsAndLabelsService) {
                // 对于学习批注和标注，删除已标记且已同步的记录
                ILearningAnnotationsAndLabelsService learningAnnotationsAndLabelsService = (ILearningAnnotationsAndLabelsService) service;
                int deletedCount = learningAnnotationsAndLabelsService.deleteSyncedDeletedAnnotationsAndLabels();
                //System.out.println("已删除 " + deletedCount + " 条已同步的学习批注和标注记录");
            }
            //检查service是否为Learninglog的实例
            else if(service instanceof ILearningLogService){
                ILearningLogService learningLogService  = (ILearningLogService) service;
                int deletedCount = learningLogService.deleteSyncedDeletedlog();
               // System.out.println("已删除 " + deletedCount + " 条已同步的学习记录");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}