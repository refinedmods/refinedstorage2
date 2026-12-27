package com.refinedmods.refinedstorage.common.support.amount;

import java.math.BigDecimal;
import java.util.Optional;

import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

public class LongAmountOperations implements AmountOperations<Long> {
    public static final AmountOperations<Long> INSTANCE = new LongAmountOperations();

    private LongAmountOperations() {
    }

    @Override
    public String format(final Long value) {
        return String.valueOf(value);
    }

    @Override
    public Optional<Long> parse(final String value) {
        return AmountExpressionParser.parse(value).flatMap(LongAmountOperations::toLong);
    }

    private static Optional<Long> toLong(final BigDecimal value) {
        try {
            return Optional.of(value.longValueExact());
        } catch (final ArithmeticException e) {
            return Optional.empty();
        }
    }

    @Override
    public Optional<Long> validate(final Long amount,
                                   @Nullable final Long minAmount,
                                   @Nullable final Long maxAmount) {
        final boolean minBoundOk = minAmount == null || amount >= minAmount;
        final boolean maxBoundOk = maxAmount == null || amount <= maxAmount;
        return minBoundOk && maxBoundOk ? Optional.of(amount) : Optional.empty();
    }

    @Override
    public Long changeAmount(@Nullable final Long current,
                             final int delta,
                             @Nullable final Long minAmount,
                             @Nullable final Long maxAmount) {
        final long correctedMinAmount = minAmount == null ? Long.MIN_VALUE : minAmount;
        final long correctedMaxAmount = maxAmount == null ? Long.MAX_VALUE : maxAmount;
        if (current == null) {
            return Mth.clamp(delta, correctedMinAmount, correctedMaxAmount);
        }
        return Mth.clamp(current + delta, correctedMinAmount, correctedMaxAmount);
    }
}
