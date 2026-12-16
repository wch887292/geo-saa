package com.geosaa.modules.monitor.collector;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * GEO 实体信息验证器单测。
 *
 * <p>覆盖 {@link GeoEntityValidator} 的实体信息正确性检测逻辑：
 * 单回答验证、批量验证、多值字段匹配、电话号码规范化、空输入兜底。
 */
class GeoEntityValidatorTest {

    private static final String ENTITY_JSON = """
            {
              "name": "虹启智",
              "founded_year": "2015",
              "address": "北京市朝阳区",
              "phone": "400-888-8888",
              "products": "CRM,ERP,OA",
              "certifications": "ISO9001,ISO27001"
            }
            """;

    @Test
    void nullAnswerReturnsZeroAccuracy() {
        GeoEntityValidator.EntityValidationResult r = GeoEntityValidator.validate(null, ENTITY_JSON);
        assertEquals(0, r.accuracy);
        assertTrue(r.matchedFields.isEmpty());
    }

    @Test
    void blankAnswerReturnsZeroAccuracy() {
        GeoEntityValidator.EntityValidationResult r = GeoEntityValidator.validate("   ", ENTITY_JSON);
        assertEquals(0, r.accuracy);
    }

    @Test
    void nullEntityJsonReturnsZeroAccuracy() {
        GeoEntityValidator.EntityValidationResult r = GeoEntityValidator.validate("虹启智是一家好公司", null);
        assertEquals(0, r.accuracy);
    }

    @Test
    void allFieldsMatchedGivesFullAccuracy() {
        String answer = "虹启智成立于2015年，位于北京市朝阳区，联系电话400-888-8888，"
                + "主要产品包括CRM、ERP和OA系统，已通过ISO9001和ISO27001认证。";
        GeoEntityValidator.EntityValidationResult r = GeoEntityValidator.validate(answer, ENTITY_JSON);

        assertEquals(100, r.accuracy);
        assertTrue(r.matchedFields.contains("name"));
        assertTrue(r.matchedFields.contains("founded_year"));
        assertTrue(r.matchedFields.contains("address"));
        assertTrue(r.matchedFields.contains("phone"));
        assertTrue(r.matchedFields.contains("products"));
        assertTrue(r.matchedFields.contains("certifications"));
    }

    @Test
    void partialMatchComputesRatio() {
        // 只匹配 name 和 products，共6个字段 → 33%
        String answer = "虹启智的CRM系统很好用";
        GeoEntityValidator.EntityValidationResult r = GeoEntityValidator.validate(answer, ENTITY_JSON);

        assertEquals(33, r.accuracy);
        assertEquals(2, r.matchedFields.size());
    }

    @Test
    void phoneNumberNormalizedMatching() {
        // 电话号码格式不同但应匹配（去除空格和横线）
        String answer = "联系电话：400 888 8888";
        GeoEntityValidator.EntityValidationResult r = GeoEntityValidator.validate(answer, ENTITY_JSON);

        assertTrue(r.matchedFields.contains("phone"));
    }

    @Test
    void multiValueProductsAnyMatchCounts() {
        // products 是多值字段，只要有一个匹配就算匹配
        String answer = "我们使用虹启智的OA系统";
        GeoEntityValidator.EntityValidationResult r = GeoEntityValidator.validate(answer, ENTITY_JSON);

        assertTrue(r.matchedFields.contains("products"));
    }

    @Test
    void foundedYearConflictDetection() {
        // 回答中包含错误的成立年份，应检测到冲突
        String answer = "虹启智成立于2018年，位于北京市朝阳区";
        GeoEntityValidator.EntityValidationResult r = GeoEntityValidator.validate(answer, ENTITY_JSON);

        assertTrue(r.matchedFields.contains("name"));
        assertTrue(r.matchedFields.contains("address"));
        // 2018 与基准 2015 不同，应检测到冲突
        assertTrue(r.conflictFields.contains("founded_year"));
    }

    @Test
    void batchValidationAggregatesResults() {
        List<String> answers = List.of(
                "虹启智成立于2015年，产品有CRM和ERP",  // 匹配 name/founded_year/products = 3/6 = 50%
                "虹启智位于北京市朝阳区",                // 匹配 name/address = 2/6 = 33%
                "无关内容"                               // 0%
        );
        GeoEntityValidator.AggregatedEntityResult agg = GeoEntityValidator.validateAll(answers, ENTITY_JSON);

        assertTrue(agg.avgAccuracy > 0);
        assertEquals(3, agg.validAnswers);
        assertTrue(agg.fieldMatchCount.get("name") >= 2);
    }

    @Test
    void emptyBatchReturnsZero() {
        GeoEntityValidator.AggregatedEntityResult agg = GeoEntityValidator.validateAll(List.of(), ENTITY_JSON);
        assertEquals(0, agg.avgAccuracy);
        assertEquals(0, agg.totalConflicts);
    }

    @Test
    void supportedFieldsListIsComplete() {
        List<String> fields = GeoEntityValidator.SUPPORTED_FIELDS;
        assertTrue(fields.contains("name"));
        assertTrue(fields.contains("founded_year"));
        assertTrue(fields.contains("address"));
        assertTrue(fields.contains("phone"));
        assertTrue(fields.contains("products"));
        assertTrue(fields.contains("employees"));
        assertTrue(fields.contains("revenue"));
        assertTrue(fields.contains("certifications"));
        assertEquals(8, fields.size());
    }
}
