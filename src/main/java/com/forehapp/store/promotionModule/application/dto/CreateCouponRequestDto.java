package com.forehapp.store.promotionModule.application.dto;

import com.forehapp.store.promotionModule.domain.model.DiscountType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CreateCouponRequestDto(
        @NotBlank @Size(max = 50) String code,
        @Size(max = 255) String description,
        @NotNull DiscountType discountType,
        @DecimalMin("0.01") BigDecimal discountValue,
        @DecimalMin("0.0") BigDecimal minOrderAmount,
        @Min(1) Integer maxUses,
        @Min(1) Integer maxUsesPerUser, // null = no limit per buyer
        @NotNull LocalDate validFrom,
        LocalDate validUntil,
        Long assignedToProfileId,
        Long foundationId
) {}
