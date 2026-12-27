package com.vigilanceai.data.dto;

import com.vigilanceai.data.entity.Outcome;
import com.vigilanceai.data.entity.Severity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record AdverseEventReportRequest(
        @NotBlank(message = "Case reference is required")
        String caseReference,

        @NotBlank(message = "Reaction is required")
        String reaction,

        String description,

        @NotNull(message = "Severity is required")
        Severity severity,

        Outcome outcome,

        Integer patientAge,

        String patientSex,

        LocalDate reportDate,

        String reporterRole,

        @NotNull(message = "drugId is required")
        Long drugId
) {
}
