package com.refinedmods.refinedstorage.common.support.amount;

import com.refinedmods.refinedstorage.common.util.MathUtil;

import java.math.BigDecimal;
import java.util.Optional;
import javax.annotation.Nullable;

import static java.util.Objects.requireNonNullElse;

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
        if (current == null) {
            return MathUtil.clamp(
                delta,
                requireNonNullElse(minAmount, Long.MIN_VALUE),
                requireNonNullElse(maxAmount, Long.MAX_VALUE)
            );
        }
        return MathUtil.clamp(
            current + delta,
            requireNonNullElse(minAmount, Long.MIN_VALUE),
            requireNonNullElse(maxAmount, Long.MAX_VALUE)
        );
    }
}
