package com.site.blog.my.core.service;

import com.site.blog.my.core.controller.vo.BlogDetailVO;
import com.site.blog.my.core.controller.vo.BlogListVO;
import com.site.blog.my.core.controller.vo.SimpleBlogListVO;
import com.site.blog.my.core.dao.*;
import com.site.blog.my.core.entity.*;
import com.site.blog.my.core.service.impl.BlogServiceImpl;
import com.site.blog.my.core.util.MarkDownUtil;
import com.site.blog.my.core.util.PageQueryUtil;
import com.site.blog.my.core.util.PageResult;
import com.site.blog.my.core.util.PatternUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("BlogServiceImpl - 博客服务测试")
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

    // ===== 辅助方法 =====

    private Blog buildBlog(Long id, String title, String content, Integer categoryId, String tags) {
        Blog blog = new Blog();
        blog.setBlogId(id);
        blog.setBlogTitle(title);
        blog.setBlogSubUrl(title.toLowerCase().replace(" ", "-"));
        blog.setBlogContent(content);
        blog.setBlogCategoryId(categoryId);
        blog.setBlogTags(tags);
        blog.setBlogStatus((byte) 1);
        blog.setBlogViews(0L);
        blog.setEnableComment((byte) 1);
        blog.setIsDeleted((byte) 0);
        blog.setBlogCoverImage("/img/cover.png");
        return blog;
    }

    private BlogCategory buildCategory(Integer id, String name, String icon, Integer rank) {
        BlogCategory category = new BlogCategory();
        category.setCategoryId(id);
        category.setCategoryName(name);
        category.setCategoryIcon(icon);
        category.setCategoryRank(rank);
        return category;
    }

    private BlogTag buildTag(Integer id, String name) {
        BlogTag tag = new BlogTag();
        tag.setTagId(id);
        tag.setTagName(name);
        return tag;
    }

    private PageQueryUtil buildPageUtil(int page, int limit) {
        Map<String, Object> params = new HashMap<>();
        params.put("page", page);
        params.put("limit", limit);
        return new PageQueryUtil(params);
    }

    // ===== saveBlog 测试 =====

    @Test
    @DisplayName("saveBlog - 新标签保存成功")
    void saveBlog_Success_NewTags() {
        Blog blog = buildBlog(null, "Test Blog", "# Hello", 1, "java,spring");
        BlogCategory category = buildCategory(1, "技术", "/img/tech.png", 0);
        when(categoryMapper.selectByPrimaryKey(1)).thenReturn(category);
        when(blogMapper.insertSelective(any(Blog.class))).thenAnswer(invocation -> {
            Blog b = invocation.getArgument(0);
            b.setBlogId(100L);
            return 1;
        });
        when(tagMapper.selectByTagName("java")).thenReturn(null);
        when(tagMapper.selectByTagName("spring")).thenReturn(null);
        when(tagMapper.batchInsertBlogTag(anyList())).thenAnswer(invocation -> {
            List<BlogTag> tags = invocation.getArgument(0);
            for (int i = 0; i < tags.size(); i++) {
                tags.get(i).setTagId(i + 1);
            }
            return tags.size();
        });
        when(categoryMapper.updateByPrimaryKeySelective(any(BlogCategory.class))).thenReturn(1);
        when(blogTagRelationMapper.batchInsert(anyList())).thenReturn(2);

        String result = blogService.saveBlog(blog);

        assertThat(result).isEqualTo("success");
        verify(blogMapper).insertSelective(blog);
        verify(tagMapper).batchInsertBlogTag(anyList());
        verify(blogTagRelationMapper).batchInsert(anyList());
    }

    @Test
    @DisplayName("saveBlog - 已有标签不重复插入")
    void saveBlog_Success_ExistingTags() {
        Blog blog = buildBlog(null, "Test Blog", "# Hello", 1, "java,spring");
        BlogCategory category = buildCategory(1, "技术", "/img/tech.png", 0);
        when(categoryMapper.selectByPrimaryKey(1)).thenReturn(category);
        when(blogMapper.insertSelective(any(Blog.class))).thenAnswer(invocation -> {
            Blog b = invocation.getArgument(0);
            b.setBlogId(100L);
            return 1;
        });
        BlogTag existingJava = buildTag(10, "java");
        BlogTag existingSpring = buildTag(20, "spring");
        when(tagMapper.selectByTagName("java")).thenReturn(existingJava);
        when(tagMapper.selectByTagName("spring")).thenReturn(existingSpring);
        when(categoryMapper.updateByPrimaryKeySelective(any(BlogCategory.class))).thenReturn(1);
        when(blogTagRelationMapper.batchInsert(anyList())).thenReturn(2);

        String result = blogService.saveBlog(blog);

        assertThat(result).isEqualTo("success");
        verify(tagMapper, never()).batchInsertBlogTag(anyList());
    }

    @Test
    @DisplayName("saveBlog - 混合标签(部分已存在)")
    void saveBlog_Success_MixedTags() {
        Blog blog = buildBlog(null, "Test Blog", "# Hello", 1, "java,spring,mybatis");
        BlogCategory category = buildCategory(1, "技术", "/img/tech.png", 0);
        when(categoryMapper.selectByPrimaryKey(1)).thenReturn(category);
        when(blogMapper.insertSelective(any(Blog.class))).thenAnswer(invocation -> {
            invocation.<Blog>getArgument(0).setBlogId(100L);
            return 1;
        });
        BlogTag existingJava = buildTag(10, "java");
        when(tagMapper.selectByTagName("java")).thenReturn(existingJava);
        when(tagMapper.selectByTagName("spring")).thenReturn(null);
        when(tagMapper.selectByTagName("mybatis")).thenReturn(null);
        when(tagMapper.batchInsertBlogTag(anyList())).thenAnswer(invocation -> {
            List<BlogTag> tags = invocation.getArgument(0);
            for (int i = 0; i < tags.size(); i++) {
                tags.get(i).setTagId(20 + i);
            }
            return tags.size();
        });
        when(categoryMapper.updateByPrimaryKeySelective(any(BlogCategory.class))).thenReturn(1);
        when(blogTagRelationMapper.batchInsert(anyList())).thenReturn(3);

        String result = blogService.saveBlog(blog);

        assertThat(result).isEqualTo("success");
        verify(tagMapper).batchInsertBlogTag(argThat(list -> list.size() == 2));
    }

    @Test
    @DisplayName("saveBlog - 标签超过6个返回错误")
    void saveBlog_TagsExceedMax() {
        Blog blog = buildBlog(null, "Test", "# Hello", 1, "a,b,c,d,e,f,g");
        BlogCategory category = buildCategory(1, "技术", "/img/tech.png", 0);
        when(categoryMapper.selectByPrimaryKey(1)).thenReturn(category);

        String result = blogService.saveBlog(blog);

        assertThat(result).isEqualTo("标签数量限制为6");
        verify(blogMapper, never()).insertSelective(any());
    }

    @Test
    @DisplayName("saveBlog - 恰好6个标签保存成功")
    void saveBlog_ExactlySixTags() {
        Blog blog = buildBlog(null, "Test", "# Hello", 1, "a,b,c,d,e,f");
        BlogCategory category = buildCategory(1, "技术", "/img/tech.png", 0);
        when(categoryMapper.selectByPrimaryKey(1)).thenReturn(category);
        when(blogMapper.insertSelective(any(Blog.class))).thenAnswer(invocation -> {
            invocation.<Blog>getArgument(0).setBlogId(100L);
            return 1;
        });
        when(tagMapper.selectByTagName(anyString())).thenReturn(null);
        when(tagMapper.batchInsertBlogTag(anyList())).thenAnswer(invocation -> {
            List<BlogTag> tags = invocation.getArgument(0);
            for (int i = 0; i < tags.size(); i++) {
                tags.get(i).setTagId(i + 1);
            }
            return tags.size();
        });
        when(categoryMapper.updateByPrimaryKeySelective(any())).thenReturn(1);
        when(blogTagRelationMapper.batchInsert(anyList())).thenReturn(6);

        String result = blogService.saveBlog(blog);

        assertThat(result).isEqualTo("success");
    }

    @Test
    @DisplayName("saveBlog - 分类不存在时使用默认分类")
    void saveBlog_CategoryNotFound_DefaultUsed() {
        Blog blog = buildBlog(null, "Test Blog", "# Hello", 999, "java");
        when(categoryMapper.selectByPrimaryKey(999)).thenReturn(null);
        when(blogMapper.insertSelective(any(Blog.class))).thenAnswer(invocation -> {
            invocation.<Blog>getArgument(0).setBlogId(100L);
            return 1;
        });
        when(tagMapper.selectByTagName("java")).thenReturn(null);
        when(tagMapper.batchInsertBlogTag(anyList())).thenAnswer(invocation -> {
            List<BlogTag> tags = invocation.getArgument(0);
            tags.get(0).setTagId(1);
            return 1;
        });
        when(blogTagRelationMapper.batchInsert(anyList())).thenReturn(1);

        String result = blogService.saveBlog(blog);

        assertThat(result).isEqualTo("success");
        assertThat(blog.getBlogCategoryId()).isEqualTo(0);
        assertThat(blog.getBlogCategoryName()).isEqualTo("默认分类");
        verify(categoryMapper, never()).updateByPrimaryKeySelective(any());
    }

    @Test
    @DisplayName("saveBlog - 插入失败返回保存失败")
    void saveBlog_InsertFailed() {
        Blog blog = buildBlog(null, "Test Blog", "# Hello", 1, "java");
        BlogCategory category = buildCategory(1, "技术", "/img/tech.png", 0);
        when(categoryMapper.selectByPrimaryKey(1)).thenReturn(category);
        when(blogMapper.insertSelective(any(Blog.class))).thenReturn(0);

        String result = blogService.saveBlog(blog);

        assertThat(result).isEqualTo("保存失败");
    }

    // ===== updateBlog 测试 =====

    @Test
    @DisplayName("updateBlog - 更新成功")
    void updateBlog_Success() {
        Blog blog = buildBlog(100L, "Updated Title", "# Updated", 1, "java,spring");
        Blog existingBlog = buildBlog(100L, "Old Title", "# Old", 1, "java");
        BlogCategory category = buildCategory(1, "技术", "/img/tech.png", 5);
        when(blogMapper.selectByPrimaryKey(100L)).thenReturn(existingBlog);
        when(categoryMapper.selectByPrimaryKey(1)).thenReturn(category);
        when(tagMapper.selectByTagName("java")).thenReturn(buildTag(10, "java"));
        when(tagMapper.selectByTagName("spring")).thenReturn(null);
        when(tagMapper.batchInsertBlogTag(anyList())).thenAnswer(invocation -> {
            invocation.<List<BlogTag>>getArgument(0).get(0).setTagId(20);
            return 1;
        });
        when(categoryMapper.updateByPrimaryKeySelective(any())).thenReturn(1);
        when(blogTagRelationMapper.deleteByBlogId(100L)).thenReturn(1);
        when(blogTagRelationMapper.batchInsert(anyList())).thenReturn(2);
        when(blogMapper.updateByPrimaryKeySelective(any(Blog.class))).thenReturn(1);

        String result = blogService.updateBlog(blog);

        assertThat(result).isEqualTo("success");
        verify(blogTagRelationMapper).deleteByBlogId(100L);
        verify(blogMapper).updateByPrimaryKeySelective(any());
    }

    @Test
    @DisplayName("updateBlog - 博客不存在返回错误")
    void updateBlog_BlogNotFound() {
        Blog blog = buildBlog(999L, "Title", "content", 1, "java");
        when(blogMapper.selectByPrimaryKey(999L)).thenReturn(null);

        String result = blogService.updateBlog(blog);

        assertThat(result).isEqualTo("数据不存在");
        verify(blogMapper, never()).updateByPrimaryKeySelective(any());
    }

    @Test
    @DisplayName("updateBlog - 标签超过6个返回错误")
    void updateBlog_TagsExceedMax() {
        Blog blog = buildBlog(100L, "Title", "content", 1, "a,b,c,d,e,f,g");
        Blog existingBlog = buildBlog(100L, "Old", "old", 1, "a");
        when(blogMapper.selectByPrimaryKey(100L)).thenReturn(existingBlog);

        String result = blogService.updateBlog(blog);

        assertThat(result).isEqualTo("标签数量限制为6");
    }

    @Test
    @DisplayName("updateBlog - 分类不存在时使用默认分类")
    void updateBlog_CategoryNotFound() {
        Blog blog = buildBlog(100L, "Title", "# Content", 999, "java");
        Blog existingBlog = buildBlog(100L, "Old", "old", 1, "java");
        when(blogMapper.selectByPrimaryKey(100L)).thenReturn(existingBlog);
        when(categoryMapper.selectByPrimaryKey(999)).thenReturn(null);
        when(tagMapper.selectByTagName("java")).thenReturn(buildTag(10, "java"));
        when(blogTagRelationMapper.deleteByBlogId(100L)).thenReturn(1);
        when(blogTagRelationMapper.batchInsert(anyList())).thenReturn(1);
        when(blogMapper.updateByPrimaryKeySelective(any())).thenReturn(1);

        String result = blogService.updateBlog(blog);

        assertThat(result).isEqualTo("success");
        assertThat(existingBlog.getBlogCategoryId()).isEqualTo(0);
        assertThat(existingBlog.getBlogCategoryName()).isEqualTo("默认分类");
    }

    @Test
    @DisplayName("updateBlog - 更新失败返回修改失败")
    void updateBlog_UpdateFailed() {
        Blog blog = buildBlog(100L, "Title", "# Content", 1, "java");
        Blog existingBlog = buildBlog(100L, "Old", "old", 1, "java");
        BlogCategory category = buildCategory(1, "技术", "/img/tech.png", 0);
        when(blogMapper.selectByPrimaryKey(100L)).thenReturn(existingBlog);
        when(categoryMapper.selectByPrimaryKey(1)).thenReturn(category);
        when(tagMapper.selectByTagName("java")).thenReturn(buildTag(10, "java"));
        when(categoryMapper.updateByPrimaryKeySelective(any())).thenReturn(1);
        when(blogTagRelationMapper.deleteByBlogId(100L)).thenReturn(1);
        when(blogTagRelationMapper.batchInsert(anyList())).thenReturn(1);
        when(blogMapper.updateByPrimaryKeySelective(any())).thenReturn(0);

        String result = blogService.updateBlog(blog);

        assertThat(result).isEqualTo("修改失败");
    }

    // ===== getBlogDetail 测试 =====

    @Test
    @DisplayName("getBlogDetail - 获取详情成功并转换Markdown")
    void getBlogDetail_Success() {
        try (MockedStatic<MarkDownUtil> mockedMd = mockStatic(MarkDownUtil.class)) {
            Blog blog = buildBlog(1L, "Test Blog", "# Hello World", 1, "java,spring");
            blog.setBlogViews(10L);
            BlogCategory category = buildCategory(1, "技术", "/img/tech.png", 5);

            when(blogMapper.selectByPrimaryKey(1L)).thenReturn(blog);
            when(blogMapper.updateByPrimaryKey(any(Blog.class))).thenReturn(1);
            when(categoryMapper.selectByPrimaryKey(1)).thenReturn(category);
            when(blogCommentMapper.getTotalBlogComments(any(Map.class))).thenReturn(3);
            mockedMd.when(() -> MarkDownUtil.mdToHtml("# Hello World"))
                    .thenReturn("<h1>Hello World</h1>\n");

            BlogDetailVO result = blogService.getBlogDetail(1L);

            assertThat(result).isNotNull();
            assertThat(result.getBlogTitle()).isEqualTo("Test Blog");
            assertThat(result.getBlogContent()).isEqualTo("<h1>Hello World</h1>\n");
            assertThat(result.getBlogCategoryIcon()).isEqualTo("/img/tech.png");
            assertThat(result.getCommentCount()).isEqualTo(3);
            assertThat(result.getBlogTags()).containsExactly("java", "spring");
            mockedMd.verify(() -> MarkDownUtil.mdToHtml("# Hello World"));
        }
    }

    @Test
    @DisplayName("getBlogDetail - 浏览量+1验证")
    void getBlogDetail_ViewCountIncremented() {
        try (MockedStatic<MarkDownUtil> mockedMd = mockStatic(MarkDownUtil.class)) {
            Blog blog = buildBlog(1L, "Test", "content", 1, "java");
            blog.setBlogViews(50L);
            when(blogMapper.selectByPrimaryKey(1L)).thenReturn(blog);
            when(blogMapper.updateByPrimaryKey(any(Blog.class))).thenReturn(1);
            when(categoryMapper.selectByPrimaryKey(1)).thenReturn(buildCategory(1, "技术", "/img/tech.png", 0));
            when(blogCommentMapper.getTotalBlogComments(any(Map.class))).thenReturn(0);
            mockedMd.when(() -> MarkDownUtil.mdToHtml("content")).thenReturn("<p>content</p>\n");

            blogService.getBlogDetail(1L);

            assertThat(blog.getBlogViews()).isEqualTo(51L);
            verify(blogMapper).updateByPrimaryKey(blog);
        }
    }

    @Test
    @DisplayName("getBlogDetail - 博客不存在返回null")
    void getBlogDetail_BlogNotFound() {
        when(blogMapper.selectByPrimaryKey(999L)).thenReturn(null);

        BlogDetailVO result = blogService.getBlogDetail(999L);

        assertThat(result).isNull();
    }

    @Test
    @DisplayName("getBlogDetail - 未发布博客返回null")
    void getBlogDetail_BlogNotPublished() {
        Blog blog = buildBlog(1L, "Draft", "content", 1, "java");
        blog.setBlogStatus((byte) 0);
        when(blogMapper.selectByPrimaryKey(1L)).thenReturn(blog);

        BlogDetailVO result = blogService.getBlogDetail(1L);

        assertThat(result).isNull();
        verify(blogMapper, never()).updateByPrimaryKey(any());
    }

    @Test
    @DisplayName("getBlogDetail - 分类不存在时使用默认分类信息")
    void getBlogDetail_CategoryNotFound() {
        try (MockedStatic<MarkDownUtil> mockedMd = mockStatic(MarkDownUtil.class)) {
            Blog blog = buildBlog(1L, "Test", "content", 999, "java");
            when(blogMapper.selectByPrimaryKey(1L)).thenReturn(blog);
            when(blogMapper.updateByPrimaryKey(any())).thenReturn(1);
            when(categoryMapper.selectByPrimaryKey(999)).thenReturn(null);
            when(blogCommentMapper.getTotalBlogComments(any(Map.class))).thenReturn(0);
            mockedMd.when(() -> MarkDownUtil.mdToHtml("content")).thenReturn("<p>content</p>\n");

            BlogDetailVO result = blogService.getBlogDetail(1L);

            assertThat(result).isNotNull();
            assertThat(result.getBlogCategoryIcon()).isEqualTo("/admin/dist/img/category/00.png");
        }
    }

    @Test
    @DisplayName("getBlogDetail - 无标签时blogTags为null")
    void getBlogDetail_NoTags() {
        try (MockedStatic<MarkDownUtil> mockedMd = mockStatic(MarkDownUtil.class)) {
            Blog blog = buildBlog(1L, "Test", "content", 1, "");
            when(blogMapper.selectByPrimaryKey(1L)).thenReturn(blog);
            when(blogMapper.updateByPrimaryKey(any())).thenReturn(1);
            when(categoryMapper.selectByPrimaryKey(1)).thenReturn(buildCategory(1, "技术", "/img/tech.png", 0));
            when(blogCommentMapper.getTotalBlogComments(any(Map.class))).thenReturn(0);
            mockedMd.when(() -> MarkDownUtil.mdToHtml("content")).thenReturn("<p>content</p>\n");

            BlogDetailVO result = blogService.getBlogDetail(1L);

            assertThat(result).isNotNull();
            assertThat(result.getBlogTags()).isNull();
        }
    }

    // ===== getBlogDetailBySubUrl 测试 =====

    @Test
    @DisplayName("getBlogDetailBySubUrl - 通过子URL获取详情成功")
    void getBlogDetailBySubUrl_Success() {
        try (MockedStatic<MarkDownUtil> mockedMd = mockStatic(MarkDownUtil.class)) {
            Blog blog = buildBlog(1L, "Test Blog", "# Content", 1, "java");
            blog.setBlogSubUrl("test-blog");
            when(blogMapper.selectBySubUrl("test-blog")).thenReturn(blog);
            when(blogMapper.updateByPrimaryKey(any())).thenReturn(1);
            when(categoryMapper.selectByPrimaryKey(1)).thenReturn(buildCategory(1, "技术", "/img/tech.png", 0));
            when(blogCommentMapper.getTotalBlogComments(any(Map.class))).thenReturn(0);
            mockedMd.when(() -> MarkDownUtil.mdToHtml("# Content")).thenReturn("<h1>Content</h1>\n");

            BlogDetailVO result = blogService.getBlogDetailBySubUrl("test-blog");

            assertThat(result).isNotNull();
            assertThat(result.getBlogTitle()).isEqualTo("Test Blog");
        }
    }

    @Test
    @DisplayName("getBlogDetailBySubUrl - 不存在返回null")
    void getBlogDetailBySubUrl_NotFound() {
        when(blogMapper.selectBySubUrl("non-existent")).thenReturn(null);

        BlogDetailVO result = blogService.getBlogDetailBySubUrl("non-existent");

        assertThat(result).isNull();
    }

    // ===== getBlogsForIndexPage 测试 =====

    @Test
    @DisplayName("getBlogsForIndexPage - 首页分页查询成功")
    void getBlogsForIndexPage_Success() {
        Blog blog1 = buildBlog(1L, "Blog1", "content", 1, "java");
        blog1.setCreateTime(new Date());
        Blog blog2 = buildBlog(2L, "Blog2", "content", 2, "spring");
        blog2.setCreateTime(new Date());
        List<Blog> blogs = Arrays.asList(blog1, blog2);
        List<BlogCategory> categories = Arrays.asList(
                buildCategory(1, "技术", "/img/tech.png", 1),
                buildCategory(2, "生活", "/img/life.png", 2)
        );
        when(blogMapper.findBlogList(any(PageQueryUtil.class))).thenReturn(blogs);
        when(blogMapper.getTotalBlogs(any(PageQueryUtil.class))).thenReturn(2);
        when(categoryMapper.selectByCategoryIds(anyList())).thenReturn(categories);

        PageResult result = blogService.getBlogsForIndexPage(1);

        assertThat(result).isNotNull();
        assertThat(result.getList()).hasSize(2);
        assertThat(result.getTotalCount()).isEqualTo(2);
    }

    @Test
    @DisplayName("getBlogsForIndexPage - 空结果返回空列表")
    void getBlogsForIndexPage_EmptyResult() {
        when(blogMapper.findBlogList(any(PageQueryUtil.class))).thenReturn(Collections.emptyList());
        when(blogMapper.getTotalBlogs(any(PageQueryUtil.class))).thenReturn(0);

        PageResult result = blogService.getBlogsForIndexPage(1);

        assertThat(result).isNotNull();
        assertThat(result.getList()).isEmpty();
        assertThat(result.getTotalCount()).isEqualTo(0);
    }

    // ===== getBlogListForIndexPage 测试 =====

    @Test
    @DisplayName("getBlogListForIndexPage - 侧边栏列表成功")
    void getBlogListForIndexPage_Success() {
        Blog blog1 = buildBlog(1L, "Hot Blog", "content", 1, "java");
        when(blogMapper.findBlogListByType(0, 9)).thenReturn(Collections.singletonList(blog1));

        List<SimpleBlogListVO> result = blogService.getBlogListForIndexPage(0);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getBlogTitle()).isEqualTo("Hot Blog");
    }

    @Test
    @DisplayName("getBlogListForIndexPage - 空结果返回空列表")
    void getBlogListForIndexPage_Empty() {
        when(blogMapper.findBlogListByType(0, 9)).thenReturn(Collections.emptyList());

        List<SimpleBlogListVO> result = blogService.getBlogListForIndexPage(0);

        assertThat(result).isEmpty();
    }

    // ===== getBlogsPageByTag 测试 =====

    @Test
    @DisplayName("getBlogsPageByTag - 标签分页成功")
    void getBlogsPageByTag_Success() {
        try (MockedStatic<PatternUtil> mockedPattern = mockStatic(PatternUtil.class)) {
            mockedPattern.when(() -> PatternUtil.validKeyword("java")).thenReturn(true);
            BlogTag tag = buildTag(1, "java");
            when(tagMapper.selectByTagName("java")).thenReturn(tag);
            Blog blog = buildBlog(1L, "Java Blog", "content", 1, "java");
            blog.setCreateTime(new Date());
            when(blogMapper.getBlogsPageByTagId(any(PageQueryUtil.class))).thenReturn(Collections.singletonList(blog));
            when(blogMapper.getTotalBlogsByTagId(any(PageQueryUtil.class))).thenReturn(1);
            when(categoryMapper.selectByCategoryIds(anyList())).thenReturn(
                    Collections.singletonList(buildCategory(1, "技术", "/img/tech.png", 1)));

            PageResult result = blogService.getBlogsPageByTag("java", 1);

            assertThat(result).isNotNull();
            assertThat(result.getList()).hasSize(1);
        }
    }

    @Test
    @DisplayName("getBlogsPageByTag - 无效标签名返回null")
    void getBlogsPageByTag_InvalidTag() {
        try (MockedStatic<PatternUtil> mockedPattern = mockStatic(PatternUtil.class)) {
            mockedPattern.when(() -> PatternUtil.validKeyword("<script>")).thenReturn(false);

            PageResult result = blogService.getBlogsPageByTag("<script>", 1);

            assertThat(result).isNull();
        }
    }

    @Test
    @DisplayName("getBlogsPageByTag - 标签不存在返回null")
    void getBlogsPageByTag_TagNotFound() {
        try (MockedStatic<PatternUtil> mockedPattern = mockStatic(PatternUtil.class)) {
            mockedPattern.when(() -> PatternUtil.validKeyword("nonexistent")).thenReturn(true);
            when(tagMapper.selectByTagName("nonexistent")).thenReturn(null);

            PageResult result = blogService.getBlogsPageByTag("nonexistent", 1);

            assertThat(result).isNull();
        }
    }

    @Test
    @DisplayName("getBlogsPageByTag - page<=0返回null")
    void getBlogsPageByTag_InvalidPage() {
        try (MockedStatic<PatternUtil> mockedPattern = mockStatic(PatternUtil.class)) {
            mockedPattern.when(() -> PatternUtil.validKeyword("java")).thenReturn(true);
            when(tagMapper.selectByTagName("java")).thenReturn(buildTag(1, "java"));

            PageResult result = blogService.getBlogsPageByTag("java", 0);

            assertThat(result).isNull();
        }
    }

    // ===== getBlogsPageByCategory 测试 =====

    @Test
    @DisplayName("getBlogsPageByCategory - 分类分页成功")
    void getBlogsPageByCategory_Success() {
        try (MockedStatic<PatternUtil> mockedPattern = mockStatic(PatternUtil.class)) {
            mockedPattern.when(() -> PatternUtil.validKeyword("技术")).thenReturn(true);
            BlogCategory category = buildCategory(1, "技术", "/img/tech.png", 1);
            when(categoryMapper.selectByCategoryName("技术")).thenReturn(category);
            Blog blog = buildBlog(1L, "Tech Blog", "content", 1, "java");
            blog.setCreateTime(new Date());
            when(blogMapper.findBlogList(any(PageQueryUtil.class))).thenReturn(Collections.singletonList(blog));
            when(blogMapper.getTotalBlogs(any(PageQueryUtil.class))).thenReturn(1);
            when(categoryMapper.selectByCategoryIds(anyList())).thenReturn(Collections.singletonList(category));

            PageResult result = blogService.getBlogsPageByCategory("技术", 1);

            assertThat(result).isNotNull();
            assertThat(result.getList()).hasSize(1);
        }
    }

    @Test
    @DisplayName("getBlogsPageByCategory - 默认分类特殊处理")
    void getBlogsPageByCategory_DefaultCategory() {
        try (MockedStatic<PatternUtil> mockedPattern = mockStatic(PatternUtil.class)) {
            mockedPattern.when(() -> PatternUtil.validKeyword("默认分类")).thenReturn(true);
            when(categoryMapper.selectByCategoryName("默认分类")).thenReturn(null);
            when(blogMapper.findBlogList(any(PageQueryUtil.class))).thenReturn(Collections.emptyList());
            when(blogMapper.getTotalBlogs(any(PageQueryUtil.class))).thenReturn(0);

            PageResult result = blogService.getBlogsPageByCategory("默认分类", 1);

            assertThat(result).isNotNull();
            assertThat(result.getList()).isEmpty();
        }
    }

    @Test
    @DisplayName("getBlogsPageByCategory - 无效分类名返回null")
    void getBlogsPageByCategory_InvalidName() {
        try (MockedStatic<PatternUtil> mockedPattern = mockStatic(PatternUtil.class)) {
            mockedPattern.when(() -> PatternUtil.validKeyword("<script>")).thenReturn(false);

            PageResult result = blogService.getBlogsPageByCategory("<script>", 1);

            assertThat(result).isNull();
        }
    }

    // ===== getBlogsPageBySearch 测试 =====

    @Test
    @DisplayName("getBlogsPageBySearch - 搜索分页成功")
    void getBlogsPageBySearch_Success() {
        try (MockedStatic<PatternUtil> mockedPattern = mockStatic(PatternUtil.class)) {
            mockedPattern.when(() -> PatternUtil.validKeyword("java")).thenReturn(true);
            Blog blog = buildBlog(1L, "Java Tutorial", "content", 1, "java");
            blog.setCreateTime(new Date());
            when(blogMapper.findBlogList(any(PageQueryUtil.class))).thenReturn(Collections.singletonList(blog));
            when(blogMapper.getTotalBlogs(any(PageQueryUtil.class))).thenReturn(1);
            when(categoryMapper.selectByCategoryIds(anyList())).thenReturn(
                    Collections.singletonList(buildCategory(1, "技术", "/img/tech.png", 1)));

            PageResult result = blogService.getBlogsPageBySearch("java", 1);

            assertThat(result).isNotNull();
            assertThat(result.getList()).hasSize(1);
        }
    }

    @Test
    @DisplayName("getBlogsPageBySearch - 无效关键字返回null")
    void getBlogsPageBySearch_InvalidKeyword() {
        try (MockedStatic<PatternUtil> mockedPattern = mockStatic(PatternUtil.class)) {
            mockedPattern.when(() -> PatternUtil.validKeyword("<script>")).thenReturn(false);

            PageResult result = blogService.getBlogsPageBySearch("<script>", 1);

            assertThat(result).isNull();
        }
    }

    @Test
    @DisplayName("getBlogsPageBySearch - page<=0返回null")
    void getBlogsPageBySearch_InvalidPage() {
        PageResult result = blogService.getBlogsPageBySearch("java", 0);

        assertThat(result).isNull();
    }

    // ===== getBlogsPage 测试 =====

    @Test
    @DisplayName("getBlogsPage - 管理端分页查询成功")
    void getBlogsPage_Success() {
        PageQueryUtil pageUtil = buildPageUtil(1, 10);
        List<Blog> blogs = Arrays.asList(
                buildBlog(1L, "Blog1", "content", 1, "java"),
                buildBlog(2L, "Blog2", "content", 1, "spring")
        );
        when(blogMapper.findBlogList(pageUtil)).thenReturn(blogs);
        when(blogMapper.getTotalBlogs(pageUtil)).thenReturn(2);

        PageResult result = blogService.getBlogsPage(pageUtil);

        assertThat(result).isNotNull();
        assertThat(result.getList()).hasSize(2);
        assertThat(result.getTotalCount()).isEqualTo(2);
    }

    // ===== deleteBatch 测试 =====

    @Test
    @DisplayName("deleteBatch - 批量删除成功")
    void deleteBatch_Success() {
        Integer[] ids = {1, 2, 3};
        when(blogMapper.deleteBatch(ids)).thenReturn(3);

        Boolean result = blogService.deleteBatch(ids);

        assertThat(result).isTrue();
    }

    @Test
    @DisplayName("deleteBatch - 删除失败返回false")
    void deleteBatch_Failed() {
        Integer[] ids = {1};
        when(blogMapper.deleteBatch(ids)).thenReturn(0);

        Boolean result = blogService.deleteBatch(ids);

        assertThat(result).isFalse();
    }

    // ===== getTotalBlogs 测试 =====

    @Test
    @DisplayName("getTotalBlogs - 返回博客总数")
    void getTotalBlogs_Success() {
        when(blogMapper.getTotalBlogs(null)).thenReturn(42);

        int total = blogService.getTotalBlogs();

        assertThat(total).isEqualTo(42);
    }

    // ===== getBlogById 测试 =====

    @Test
    @DisplayName("getBlogById - 返回博客实体")
    void getBlogById_Success() {
        Blog blog = buildBlog(1L, "Test", "content", 1, "java");
        when(blogMapper.selectByPrimaryKey(1L)).thenReturn(blog);

        Blog result = blogService.getBlogById(1L);

        assertThat(result).isNotNull();
        assertThat(result.getBlogTitle()).isEqualTo("Test");
    }

    @Test
    @DisplayName("getBlogById - 不存在返回null")
    void getBlogById_NotFound() {
        when(blogMapper.selectByPrimaryKey(999L)).thenReturn(null);

        Blog result = blogService.getBlogById(999L);

        assertThat(result).isNull();
    }
}
