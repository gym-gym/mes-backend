package com.example.mes.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("mes_report")
public class Report {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String reportNo;
    private Long workOrderId;
    private Long processId;
    private String operator;
    private Long equipmentId;
    private Integer totalQty;
    private Integer goodQty;
    private Integer defectQty;
    private BigDecimal workHours;
    private LocalDateTime reportTime;
    private String remark;
    private LocalDateTime createdAt;
}
