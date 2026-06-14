package com.site.blog.my.core.service.impl;

import com.site.blog.my.core.dao.BlogCommentMapper;
import com.site.blog.my.core.entity.BlogComment;
import com.site.blog.my.core.util.PageQueryUtil;
import com.site.blog.my.core.util.PageResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link CommentServiceImpl} 单元测试。
 * 重点验证评论回复的审核状态校验（仅已审核评论可回复）与分页查询的边界条件。
 */
@ExtendWith(MockitoExtension.class)
class CommentServiceImplTest {

    @Mock
    private BlogCommentMapper blogCommentMapper;

    @InjectMocks
    private CommentServiceImpl commentService;

    private BlogComment buildComment(byte status) {
        BlogComment comment = new BlogComment();
        comment.setCommentId(5L);
        comment.setBlogId(1L);
        comment.setCommentator("张三");
        comment.setCommentBody("内容");
        comment.setCommentStatus(status);
        return comment;
    }

    private PageQueryUtil buildPageUtil() {
        Map<String, Object> params = new HashMap<>();
        params.put("page", 1);
        params.put("limit", 8);
        return new PageQueryUtil(params);
    }

    @Test
    void addComment_shouldReturnTrue_whenInserted() {
        BlogComment comment = buildComment((byte) 0);
        when(blogCommentMapper.insertSelective(comment)).thenReturn(1);

        assertTrue(commentService.addComment(comment));
    }

    @Test
    void checkDone_shouldReturnTrue_whenRowsAffected() {
        Integer[] ids = {1, 2};
        when(blogCommentMapper.checkDone(ids)).thenReturn(2);

        assertTrue(commentService.checkDone(ids));
    }

    @Test
    void deleteBatch_shouldReturnTrue_whenRowsAffected() {
        Integer[] ids = {1};
        when(blogCommentMapper.deleteBatch(ids)).thenReturn(1);

        assertTrue(commentService.deleteBatch(ids));
    }

    @Test
    void reply_shouldPersist_whenCommentApproved() {
        BlogComment comment = buildComment((byte) 1);
        when(blogCommentMapper.selectByPrimaryKey(5L)).thenReturn(comment);
        when(blogCommentMapper.updateByPrimaryKeySelective(comment)).thenReturn(1);

        assertTrue(commentService.reply(5L, "回复内容"));
        assertEquals("回复内容", comment.getReplyBody());
        assertNotNull(comment.getReplyCreateTime());
    }

    @Test
    void reply_shouldReturnFalse_whenCommentNotApproved() {
        BlogComment comment = buildComment((byte) 0);
        when(blogCommentMapper.selectByPrimaryKey(5L)).thenReturn(comment);

        assertFalse(commentService.reply(5L, "回复内容"));
        verify(blogCommentMapper, never()).updateByPrimaryKeySelective(any(BlogComment.class));
    }

    @Test
    void reply_shouldReturnFalse_whenCommentMissing() {
        when(blogCommentMapper.selectByPrimaryKey(5L)).thenReturn(null);

        assertFalse(commentService.reply(5L, "回复内容"));
        verify(blogCommentMapper, never()).updateByPrimaryKeySelective(any(BlogComment.class));
    }

    @Test
    void getTotalComments_shouldDelegateToMapperWithNull() {
        when(blogCommentMapper.getTotalBlogComments(nullable(Map.class))).thenReturn(4);

        assertEquals(4, commentService.getTotalComments());
    }

    @Test
    void getCommentsPage_shouldWrapResultsInPageResult() {
        PageQueryUtil pageUtil = buildPageUtil();
        when(blogCommentMapper.findBlogCommentList(pageUtil)).thenReturn(Collections.singletonList(buildComment((byte) 1)));
        when(blogCommentMapper.getTotalBlogComments(pageUtil)).thenReturn(1);

        PageResult pageResult = commentService.getCommentsPage(pageUtil);

        assertNotNull(pageResult);
        assertEquals(1, pageResult.getTotalCount());
        assertEquals(1, pageResult.getList().size());
    }

    @Test
    void getCommentPageByBlogIdAndPageNum_shouldReturnNull_whenPageLessThanOne() {
        assertNull(commentService.getCommentPageByBlogIdAndPageNum(1L, 0));
        verify(blogCommentMapper, never()).findBlogCommentList(anyMap());
    }

    @Test
    void getCommentPageByBlogIdAndPageNum_shouldReturnNull_whenNoComments() {
        when(blogCommentMapper.findBlogCommentList(anyMap())).thenReturn(Collections.emptyList());

        assertNull(commentService.getCommentPageByBlogIdAndPageNum(1L, 1));
        // 无数据时不应再查询总数
        verify(blogCommentMapper, never()).getTotalBlogComments(anyMap());
    }

    @Test
    void getCommentPageByBlogIdAndPageNum_shouldReturnPage_whenCommentsExist() {
        when(blogCommentMapper.findBlogCommentList(anyMap())).thenReturn(Collections.singletonList(buildComment((byte) 1)));
        when(blogCommentMapper.getTotalBlogComments(anyMap())).thenReturn(1);

        PageResult pageResult = commentService.getCommentPageByBlogIdAndPageNum(1L, 1);

        assertNotNull(pageResult);
        assertEquals(1, pageResult.getTotalCount());
    }
}
