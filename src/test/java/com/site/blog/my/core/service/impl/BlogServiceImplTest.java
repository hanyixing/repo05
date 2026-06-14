package com.site.blog.my.core.service.impl;

import com.site.blog.my.core.controller.vo.BlogDetailVO;
import com.site.blog.my.core.dao.BlogCategoryMapper;
import com.site.blog.my.core.dao.BlogCommentMapper;
import com.site.blog.my.core.dao.BlogMapper;
import com.site.blog.my.core.dao.BlogTagMapper;
import com.site.blog.my.core.dao.BlogTagRelationMapper;
import com.site.blog.my.core.entity.Blog;
import com.site.blog.my.core.entity.BlogCategory;
import com.site.blog.my.core.entity.BlogTag;
import com.site.blog.my.core.util.PageQueryUtil;
import com.site.blog.my.core.util.PageResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link BlogServiceImpl} 单元测试。
 * 使用 Mockito 隔离 DAO 层，验证文章发布、更新、详情（含 Markdown 解析）等核心逻辑。
 */
@ExtendWith(MockitoExtension.class)
class BlogServiceImplTest {

    @Mock
    private BlogMapper blogMapper;
    @Mock
    private BlogCategoryMapper categoryMapper;
    @Mock
    private BlogTagMapper tagMapper;
    @Mock
    private BlogTagRelationMapper blogTagRelationMapper;
    @Mock
    private BlogCommentMapper blogCommentMapper;

    @InjectMocks
    private BlogServiceImpl blogService;

    private Blog buildBlog() {
        Blog blog = new Blog();
        blog.setBlogId(1L);
        blog.setBlogTitle("标题");
        blog.setBlogSubUrl("sub-url");
        blog.setBlogContent("# Title");
        blog.setBlogCoverImage("/cover.png");
        blog.setBlogCategoryId(1);
        blog.setBlogTags("java,spring");
        blog.setBlogStatus((byte) 1);
        blog.setBlogViews(0L);
        blog.setEnableComment((byte) 1);
        return blog;
    }

    private BlogCategory buildCategory() {
        BlogCategory category = new BlogCategory();
        category.setCategoryId(1);
        category.setCategoryName("技术");
        category.setCategoryIcon("/admin/dist/img/category/01.png");
        category.setCategoryRank(1);
        return category;
    }

    private PageQueryUtil buildPageUtil() {
        Map<String, Object> params = new HashMap<>();
        params.put("page", 1);
        params.put("limit", 10);
        return new PageQueryUtil(params);
    }

    @Test
    void saveBlog_shouldReturnSuccess_whenCategoryAndTagsValid() {
        Blog blog = buildBlog();
        BlogCategory category = buildCategory();
        BlogTag existingTag = new BlogTag();
        existingTag.setTagId(10);
        existingTag.setTagName("java");

        when(categoryMapper.selectByPrimaryKey(1)).thenReturn(category);
        when(blogMapper.insertSelective(blog)).thenReturn(1);
        when(tagMapper.selectByTagName("java")).thenReturn(existingTag);
        when(tagMapper.selectByTagName("spring")).thenReturn(null);
        when(tagMapper.batchInsertBlogTag(anyList())).thenReturn(1);
        when(categoryMapper.updateByPrimaryKeySelective(category)).thenReturn(1);
        when(blogTagRelationMapper.batchInsert(anyList())).thenReturn(1);

        String result = blogService.saveBlog(blog);

        assertEquals("success", result);
        // 分类排序值应被 +1 后回写
        assertEquals(2, category.getCategoryRank());
        verify(tagMapper).batchInsertBlogTag(anyList());
        verify(categoryMapper).updateByPrimaryKeySelective(category);
    }

    @Test
    void saveBlog_shouldReturnLimitMessage_whenMoreThanSixTags() {
        Blog blog = buildBlog();
        blog.setBlogTags("a,b,c,d,e,f,g");
        // 分类不存在 -> 走默认分类分支
        when(categoryMapper.selectByPrimaryKey(1)).thenReturn(null);

        String result = blogService.saveBlog(blog);

        assertEquals("标签数量限制为6", result);
        // 标签超限应在写库前返回
        verify(blogMapper, never()).insertSelective(blog);
    }

    @Test
    void saveBlog_shouldReturnFailMessage_whenInsertReturnsZero() {
        Blog blog = buildBlog();
        when(categoryMapper.selectByPrimaryKey(1)).thenReturn(null);
        when(blogMapper.insertSelective(blog)).thenReturn(0);

        String result = blogService.saveBlog(blog);

        assertEquals("保存失败", result);
    }

    @Test
    void updateBlog_shouldReturnNotExist_whenBlogMissing() {
        Blog blog = buildBlog();
        blog.setBlogId(99L);
        when(blogMapper.selectByPrimaryKey(99L)).thenReturn(null);

        assertEquals("数据不存在", blogService.updateBlog(blog));
    }

    @Test
    void updateBlog_shouldReturnLimitMessage_whenMoreThanSixTags() {
        Blog blog = buildBlog();
        blog.setBlogTags("a,b,c,d,e,f,g");
        when(blogMapper.selectByPrimaryKey(1L)).thenReturn(new Blog());
        when(categoryMapper.selectByPrimaryKey(1)).thenReturn(null);

        assertEquals("标签数量限制为6", blogService.updateBlog(blog));
    }

    @Test
    void updateBlog_shouldReturnSuccess_whenUpdatePersisted() {
        Blog blog = buildBlog();
        blog.setBlogTags("java");
        BlogCategory category = buildCategory();

        when(blogMapper.selectByPrimaryKey(1L)).thenReturn(new Blog());
        when(categoryMapper.selectByPrimaryKey(1)).thenReturn(category);
        when(tagMapper.selectByTagName("java")).thenReturn(null);
        when(tagMapper.batchInsertBlogTag(anyList())).thenReturn(1);
        when(categoryMapper.updateByPrimaryKeySelective(category)).thenReturn(1);
        when(blogMapper.updateByPrimaryKeySelective(org.mockito.ArgumentMatchers.any(Blog.class))).thenReturn(1);

        String result = blogService.updateBlog(blog);

        assertEquals("success", result);
        // 更新流程必须先删除旧的标签关系再重建
        verify(blogTagRelationMapper).deleteByBlogId(1L);
        verify(blogTagRelationMapper).batchInsert(anyList());
    }

    @Test
    void getBlogById_shouldReturnMapperResult() {
        Blog blog = buildBlog();
        when(blogMapper.selectByPrimaryKey(1L)).thenReturn(blog);

        assertSame(blog, blogService.getBlogById(1L));
    }

    @Test
    void deleteBatch_shouldReturnTrue_whenRowsAffected() {
        Integer[] ids = {1, 2, 3};
        when(blogMapper.deleteBatch(ids)).thenReturn(3);

        assertTrue(blogService.deleteBatch(ids));
    }

    @Test
    void deleteBatch_shouldReturnFalse_whenNoRowsAffected() {
        Integer[] ids = {1};
        when(blogMapper.deleteBatch(ids)).thenReturn(0);

        assertFalse(blogService.deleteBatch(ids));
    }

    @Test
    void getTotalBlogs_shouldDelegateToMapperWithNull() {
        when(blogMapper.getTotalBlogs(nullable(PageQueryUtil.class))).thenReturn(5);

        assertEquals(5, blogService.getTotalBlogs());
    }

    @Test
    void getBlogsPage_shouldWrapMapperResultsInPageResult() {
        PageQueryUtil pageUtil = buildPageUtil();
        when(blogMapper.findBlogList(pageUtil)).thenReturn(Collections.singletonList(buildBlog()));
        when(blogMapper.getTotalBlogs(pageUtil)).thenReturn(1);

        PageResult pageResult = blogService.getBlogsPage(pageUtil);

        assertNotNull(pageResult);
        assertEquals(1, pageResult.getTotalCount());
        assertEquals(1, pageResult.getList().size());
    }

    @Test
    void getBlogDetail_shouldConvertMarkdownAndCountComments_whenPublished() {
        Blog blog = buildBlog();
        BlogCategory category = buildCategory();

        when(blogMapper.selectByPrimaryKey(1L)).thenReturn(blog);
        when(blogMapper.updateByPrimaryKey(blog)).thenReturn(1);
        when(categoryMapper.selectByPrimaryKey(1)).thenReturn(category);
        when(blogCommentMapper.getTotalBlogComments(anyMap())).thenReturn(3);

        BlogDetailVO detail = blogService.getBlogDetail(1L);

        assertNotNull(detail);
        // Markdown 的 "# Title" 应被解析为 <h1>
        assertTrue(detail.getBlogContent().contains("<h1>"));
        assertEquals(3, detail.getCommentCount());
        assertEquals(2, detail.getBlogTags().size());
        // 详情访问应使浏览量 +1
        assertEquals(1L, blog.getBlogViews());
        verify(blogMapper, times(1)).updateByPrimaryKey(blog);
    }

    @Test
    void getBlogDetail_shouldReturnNull_whenNotPublished() {
        Blog blog = buildBlog();
        blog.setBlogStatus((byte) 0);
        when(blogMapper.selectByPrimaryKey(1L)).thenReturn(blog);

        assertNull(blogService.getBlogDetail(1L));
        // 未发布文章不应增加浏览量
        verify(blogMapper, never()).updateByPrimaryKey(blog);
    }

    @Test
    void getBlogsPageByTag_shouldReturnNull_whenKeywordInvalid() {
        // 含空格/特殊字符的关键字无法通过校验
        assertNull(blogService.getBlogsPageByTag("bad name!", 1));
        verify(tagMapper, never()).selectByTagName(eq("bad name!"));
    }
}
