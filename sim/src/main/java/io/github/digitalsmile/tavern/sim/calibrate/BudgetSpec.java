package io.github.digitalsmile.tavern.sim.calibrate;

import io.github.digitalsmile.tavern.ai.tree.Budget;

import java.util.Locale;

/// A [Budget] in a few letters, for the calibration's command line and its checkpoints (ADR 0107):
/// comma-separated fields, each a letter and its value, `i` iterations, `n` noise, `p` prior, `d` depth
/// (`r` for [Budget#ROUND]), `s` slip, `b` blunder; a field left out is [Budget#DEFAULT]'s. So
/// `i1500,d2,p0.4` is a 1,500-iteration search two turns deep. No time cap: the calibration counts
/// iterations.
public final class BudgetSpec {

    private BudgetSpec() {
    }

    /// The Budget `spec` stands for.
    ///
    /// @throws IllegalArgumentException when a field is unknown or its value broken
    public static Budget parse(String spec) {
        var budget = Budget.DEFAULT;
        for (var field : spec.split(",")) {
            var text = field.strip();
            if (text.length() < 2) {
                throw new IllegalArgumentException("a Budget field is a letter and a value: '" + field + "'");
            }
            var value = text.substring(1);
            try {
                budget = switch (text.charAt(0)) {
                    case 'i' -> budget.withIterations(Integer.parseInt(value));
                    case 'n' -> new Budget(budget.iterations(), Double.parseDouble(value), budget.prior(), budget.depth(),
                            budget.slip(), budget.blunder(), budget.timeCap());
                    case 'p' -> new Budget(budget.iterations(), budget.noise(), Double.parseDouble(value), budget.depth(),
                            budget.slip(), budget.blunder(), budget.timeCap());
                    case 'd' -> budget.withDepth(value.equals("r") ? Budget.ROUND : Integer.parseInt(value));
                    case 's' -> budget.withSlip(Double.parseDouble(value));
                    case 'b' -> budget.withBlunder(Double.parseDouble(value));
                    default -> throw new IllegalArgumentException("no Budget field '" + text.charAt(0) + "'");
                };
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("not a number in '" + field + "'", e);
            }
        }
        return budget;
    }

    /// `budget` written out, every field given.
    public static String format(Budget budget) {
        return String.format(Locale.ROOT, "i%d,n%s,p%s,d%s,s%s,b%s", budget.iterations(), number(budget.noise()),
                number(budget.prior()), budget.depth() == Budget.ROUND ? "r" : String.valueOf(budget.depth()),
                number(budget.slip()), number(budget.blunder()));
    }

    private static String number(double value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value);
    }
}
