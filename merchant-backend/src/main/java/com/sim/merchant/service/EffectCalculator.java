package com.sim.merchant.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

@Slf4j
@Component
public class EffectCalculator {

    private final ExpressionParser parser = new SpelExpressionParser();
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 执行事件公式计算
     * @param formulaJson effect_formula 的 JSON 字符串
     * @param variables 上下文变量
     * @return 计算结果 Map
     */
    public Map<String, Object> calculate(String formulaJson, Map<String, Object> variables) {
        try {
            @SuppressWarnings("unchecked")
            Map<String, String> formulas = objectMapper.readValue(formulaJson, Map.class);
            Map<String, Object> results = new HashMap<>();
            StandardEvaluationContext context = new StandardEvaluationContext();

            for (Map.Entry<String, Object> entry : variables.entrySet()) {
                context.setVariable(entry.getKey(), entry.getValue());
            }

            for (Map.Entry<String, String> formula : formulas.entrySet()) {
                // 2026-06-20 P3 修复：自动给变量名添加 # 前缀，兼容数据库中的无 # 公式
                String expr = addSharpPrefix(formula.getValue(), variables);
                Object value = parser.parseExpression(expr).getValue(context);
                results.put(formula.getKey(), value);
            }

            return results;
        } catch (Exception e) {
            log.error("事件公式解析失败: {} — 变量: {}", formulaJson, variables, e);
            Map<String, Object> fallback = new HashMap<>();
            fallback.put("stamina_cost", 0);
            fallback.put("money_gain", 0);
            return fallback;
        }
    }

    /** 将公式中的变量名替换为 #变量名，使其符合 SpEL 变量引用语法 */
    private String addSharpPrefix(String expr, Map<String, Object> variables) {
        String result = expr;
        for (String varName : variables.keySet()) {
            if (varName.length() >= 2) { // 跳过过短的键名避免误替换
                result = result.replaceAll("\\b" + Pattern.quote(varName) + "\\b", "#" + varName);
            }
        }
        return result;
    }
}
