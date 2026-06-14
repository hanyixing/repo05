package com.site.blog.my.core.service;

import com.site.blog.my.core.dao.BlogCategoryMapper;
import com.site.blog.my.core.dao.BlogMapper;
import com.site.blog.my.core.entity.BlogCategory;
import com.site.blog.my.core.service.impl.CategoryServiceImpl;
import com.site.blog.my.core.util.PageQueryUtil;
import com.site.blog.my.core.util.PageResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CategoryServiceImpl - 分类服务测试")
class CategoryServiceImplTest {

    @Mock
    private BlogCategoryMapper blogCategoryMapper;
    @Mock
    private BlogMapper blogMapper;
    @InjectMocks
    private CategoryServiceImpl categoryService;

    // ===== 辅助方法 =====

    private BlogCategory buildCategory(Integer id, String name, String icon, Integer rank) {
        BlogCategory category = new BlogCategory();
        category.setCategoryId(id);
        category.setCategoryName(name);
        category.setCategoryIcon(icon);
        category.setCategoryRank(rank);
        return category;
    }

    private PageQueryUtil buildPageUtil(int page, int limit) {
        Map<String, Object> params = new HashMap<>();
        params.put("page", page);
        params.put("limit", limit);
        return new PageQueryUtil(params);
    }

    // ===== saveCategory 测试 =====

    @Test
    @DisplayName("saveCategory - 新分类保存成功")
    void saveCategory_Success() {
        when(blogCategoryMapper.selectByCategoryName("技术")).thenReturn(null);
        when(blogCategoryMapper.insertSelective(any(BlogCategory.class))).thenReturn(1);

        Boolean result = categoryService.saveCategory("技术", "/img/tech.png");

        assertThat(result).isTrue();
        verify(blogCategoryMapper).selectByCategoryName("技术");
        verify(blogCategoryMapper).insertSelective(any(BlogCategory.class));
    }

    @Test
    @DisplayName("saveCategory - 重名分类返回false")
    void saveCategory_DuplicateName() {
        BlogCategory existing = buildCategory(1, "技术", "/img/tech.png", 1);
        when(blogCategoryMapper.selectByCategoryName("技术")).thenReturn(existing);

        Boolean result = categoryService.saveCategory("技术", "/img/tech2.png");

        assertThat(result).isFalse();
        verify(blogCategoryMapper, never()).insertSelective(any());
    }

    // ===== updateCategory 测试 =====

    @Test
    @DisplayName("updateCategory - 更新分类成功")
    void updateCategory_Success() {
        BlogCategory category = buildCategory(1, "旧名称", "/img/old.png", 5);
        when(blogCategoryMapper.selectByPrimaryKey(1)).thenReturn(category);
        when(blogMapper.updateBlogCategorys(eq("新名称"), eq(1), eq(new Integer[]{1}))).thenReturn(1);
        when(blogCategoryMapper.updateByPrimaryKeySelective(any(BlogCategory.class))).thenReturn(1);

        Boolean result = categoryService.updateCategory(1, "新名称", "/img/new.png");

        assertThat(result).isTrue();
        verify(blogMapper).updateBlogCategorys("新名称", 1, new Integer[]{1});
        verify(blogCategoryMapper).updateByPrimaryKeySelective(any(BlogCategory.class));
    }

    @Test
    @DisplayName("updateCategory - 分类不存在返回false")
    void updateCategory_NotFound() {
        when(blogCategoryMapper.selectByPrimaryKey(999)).thenReturn(null);

        Boolean result = categoryService.updateCategory(999, "名称", "/img.png");

        assertThat(result).isFalse();
        verify(blogMapper, never()).updateBlogCategorys(any(), any(), any());
        verify(blogCategoryMapper, never()).updateByPrimaryKeySelective(any());
    }

    // ===== deleteBatch 测试 =====

    @Test
    @DisplayName("deleteBatch - 删除成功并重置博客到默认分类")
    void deleteBatch_Success() {
        Integer[] ids = {1, 2, 3};
        when(blogMapper.updateBlogCategorys("默认分类", 0, ids)).thenReturn(5);
        when(blogCategoryMapper.deleteBatch(ids)).thenReturn(3);

        Boolean result = categoryService.deleteBatch(ids);

        assertThat(result).isTrue();
        verify(blogMapper).updateBlogCategorys("默认分类", 0, ids);
        verify(blogCategoryMapper).deleteBatch(ids);
    }

    @Test
    @DisplayName("deleteBatch - 空数组返回false")
    void deleteBatch_EmptyIds() {
        Integer[] ids = {};

        Boolean result = categoryService.deleteBatch(ids);

        assertThat(result).isFalse();
        verify(blogMapper, never()).updateBlogCategorys(any(), any(), any());
        verify(blogCategoryMapper, never()).deleteBatch(any());
    }

    // ===== getBlogCategoryPage 测试 =====

    @Test
    @DisplayName("getBlogCategoryPage - 分页查询成功")
    void getBlogCategoryPage_Success() {
        PageQueryUtil pageUtil = buildPageUtil(1, 10);
        List<BlogCategory> categories = Arrays.asList(
                buildCategory(1, "技术", "/img/tech.png", 1),
                buildCategory(2, "生活", "/img/life.png", 2)
        );
        when(blogCategoryMapper.findCategoryList(pageUtil)).thenReturn(categories);
        when(blogCategoryMapper.getTotalCategories(pageUtil)).thenReturn(2);

        PageResult result = categoryService.getBlogCategoryPage(pageUtil);

        assertThat(result).isNotNull();
        assertThat(result.getList()).hasSize(2);
        assertThat(result.getTotalCount()).isEqualTo(2);
    }

    // ===== getTotalCategories 测试 =====

    @Test
    @DisplayName("getTotalCategories - 返回分类总数")
    void getTotalCategories_Success() {
        when(blogCategoryMapper.getTotalCategories(null)).thenReturn(10);

        int total = categoryService.getTotalCategories();

        assertThat(total).isEqualTo(10);
    }

    // ===== getAllCategories 测试 =====

    @Test
    @DisplayName("getAllCategories - 返回全部分类列表")
    void getAllCategories_Success() {
        List<BlogCategory> categories = Arrays.asList(
                buildCategory(1, "技术", "/img/tech.png", 1),
                buildCategory(2, "生活", "/img/life.png", 2)
        );
        when(blogCategoryMapper.findCategoryList(null)).thenReturn(categories);

        List<BlogCategory> result = categoryService.getAllCategories();

        assertThat(result).hasSize(2);
    }

    @Test
    @DisplayName("getAllCategories - 无分类时返回空列表")
    void getAllCategories_Empty() {
        when(blogCategoryMapper.findCategoryList(null)).thenReturn(Collections.emptyList());

        List<BlogCategory> result = categoryService.getAllCategories();

        assertThat(result).isEmpty();
    }
}
