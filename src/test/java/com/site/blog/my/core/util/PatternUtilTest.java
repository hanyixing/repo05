package com.site.blog.my.core.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("PatternUtil - 正则工具类测试")
class PatternUtilTest {

    // ===== validKeyword 测试 =====

    @Test
    @DisplayName("validKeyword - 纯英文返回true")
    void validKeyword_ValidEnglish() {
        assertThat(PatternUtil.validKeyword("hello")).isTrue();
    }

    @Test
    @DisplayName("validKeyword - 纯中文返回true")
    void validKeyword_ValidChinese() {
        assertThat(PatternUtil.validKeyword("你好世界")).isTrue();
    }

    @Test
    @DisplayName("validKeyword - 中英文数字混合返回true")
    void validKeyword_ValidMixed() {
        assertThat(PatternUtil.validKeyword("hello你好123")).isTrue();
    }

    @Test
    @DisplayName("validKeyword - 包含特殊字符返回false")
    void validKeyword_WithSpecialChars() {
        assertThat(PatternUtil.validKeyword("hello<script>")).isFalse();
    }

    @Test
    @DisplayName("validKeyword - 包含空格返回false")
    void validKeyword_WithSpaces() {
        assertThat(PatternUtil.validKeyword("hello world")).isFalse();
    }

    @Test
    @DisplayName("validKeyword - 包含标点符号返回false")
    void validKeyword_WithPunctuation() {
        assertThat(PatternUtil.validKeyword("hello,world")).isFalse();
    }

    @Test
    @DisplayName("validKeyword - 包含下划线返回false")
    void validKeyword_WithUnderscore() {
        assertThat(PatternUtil.validKeyword("hello_world")).isFalse();
    }

    @Test
    @DisplayName("validKeyword - 纯数字返回true")
    void validKeyword_PureDigits() {
        assertThat(PatternUtil.validKeyword("12345")).isTrue();
    }

    // ===== isEmail 测试 =====

    @Test
    @DisplayName("isEmail - 有效邮箱返回true")
    void isEmail_Valid() {
        assertThat(PatternUtil.isEmail("test@example.com")).isTrue();
    }

    @Test
    @DisplayName("isEmail - 无效邮箱返回false")
    void isEmail_Invalid() {
        assertThat(PatternUtil.isEmail("not-an-email")).isFalse();
    }

    @Test
    @DisplayName("isEmail - 缺少@返回false")
    void isEmail_MissingAt() {
        assertThat(PatternUtil.isEmail("testexample.com")).isFalse();
    }

    @Test
    @DisplayName("isEmail - 带子域名的邮箱返回true")
    void isEmail_WithSubdomain() {
        assertThat(PatternUtil.isEmail("user@mail.example.com")).isTrue();
    }

    // ===== isURL 测试 =====

    @Test
    @DisplayName("isURL - 有效HTTP URL返回true")
    void isURL_ValidHttp() {
        assertThat(PatternUtil.isURL("http://example.com")).isTrue();
    }

    @Test
    @DisplayName("isURL - 有效HTTPS URL返回true")
    void isURL_ValidHttps() {
        assertThat(PatternUtil.isURL("https://example.com/path")).isTrue();
    }

    @Test
    @DisplayName("isURL - 无效URL返回false")
    void isURL_Invalid() {
        assertThat(PatternUtil.isURL("not a url")).isFalse();
    }

    @Test
    @DisplayName("isURL - 缺少协议返回false")
    void isURL_MissingProtocol() {
        assertThat(PatternUtil.isURL("example.com")).isFalse();
    }

    @Test
    @DisplayName("isURL - 带查询参数的URL返回true")
    void isURL_WithQueryParams() {
        assertThat(PatternUtil.isURL("http://example.com/page?id=1")).isTrue();
    }
}
