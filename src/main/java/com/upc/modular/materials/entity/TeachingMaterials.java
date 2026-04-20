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
@TableName("teaching_materials")
@ApiModel(value = "TeachingMaterials对象", description = "")
public class TeachingMaterials implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId("id")
    private Integer id;

    @TableField("name")
    private String name;

    @TableField("type")
    private String type;

    @TableField("is_public")
    private Boolean isPublic;

    @TableField("file_name")
    private String fileName;

    @TableField("file_size")
    private String fileSize;

    @TableField("file_path")
    private String filePath;

    @TableField("cover_image_path")
    private String coverImagePath;

    @TableField("qrcode_path")
    private String qrcodePath;

    @TableField(value = "add_datetime", fill = FieldFill.INSERT)
    private LocalDateTime addDatetime;

    @TableField(value = "operation_datetime", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime operationDatetime;

    @TableField(value = "creator", fill = FieldFill.INSERT)
    private Long creator;

    @TableField(value = "operator", fill = FieldFill.INSERT_UPDATE)
    private Long operator;

    @TableField("archive_file_path")
    private String archiveFilePath;


}
