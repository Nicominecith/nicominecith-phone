package de.nicominecith.phone;

import java.math.BigDecimal;
import java.math.MathContext;

/** Kleiner Rechner für + - * / und Klammern. */
final class Calc {
    private final String s;
    private int i;

    private Calc(String s) { this.s = s.replace(" ", "").replace(',', '.'); }

    static String eval(String text) {
        Calc c = new Calc(text);
        BigDecimal value = c.sum();
        if (c.i != c.s.length()) throw new IllegalArgumentException();
        return value.stripTrailingZeros().toPlainString();
    }

    private boolean take(char ch) {
        if (i < s.length() && s.charAt(i) == ch) { i++; return true; }
        return false;
    }

    private BigDecimal sum() {
        BigDecimal v = product();
        while (true) {
            if (take('+')) v = v.add(product());
            else if (take('-')) v = v.subtract(product());
            else return v;
        }
    }

    private BigDecimal product() {
        BigDecimal v = value();
        while (true) {
            if (take('*')) v = v.multiply(value());
            else if (take('/')) v = v.divide(value(), MathContext.DECIMAL64);
            else return v;
        }
    }

    private BigDecimal value() {
        if (take('-')) return value().negate();
        if (take('(')) {
            BigDecimal v = sum();
            if (!take(')')) throw new IllegalArgumentException();
            return v;
        }
        int start = i;
        while (i < s.length() && (Character.isDigit(s.charAt(i)) || s.charAt(i) == '.')) i++;
        return new BigDecimal(s.substring(start, i));
    }
}
