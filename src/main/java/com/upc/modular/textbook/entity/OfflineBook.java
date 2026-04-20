package com.upc.modular.textbook.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 离线教材包实体类
 * 用于存储导入的离线教材包信息
 */
@Data
@Accessors(chain = true)
@TableName("offline_book")
@ApiModel(value = "OfflineBook对象", description = "离线教材包")
public class OfflineBook implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("主键")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @ApiModelProperty("教材名称")
    @TableField("book_name")
    private String bookName;

    @ApiModelProperty("解压后的存储路径")
    @TableField("import_path")
    private String importPath;

    @ApiModelProperty("index.html的访问URL")
    @TableField("index_url")
    private String indexUrl;

    @ApiModelProperty("封面图片路径")
    @TableField("cover_image")
    private String coverImage;

    @ApiModelProperty("作者名称")
    @TableField("author_name")
    private String authorName;

    @ApiModelProperty("教材简介")
    @TableField("description")
    private String description;

    @ApiModelProperty("导入时间")
    @TableField(value = "import_time", fill = FieldFill.INSERT)
    private LocalDateTime importTime;

    @ApiModelProperty("导入用户ID")
    @TableField("user_id")
    private Long userId;

    @ApiModelProperty("是否删除（0：未删除；1：已删除）")
    @TableField("is_delete")
    private Integer isDelete;
}
