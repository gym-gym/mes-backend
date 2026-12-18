package com.example.mes.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("mes_product")
public class Product {
    @TableId(type = IdType.AUTO)
    private Long id;
    @NotBlank(message = "产品编码不能为空")
    private String code;
    @NotBlank(message = "产品名称不能为空")
    private String name;
    private String spec;
    private String unit;
    private Integer status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
