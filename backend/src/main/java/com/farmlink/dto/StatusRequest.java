package com.farmlink.dto;

import com.farmlink.model.OrderStatus;
import jakarta.validation.constraints.NotNull;

public record StatusRequest(@NotNull(message = "Status is required") OrderStatus status) {}
