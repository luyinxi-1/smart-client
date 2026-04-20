package com.upc.modular.textbook.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

/**
 * <p>
 *
 * </p>
 *
 * @author JM
 * @since 2025-10-29
 */
@Data
@Accessors(chain = true)
@TableName("material_push")
@ApiModel(value = "MaterialPush对象", description = "")
public class MaterialPush {
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("主键，资料唯一标识")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    // 新增字段：保存服务端原始的 id
    private Long materialPushId;

    @ApiModelProperty("推送资料的名称")
    @TableField("name")
    private String name;

    @ApiModelProperty("推送资料的类型（如思想政治理论文章、时事政治解读等）")
    @TableField("type")
    private String type;

    @ApiModelProperty("推送资料的简介")
    @TableField("introduction")
    private String introduction;

    @ApiModelProperty("推送资料的详细内容")
    @TableField("content")
    private String content;

    @ApiModelProperty("关联教材id，对应教材主表")
    @TableField("textbook_id")
    private Long textbookId;

    @ApiModelProperty("关联教材目录id，对应教材目录表")
    @TableField("textbook_catalog_id")
    private Long textbookCatalogId;

    @ApiModelProperty("创建人（推送资料创建者）")
    @TableField(value = "creator", fill = FieldFill.INSERT)
    private Long creator;

    @ApiModelProperty("创建时间")
    @TableField(value = "add_datetime", fill = FieldFill.INSERT)
    private LocalDateTime addDatetime;

    @ApiModelProperty("操作人（最近操作该资料的用户）")
    @TableField(value = "operator", fill = FieldFill.UPDATE)
    private Long operator;

    @ApiModelProperty("操作时间")
    @TableField(value = "operation_datetime", fill = FieldFill.UPDATE)
    private LocalDateTime operationDatetime;

    @ApiModelProperty("教材创建人姓名")
    @TableField(value = "nickname")
    private String nickname;

    @ApiModelProperty("关联教材名称")
    @TableField(value = "textbook_catalog_name")
    private String textbookCatalogName;

    @TableField(exist = false)
    private Integer fileCount;


}
