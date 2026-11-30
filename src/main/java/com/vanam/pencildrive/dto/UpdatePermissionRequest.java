package com.vanam.pencildrive.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record UpdatePermissionRequest (

        @JsonProperty("permissionBits")
        @NotNull
        @Min(0)
        @Max(15)
        Integer bits) {
}
