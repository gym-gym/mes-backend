package com.example.mes.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class ReportCreateDTO {
    @NotBlank(message = "报工单号不能为空")
    private String reportNo;

    @NotNull(message = "工单ID不能为空")
    private Long workOrderId;

    @NotNull(message = "工序ID不能为空")
    private Long processId;

    private Long equipmentId;

    @NotNull(message = "报工数量不能为空")
    @Min(value = 1, message = "报工数量必须大于 0")
    private Integer totalQty;

    @NotNull(message = "良品数量不能为空")
    @Min(value = 0, message = "良品数量不能为负数")
    private Integer goodQty;

    @NotNull(message = "不良品数量不能为空")
    @Min(value = 0, message = "不良品数量不能为负数")
    private Integer defectQty;

    private BigDecimal workHours;

    private LocalDateTime reportTime;

    private String remark;
}
