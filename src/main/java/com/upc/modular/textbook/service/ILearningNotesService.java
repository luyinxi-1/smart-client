package com.upc.modular.textbook.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.upc.common.SysDicTypeParam.IdParam;
import com.upc.modular.textbook.entity.LearningNotes;
import com.upc.modular.textbook.param.LearningNotesPageReturnParam;
import com.upc.modular.textbook.param.LearningNotesPageSearchParam;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author la
 * @since 2025-08-27
 */
public interface ILearningNotesService extends IService<LearningNotes> {

    Boolean insert(LearningNotes learningNotes);

    Boolean batchDelete(IdParam idParam);

    /**
     * 批量逻辑删除
     * @param idParam 包含ID列表的参数
     * @return Boolean
     */
    //Boolean batchLogicDelete(IdParam idParam);

    Boolean updateNotes(LearningNotes param);

    Page<LearningNotesPageReturnParam> getAllPage(LearningNotesPageSearchParam param);

    LearningNotes getOneNote(Long id);

    Page<LearningNotesPageReturnParam> getMyPage(LearningNotesPageSearchParam param);
    Page<LearningNotesPageReturnParam> getMyNotesTextbookCenter(LearningNotesPageSearchParam param);
    
    /**
     * 根据clientUuid获取笔记
     * @param clientUuid 客户端唯一标识
     * @return 笔记对象
     */
    LearningNotes getNoteByClientUuid(String clientUuid);
    
    /**
     * 删除客户端中已标记为删除(is_delete=1)且已同步(sync_status=1)的学习笔记
     * 此方法在数据同步成功后调用，清理已同步到服务端的已删除数据
     *
     * @return 删除的记录数
     */
    int deleteSyncedDeletedNotes();

    /**
     * 检查服务端是否存在具有指定clientUuid的批注和标注
     *
     * @param clientUuid 客户端唯一标识
     * @return true表示服务端存在该数据，false表示服务端不存在该数据
     */
    boolean checkExistOnServer(String clientUuid);
}