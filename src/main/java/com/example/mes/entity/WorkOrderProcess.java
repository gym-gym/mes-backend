package com.example.mes.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("mes_work_order_process")
public class WorkOrderProcess {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long workOrderId;
    private Integer seqNo;
    private String processName;
    private String workstation;
    private Integer planQty;
    private Integer completedQty;
    private Integer status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
