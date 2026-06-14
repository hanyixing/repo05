package com.site.blog.my.core.service.impl;

import com.site.blog.my.core.dao.BlogCategoryMapper;
import com.site.blog.my.core.dao.BlogMapper;
import com.site.blog.my.core.entity.BlogCategory;
import com.site.blog.my.core.util.PageQueryUtil;
import com.site.blog.my.core.util.PageResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link CategoryServiceImpl} 单元测试。
 * 重点验证分类新增的去重、更新时对文章分类的联动、批量删除时的数据关联处理。
 */
@ExtendWith(MockitoExtension.class)
class CategoryServiceImplTest {

    @Mock
    private BlogCategoryMapper blogCategoryMapper;
    @Mock
    private BlogMapper blogMapper;

    @InjectMocks
    private CategoryServiceImpl categoryService;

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
    void saveCategory_shouldInsert_whenNameNotExists() {
        when(blogCategoryMapper.selectByCategoryName("新分类")).thenReturn(null);
        when(blogCategoryMapper.insertSelective(any(BlogCategory.class))).thenReturn(1);

        assertTrue(categoryService.saveCategory("新分类", "/icon.png"));
    }

    @Test
    void saveCategory_shouldReturnFalse_whenNameAlreadyExists() {
        when(blogCategoryMapper.selectByCategoryName("技术")).thenReturn(buildCategory());

        assertFalse(categoryService.saveCategory("技术", "/icon.png"));
        verify(blogCategoryMapper, never()).insertSelective(any(BlogCategory.class));
    }

    @Test
    void updateCategory_shouldUpdateCategoryAndRelatedBlogs_whenExists() {
        BlogCategory category = buildCategory();
        when(blogCategoryMapper.selectByPrimaryKey(1)).thenReturn(category);
        when(blogCategoryMapper.updateByPrimaryKeySelective(category)).thenReturn(1);

        assertTrue(categoryService.updateCategory(1, "技术更新", "/new.png"));
        assertEquals("技术更新", category.getCategoryName());
        // 修改分类需同步更新文章表中的冗余分类信息
        verify(blogMapper).updateBlogCategorys(anyString(), anyInt(), any(Integer[].class));
    }

    @Test
    void updateCategory_shouldReturnFalse_whenCategoryMissing() {
        when(blogCategoryMapper.selectByPrimaryKey(99)).thenReturn(null);

        assertFalse(categoryService.updateCategory(99, "x", "/x.png"));
        verify(blogMapper, never()).updateBlogCategorys(anyString(), anyInt(), any(Integer[].class));
        verify(blogCategoryMapper, never()).updateByPrimaryKeySelective(any(BlogCategory.class));
    }

    @Test
    void deleteBatch_shouldReturnFalse_whenIdsEmpty() {
        assertFalse(categoryService.deleteBatch(new Integer[0]));
        verify(blogCategoryMapper, never()).deleteBatch(any(Integer[].class));
    }

    @Test
    void deleteBatch_shouldResetBlogsAndDelete_whenIdsPresent() {
        Integer[] ids = {1, 2};
        when(blogCategoryMapper.deleteBatch(ids)).thenReturn(2);

        assertTrue(categoryService.deleteBatch(ids));
        // 删除分类前需把关联文章归入默认分类(id=0)
        verify(blogMapper).updateBlogCategorys(eq("默认分类"), eq(0), eq(ids));
    }

    @Test
    void getAllCategories_shouldDelegateToMapperWithNull() {
        List<BlogCategory> categories = Arrays.asList(buildCategory(), buildCategory());
        when(blogCategoryMapper.findCategoryList(nullable(PageQueryUtil.class))).thenReturn(categories);

        assertEquals(2, categoryService.getAllCategories().size());
    }

    @Test
    void getTotalCategories_shouldDelegateToMapperWithNull() {
        when(blogCategoryMapper.getTotalCategories(nullable(PageQueryUtil.class))).thenReturn(7);

        assertEquals(7, categoryService.getTotalCategories());
    }

    @Test
    void getBlogCategoryPage_shouldWrapResultsInPageResult() {
        PageQueryUtil pageUtil = buildPageUtil();
        when(blogCategoryMapper.findCategoryList(pageUtil)).thenReturn(Arrays.asList(buildCategory()));
        when(blogCategoryMapper.getTotalCategories(pageUtil)).thenReturn(1);

        PageResult pageResult = categoryService.getBlogCategoryPage(pageUtil);

        assertNotNull(pageResult);
        assertEquals(1, pageResult.getTotalCount());
        assertEquals(1, pageResult.getList().size());
    }
}
