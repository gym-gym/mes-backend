package com.example.mes.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ProcessDTO {
    @NotBlank(message = "工序名称不能为空")
    private String processName;

    private String workstation;

    @Min(value = 1, message = "工序计划数量必须大于 0")
    private Integer planQty;
}
