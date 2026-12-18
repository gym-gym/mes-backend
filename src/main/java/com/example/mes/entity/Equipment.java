package com.example.mes.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("mes_equipment")
public class Equipment {
    @TableId(type = IdType.AUTO)
    private Long id;
    @NotBlank(message = "设备编码不能为空")
    private String code;
    @NotBlank(message = "设备名称不能为空")
    private String name;
    private String workshop;
    private Integer status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
