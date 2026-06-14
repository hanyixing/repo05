package com.site.blog.my.core.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("MarkDownUtil - Markdown转HTML工具测试")
class MarkDownUtilTest {

    @Test
    @DisplayName("mdToHtml - null输入返回空字符串")
    void mdToHtml_NullInput() {
        String result = MarkDownUtil.mdToHtml(null);
        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("mdToHtml - 空字符串返回空字符串")
    void mdToHtml_EmptyString() {
        String result = MarkDownUtil.mdToHtml("");
        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("mdToHtml - 标题转换为h1标签")
    void mdToHtml_Heading() {
        String result = MarkDownUtil.mdToHtml("# Hello");
        assertThat(result).contains("<h1>Hello</h1>");
    }

    @Test
    @DisplayName("mdToHtml - 粗体转换为strong标签")
    void mdToHtml_Bold() {
        String result = MarkDownUtil.mdToHtml("**bold**");
        assertThat(result).contains("<strong>bold</strong>");
    }

    @Test
    @DisplayName("mdToHtml - 斜体转换为em标签")
    void mdToHtml_Italic() {
        String result = MarkDownUtil.mdToHtml("*italic*");
        assertThat(result).contains("<em>italic</em>");
    }

    @Test
    @DisplayName("mdToHtml - 代码块转换为code标签")
    void mdToHtml_CodeBlock() {
        String result = MarkDownUtil.mdToHtml("```\nint x = 1;\n```");
        assertThat(result).contains("<code>");
        assertThat(result).contains("int x = 1;");
    }

    @Test
    @DisplayName("mdToHtml - 链接转换为a标签")
    void mdToHtml_Link() {
        String result = MarkDownUtil.mdToHtml("[text](http://example.com)");
        assertThat(result).contains("<a href=\"http://example.com\">text</a>");
    }

    @Test
    @DisplayName("mdToHtml - GFM表格转换为table标签")
    void mdToHtml_GfmTable() {
        String md = "| H1 | H2 |\n|---|---|\n| a | b |";
        String result = MarkDownUtil.mdToHtml(md);
        assertThat(result).contains("<table>");
        assertThat(result).contains("<th>H1</th>");
        assertThat(result).contains("<td>a</td>");
    }

    @Test
    @DisplayName("mdToHtml - 混合内容正确转换")
    void mdToHtml_MixedContent() {
        String md = "# Title\n\nSome paragraph.\n\n```\ncode\n```";
        String result = MarkDownUtil.mdToHtml(md);
        assertThat(result).contains("<h1>Title</h1>");
        assertThat(result).contains("<p>Some paragraph.</p>");
        assertThat(result).contains("<code>");
    }

    @Test
    @DisplayName("mdToHtml - 原始HTML标签被直接传递(Commonmark默认行为)")
    void mdToHtml_HtmlPassthrough() {
        // Commonmark库默认不转义原始HTML标签，而是直接传递
        String result = MarkDownUtil.mdToHtml("<div>raw html</div>");
        assertThat(result).contains("<div>raw html</div>");
    }

    @Test
    @DisplayName("mdToHtml - 无序列表转换为ul/li标签")
    void mdToHtml_UnorderedList() {
        String result = MarkDownUtil.mdToHtml("- item1\n- item2");
        assertThat(result).contains("<ul>");
        assertThat(result).contains("<li>item1</li>");
        assertThat(result).contains("<li>item2</li>");
    }

    @Test
    @DisplayName("mdToHtml - 纯文本被包装在p标签中")
    void mdToHtml_PlainText() {
        String result = MarkDownUtil.mdToHtml("Just plain text");
        assertThat(result).contains("Just plain text");
        assertThat(result).contains("<p>");
    }

    @Test
    @DisplayName("mdToHtml - 多个段落生成多个p标签")
    void mdToHtml_MultipleParagraphs() {
        String result = MarkDownUtil.mdToHtml("Para1\n\nPara2");
        assertThat(result).contains("<p>Para1</p>");
        assertThat(result).contains("<p>Para2</p>");
    }

    @Test
    @DisplayName("mdToHtml - 二级标题转换为h2标签")
    void mdToHtml_H2Heading() {
        String result = MarkDownUtil.mdToHtml("## SubTitle");
        assertThat(result).contains("<h2>SubTitle</h2>");
    }

    @Test
    @DisplayName("mdToHtml - 行内代码转换")
    void mdToHtml_InlineCode() {
        String result = MarkDownUtil.mdToHtml("Use `code` here");
        assertThat(result).contains("<code>code</code>");
    }
}
