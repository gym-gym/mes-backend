package com.example.mes.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
public class WorkOrderCreateDTO {
    @NotNull(message = "产品ID不能为空")
    private Long productId;

    @NotNull(message = "计划数量不能为空")
    @Min(value = 1, message = "计划数量必须大于 0")
    private Integer planQty;

    private Integer priority;

    private LocalDate planStartDate;

    private LocalDate planEndDate;

    @NotEmpty(message = "工序不能为空")
    @Valid
    private List<ProcessDTO> processes;
}
