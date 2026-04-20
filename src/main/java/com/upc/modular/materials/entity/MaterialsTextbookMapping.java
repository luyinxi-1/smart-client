package com.upc.modular.materials.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 
 * </p>
 *
 * @author xxx
 * @since 2025-11-30
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("materials_textbook_mapping")
@ApiModel(value = "MaterialsTextbookMapping对象", description = "")
public class MaterialsTextbookMapping implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId("id")
    private Integer id;

    @TableField("material_id")
    private Integer materialId;

    @TableField("textbook_id")
    private Integer textbookId;

    @TableField("chapter_name")
    private String chapterName;

    @TableField(value = "add_datetime", fill = FieldFill.INSERT)
    private LocalDateTime addDatetime;

    @TableField("view_count")
    private Integer viewCount;

    @TableField("download_count")
    private Integer downloadCount;

    @TableField(value = "creator", fill = FieldFill.INSERT)
    private Long creator;

//    @TableField(value = "operator", fill = FieldFill.INSERT_UPDATE)
    private Long operator;

    @TableField(value = "operation_datetime", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime operationDatetime;

    @TableField("chapter_id")
    private Integer chapterId;

    @TableField("chapter_id2")
    private Integer chapterId2;


}
