package com.raices.dto;

import com.raices.entity.BusinessRequestStatus;

public record BusinessRequestResultDto(Long id, BusinessRequestStatus status) {
}
