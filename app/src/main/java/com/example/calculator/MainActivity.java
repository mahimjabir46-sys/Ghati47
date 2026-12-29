package com.example.calculator;

import android.os.Bundle;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import java.math.BigDecimal;
import java.math.MathContext;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends AppCompatActivity {
    private static final String OPS = "+−×÷";
    private String expr = "";
    private boolean justSolved = false;
    private TextView tvExpression, tvResult;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_main);
        tvExpression = findViewById(R.id.tvExpression);
        tvResult = findViewById(R.id.tvResult);
        bindKeys(findViewById(R.id.root));
        if (state != null) expr = state.getString("expr", "");
        refresh();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putString("expr", expr);
    }

    // Every button in the layout gets the same click listener
    private void bindKeys(View v) {
        if (v instanceof Button) {
            v.setOnClickListener(b -> {
                b.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                press(((Button) b).getText().toString());
            });
        } else if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) bindKeys(g.getChildAt(i));
        }
    }

    private void press(String key) {
        if (key.equals("=")) {
            String result = evaluate(expr);
            if (result == null) {
                if (!expr.isEmpty()) tvResult.setText("হিসাবটি সঠিক নয়");
                return;
            }
            expr = result;
            justSolved = true;
            refresh();
            return;
        }
        if (key.equals("C")) {
            expr = "";
        } else if (key.equals("⌫")) {
            if (!expr.isEmpty()) expr = expr.substring(0, expr.length() - 1);
        } else if (OPS.contains(key)) {
            if (expr.isEmpty()) {
                if (key.equals("−")) expr = key;
            } else {
                if (OPS.indexOf(last()) >= 0) expr = expr.substring(0, expr.length() - 1);
                if (!expr.isEmpty() || key.equals("−")) expr += key;
            }
        } else if (key.equals("%")) {
            if (!expr.isEmpty() && Character.isDigit(last())) expr += key;
        } else {
            if (justSolved) expr = "";
            String number = expr.split("[+−×÷]", -1)[expr.split("[+−×÷]", -1).length - 1];
            if (number.endsWith("%")) return;
            if (key.equals(".")) {
                if (number.contains(".")) return;
                expr += number.isEmpty() ? "0." : ".";
            } else if (number.equals("0")) {
                if (!key.equals("0") && !key.equals("00")) expr = expr.substring(0, expr.length() - 1) + key;
            } else if (number.isEmpty() && key.equals("00")) {
                expr += "0";
            } else {
                expr += key;
            }
        }
        justSolved = false;
        refresh();
    }

    private char last() {
        return expr.charAt(expr.length() - 1);
    }

    private void refresh() {
        tvExpression.setText(expr.isEmpty() ? "0" : expr);
        String preview = expr.matches(".*[+×÷%].*|.+−.*") ? evaluate(expr) : null;
        tvResult.setText(preview == null ? "" : preview);
    }

    // Multiply and divide first, then add and subtract. Returns null if invalid.
    private String evaluate(String input) {
        Matcher m = Pattern.compile("(−?)(\\d+\\.?\\d*)(%?)([+−×÷]?)").matcher(input);
        List<BigDecimal> terms = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO, term = null;
        char mulOp = 0, addOp = '+';
        boolean percentOnly = false;
        int end = 0;
        try {
            while (end < input.length() && m.find(end) && m.start() == end) {
                BigDecimal n = new BigDecimal(m.group(2));
                if (!m.group(1).isEmpty()) n = n.negate();
                boolean pct = !m.group(3).isEmpty();
                if (pct) n = n.movePointLeft(2);
                if (term == null) {
                    term = n;
                    percentOnly = pct;
                } else {
                    term = mulOp == '×' ? term.multiply(n, MathContext.DECIMAL64)
                                       : term.divide(n, MathContext.DECIMAL64);
                    percentOnly = false;
                }
                end = m.end();
                char op = m.group(4).isEmpty() ? 0 : m.group(4).charAt(0);
                if (op == '×' || op == '÷') {
                    mulOp = op;
                    continue;
                }
                // 200+10% means 200 + 10% of 200
                if (percentOnly && !terms.isEmpty()) term = total.multiply(term);
                total = addOp == '+' ? total.add(term) : total.subtract(term);
                total = total.round(MathContext.DECIMAL64);
                terms.add(term);
                term = null;
                if (op != 0) addOp = op;
                if (op != 0 && end == input.length()) return null;
            }
        } catch (ArithmeticException e) {
            return null;
        }
        if (end != input.length() || terms.isEmpty() || term != null) return null;
        String out = total.signum() == 0 ? "0" : total.stripTrailingZeros().toPlainString();
        return out.replace('-', '−');
    }
}
