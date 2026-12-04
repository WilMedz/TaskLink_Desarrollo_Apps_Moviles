package com.tasklink.backend.audit;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AuditReason(@NotBlank @Size(max = 1000) String reason) {}
