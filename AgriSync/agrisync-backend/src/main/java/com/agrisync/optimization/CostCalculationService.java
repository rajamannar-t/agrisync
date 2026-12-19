package com.agrisync.optimization;

import com.agrisync.dto.Dto.CostBreakdownDto;
import com.agrisync.dto.Dto.RouteEstimateResponse;
import com.agrisync.entity.Machinery;
import com.agrisync.entity.PricingType;
import com.agrisync.exception.BadRequestException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Exact BigDecimal cost calculation service. Never uses floating-point arithmetic for currency.
 */
@Service
public class CostCalculationService {
    private static final BigDecimal TWO = new BigDecimal("2");
    private final String transportBillingMode;

    public CostCalculationService(@Value("${agrisync.pricing.transport-billing-mode:ROUND_TRIP}") String transportBillingMode) {
        this.transportBillingMode = "ONE_WAY".equalsIgnoreCase(transportBillingMode) ? "ONE_WAY" : "ROUND_TRIP";
    }

    public String getTransportBillingMode() {
        return transportBillingMode;
    }

    public CostBreakdownDto calculate(
            Machinery machinery,
            RouteEstimateResponse route,
            BigDecimal durationHours,
            BigDecimal durationDays,
            BigDecimal landSizeAcres,
            BigDecimal additionalCharges) {

        BigDecimal unitPrice = scaleMoney(machinery.getPrice());
        BigDecimal units;
        String unitLabel;

        switch (machinery.getPricingType()) {
            case PER_HOUR -> {
                if (durationHours == null || durationHours.compareTo(BigDecimal.ZERO) <= 0) {
                    throw new BadRequestException("Duration in hours must be greater than 0 for hourly pricing.");
                }
                units = durationHours.setScale(2, RoundingMode.HALF_UP);
                unitLabel = "hours";
            }
            case PER_DAY -> {
                if (durationDays == null || durationDays.compareTo(BigDecimal.ZERO) <= 0) {
                    throw new BadRequestException("Duration in days must be greater than 0 for daily pricing.");
                }
                units = durationDays.setScale(2, RoundingMode.HALF_UP);
                unitLabel = "days";
            }
            case PER_ACRE -> {
                if (landSizeAcres == null || landSizeAcres.compareTo(BigDecimal.ZERO) <= 0) {
                    throw new BadRequestException("Land size in acres must be greater than 0 for per-acre pricing.");
                }
                units = landSizeAcres.setScale(2, RoundingMode.HALF_UP);
                unitLabel = "acres";
            }
            default -> throw new BadRequestException("Unsupported pricing type.");
        }

        BigDecimal baseCost = scaleMoney(unitPrice.multiply(units));
        BigDecimal roadKm = route.distanceKm().setScale(3, RoundingMode.HALF_UP);
        BigDecimal billableDistanceKm = "ROUND_TRIP".equals(transportBillingMode)
                ? roadKm.multiply(TWO).setScale(3, RoundingMode.HALF_UP)
                : roadKm;

        BigDecimal perKm = scaleMoney(machinery.getTransportChargePerKm());
        BigDecimal transportCost = scaleMoney(billableDistanceKm.multiply(perKm));
        BigDecimal extra = additionalCharges == null ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                : scaleMoney(additionalCharges.max(BigDecimal.ZERO));
        BigDecimal totalCost = scaleMoney(baseCost.add(transportCost).add(extra));

        String operatorArrangement = machinery.isOperatorIncluded()
                ? "Included — provided by the machinery owner."
                : "Not included — arranged by the farmer (or confirm directly with owner before dispatch).";
        String fuelArrangement = machinery.isFuelIncluded()
                ? "Included — provided by the machinery owner."
                : "Not included — farmer arranges diesel/fuel at the field.";

        return new CostBreakdownDto(
                machinery.getId(),
                machinery.getName(),
                machinery.getPricingType(),
                unitPrice,
                units,
                unitLabel,
                baseCost,
                roadKm,
                billableDistanceKm,
                transportBillingMode,
                perKm,
                transportCost,
                extra,
                totalCost,
                machinery.isOperatorIncluded(),
                operatorArrangement,
                machinery.isFuelIncluded(),
                fuelArrangement,
                route.approximate(),
                route.provider(),
                route.disclaimer(),
                route.durationMinutes()
        );
    }

    public BigDecimal scaleMoney(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal deriveDefaultDurationHours(Machinery machinery, BigDecimal hours, BigDecimal days, BigDecimal acres) {
        if (hours != null && hours.compareTo(BigDecimal.ZERO) > 0) return hours;
        if (machinery.getPricingType() == PricingType.PER_DAY && days != null) {
            return days.multiply(BigDecimal.valueOf(8));
        }
        if (acres != null) {
            return acres.multiply(machinery.getCategory().getDefaultHoursPerAcre());
        }
        return BigDecimal.ONE;
    }
}
