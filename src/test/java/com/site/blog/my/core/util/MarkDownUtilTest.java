package com.site.blog.my.core.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link MarkDownUtil} 单元测试。
 * 验证文章内容的 Markdown -> HTML 转换，覆盖标题、强调、GFM 表格扩展及空值场景。
 */
class MarkDownUtilTest {

    @Test
    void mdToHtml_shouldRenderHeading() {
        String html = MarkDownUtil.mdToHtml("# Hello World");
        assertTrue(html.contains("<h1>"), "标题应被渲染为 <h1>，实际: " + html);
        assertTrue(html.contains("Hello World"));
    }

    @Test
    void mdToHtml_shouldRenderBoldEmphasis() {
        String html = MarkDownUtil.mdToHtml("这是 **加粗** 文本");
        assertTrue(html.contains("<strong>加粗</strong>"), "实际: " + html);
    }

    @Test
    void mdToHtml_shouldRenderGfmTable() {
        String markdown = "| 列A | 列B |\n| --- | --- |\n| 1 | 2 |";
        String html = MarkDownUtil.mdToHtml(markdown);
        // 依赖 commonmark-ext-gfm-tables 扩展
        assertTrue(html.contains("<table>"), "GFM 表格应被渲染为 <table>，实际: " + html);
        assertTrue(html.contains("<td>"));
    }

    @Test
    void mdToHtml_shouldReturnEmpty_whenInputNull() {
        assertEquals("", MarkDownUtil.mdToHtml(null));
    }

    @Test
    void mdToHtml_shouldReturnEmpty_whenInputEmpty() {
        assertEquals("", MarkDownUtil.mdToHtml(""));
    }

    @Test
    void mdToHtml_shouldReturnEmpty_whenInputBlank() {
        assertEquals("", MarkDownUtil.mdToHtml("   "));
    }
}
