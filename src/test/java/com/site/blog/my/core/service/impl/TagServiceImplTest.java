package com.site.blog.my.core.service.impl;

import com.site.blog.my.core.dao.BlogTagMapper;
import com.site.blog.my.core.dao.BlogTagRelationMapper;
import com.site.blog.my.core.entity.BlogTag;
import com.site.blog.my.core.entity.BlogTagCount;
import com.site.blog.my.core.util.PageQueryUtil;
import com.site.blog.my.core.util.PageResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link TagServiceImpl} 单元测试。
 * 重点验证标签新增去重，以及删除时对"已存在文章关联的标签不可删除"的保护逻辑。
 */
@ExtendWith(MockitoExtension.class)
class TagServiceImplTest {

    @Mock
    private BlogTagMapper blogTagMapper;
    @Mock
    private BlogTagRelationMapper relationMapper;

    @InjectMocks
    private TagServiceImpl tagService;

    private BlogTag buildTag() {
        BlogTag tag = new BlogTag();
        tag.setTagId(1);
        tag.setTagName("java");
        return tag;
    }

    private PageQueryUtil buildPageUtil() {
        Map<String, Object> params = new HashMap<>();
        params.put("page", 1);
        params.put("limit", 10);
        return new PageQueryUtil(params);
    }

    @Test
    void saveTag_shouldInsert_whenNameNotExists() {
        when(blogTagMapper.selectByTagName("新标签")).thenReturn(null);
        when(blogTagMapper.insertSelective(any(BlogTag.class))).thenReturn(1);

        assertTrue(tagService.saveTag("新标签"));
    }

    @Test
    void saveTag_shouldReturnFalse_whenNameAlreadyExists() {
        when(blogTagMapper.selectByTagName("java")).thenReturn(buildTag());

        assertFalse(tagService.saveTag("java"));
        verify(blogTagMapper, never()).insertSelective(any(BlogTag.class));
    }

    @Test
    void deleteBatch_shouldReturnFalse_whenTagsStillReferenced() {
        Integer[] ids = {1, 2};
        when(relationMapper.selectDistinctTagIds(ids)).thenReturn(Collections.singletonList(100L));

        assertFalse(tagService.deleteBatch(ids));
        // 仍有文章关联的标签不允许删除
        verify(blogTagMapper, never()).deleteBatch(any(Integer[].class));
    }

    @Test
    void deleteBatch_shouldDelete_whenNoRelations() {
        Integer[] ids = {1, 2};
        when(relationMapper.selectDistinctTagIds(ids)).thenReturn(Collections.emptyList());
        when(blogTagMapper.deleteBatch(ids)).thenReturn(2);

        assertTrue(tagService.deleteBatch(ids));
    }

    @Test
    void getBlogTagCountForIndex_shouldDelegateToMapper() {
        BlogTagCount count = new BlogTagCount();
        count.setTagId(1);
        count.setTagName("java");
        count.setTagCount(3);
        when(blogTagMapper.getTagCount()).thenReturn(Collections.singletonList(count));

        assertEquals(1, tagService.getBlogTagCountForIndex().size());
    }

    @Test
    void getTotalTags_shouldDelegateToMapperWithNull() {
        when(blogTagMapper.getTotalTags(nullable(PageQueryUtil.class))).thenReturn(3);

        assertEquals(3, tagService.getTotalTags());
    }

    @Test
    void getBlogTagPage_shouldWrapResultsInPageResult() {
        PageQueryUtil pageUtil = buildPageUtil();
        when(blogTagMapper.findTagList(pageUtil)).thenReturn(Arrays.asList(buildTag(), buildTag()));
        when(blogTagMapper.getTotalTags(pageUtil)).thenReturn(2);

        PageResult pageResult = tagService.getBlogTagPage(pageUtil);

        assertNotNull(pageResult);
        assertEquals(2, pageResult.getTotalCount());
        assertEquals(2, pageResult.getList().size());
    }
}
