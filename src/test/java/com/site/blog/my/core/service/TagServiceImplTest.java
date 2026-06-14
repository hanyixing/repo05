package com.site.blog.my.core.service;

import com.site.blog.my.core.dao.BlogTagMapper;
import com.site.blog.my.core.dao.BlogTagRelationMapper;
import com.site.blog.my.core.entity.BlogTag;
import com.site.blog.my.core.entity.BlogTagCount;
import com.site.blog.my.core.service.impl.TagServiceImpl;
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
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("TagServiceImpl - 标签服务测试")
class TagServiceImplTest {

    @Mock
    private BlogTagMapper blogTagMapper;
    @Mock
    private BlogTagRelationMapper relationMapper;
    @InjectMocks
    private TagServiceImpl tagService;

    // ===== 辅助方法 =====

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

    // ===== saveTag 测试 =====

    @Test
    @DisplayName("saveTag - 新标签保存成功")
    void saveTag_Success() {
        when(blogTagMapper.selectByTagName("java")).thenReturn(null);
        when(blogTagMapper.insertSelective(any(BlogTag.class))).thenReturn(1);

        Boolean result = tagService.saveTag("java");

        assertThat(result).isTrue();
        verify(blogTagMapper).selectByTagName("java");
        verify(blogTagMapper).insertSelective(any(BlogTag.class));
    }

    @Test
    @DisplayName("saveTag - 重名标签返回false")
    void saveTag_DuplicateName() {
        BlogTag existingTag = buildTag(1, "java");
        when(blogTagMapper.selectByTagName("java")).thenReturn(existingTag);

        Boolean result = tagService.saveTag("java");

        assertThat(result).isFalse();
        verify(blogTagMapper, never()).insertSelective(any(BlogTag.class));
    }

    // ===== deleteBatch 测试 =====

    @Test
    @DisplayName("deleteBatch - 无关联关系时删除成功")
    void deleteBatch_Success_NoRelations() {
        Integer[] ids = {1, 2, 3};
        when(relationMapper.selectDistinctTagIds(ids)).thenReturn(Collections.emptyList());
        when(blogTagMapper.deleteBatch(ids)).thenReturn(3);

        Boolean result = tagService.deleteBatch(ids);

        assertThat(result).isTrue();
        verify(blogTagMapper).deleteBatch(ids);
    }

    @Test
    @DisplayName("deleteBatch - 有关联关系时拒绝删除")
    void deleteBatch_RefusesWhenRelationsExist() {
        Integer[] ids = {1, 2};
        when(relationMapper.selectDistinctTagIds(ids)).thenReturn(Arrays.asList(1L, 2L));

        Boolean result = tagService.deleteBatch(ids);

        assertThat(result).isFalse();
        verify(blogTagMapper, never()).deleteBatch(any());
    }

    @Test
    @DisplayName("deleteBatch - 关联关系为null时删除成功")
    void deleteBatch_NullRelations() {
        Integer[] ids = {1};
        when(relationMapper.selectDistinctTagIds(ids)).thenReturn(null);
        when(blogTagMapper.deleteBatch(ids)).thenReturn(1);

        Boolean result = tagService.deleteBatch(ids);

        assertThat(result).isTrue();
    }

    // ===== getBlogTagPage 测试 =====

    @Test
    @DisplayName("getBlogTagPage - 分页查询成功")
    void getBlogTagPage_Success() {
        PageQueryUtil pageUtil = buildPageUtil(1, 10);
        List<BlogTag> tags = Arrays.asList(buildTag(1, "java"), buildTag(2, "spring"));
        when(blogTagMapper.findTagList(pageUtil)).thenReturn(tags);
        when(blogTagMapper.getTotalTags(pageUtil)).thenReturn(2);

        PageResult result = tagService.getBlogTagPage(pageUtil);

        assertThat(result).isNotNull();
        assertThat(result.getList()).hasSize(2);
        assertThat(result.getTotalCount()).isEqualTo(2);
    }

    // ===== getTotalTags 测试 =====

    @Test
    @DisplayName("getTotalTags - 返回标签总数")
    void getTotalTags_Success() {
        when(blogTagMapper.getTotalTags(null)).thenReturn(15);

        int total = tagService.getTotalTags();

        assertThat(total).isEqualTo(15);
    }

    // ===== getBlogTagCountForIndex 测试 =====

    @Test
    @DisplayName("getBlogTagCountForIndex - 返回标签计数列表")
    void getBlogTagCountForIndex_Success() {
        BlogTagCount tagCount1 = new BlogTagCount();
        tagCount1.setTagId(1);
        tagCount1.setTagName("java");
        tagCount1.setTagCount(5);
        BlogTagCount tagCount2 = new BlogTagCount();
        tagCount2.setTagId(2);
        tagCount2.setTagName("spring");
        tagCount2.setTagCount(3);
        when(blogTagMapper.getTagCount()).thenReturn(Arrays.asList(tagCount1, tagCount2));

        List<BlogTagCount> result = tagService.getBlogTagCountForIndex();

        assertThat(result).hasSize(2);
        assertThat(result.get(0).getTagName()).isEqualTo("java");
        assertThat(result.get(0).getTagCount()).isEqualTo(5);
    }

    @Test
    @DisplayName("getBlogTagCountForIndex - 无标签时返回空列表")
    void getBlogTagCountForIndex_Empty() {
        when(blogTagMapper.getTagCount()).thenReturn(Collections.emptyList());

        List<BlogTagCount> result = tagService.getBlogTagCountForIndex();

        assertThat(result).isEmpty();
    }
}
