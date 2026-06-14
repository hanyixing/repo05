package com.site.blog.my.core.service;

import com.site.blog.my.core.dao.BlogCommentMapper;
import com.site.blog.my.core.entity.BlogComment;
import com.site.blog.my.core.service.impl.CommentServiceImpl;
import com.site.blog.my.core.util.PageQueryUtil;
import com.site.blog.my.core.util.PageResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CommentServiceImpl - 评论服务测试")
class CommentServiceImplTest {

    @Mock
    private BlogCommentMapper blogCommentMapper;
    @InjectMocks
    private CommentServiceImpl commentService;

    // ===== 辅助方法 =====

    private BlogComment buildComment(Long id, Long blogId, Byte status) {
        BlogComment comment = new BlogComment();
        comment.setCommentId(id);
        comment.setBlogId(blogId);
        comment.setCommentStatus(status);
        comment.setCommentator("testUser");
        comment.setCommentBody("test comment body");
        comment.setEmail("test@example.com");
        return comment;
    }

    private PageQueryUtil buildPageUtil(int page, int limit) {
        Map<String, Object> params = new HashMap<>();
        params.put("page", page);
        params.put("limit", limit);
        return new PageQueryUtil(params);
    }

    // ===== addComment 测试 =====

    @Test
    @DisplayName("addComment - 评论添加成功")
    void addComment_Success() {
        BlogComment comment = buildComment(null, 1L, (byte) 0);
        when(blogCommentMapper.insertSelective(any(BlogComment.class))).thenReturn(1);

        Boolean result = commentService.addComment(comment);

        assertThat(result).isTrue();
        verify(blogCommentMapper).insertSelective(comment);
    }

    @Test
    @DisplayName("addComment - 插入失败返回false")
    void addComment_InsertFailed() {
        BlogComment comment = buildComment(null, 1L, (byte) 0);
        when(blogCommentMapper.insertSelective(any(BlogComment.class))).thenReturn(0);

        Boolean result = commentService.addComment(comment);

        assertThat(result).isFalse();
    }

    // ===== reply 测试 =====

    @Test
    @DisplayName("reply - 已审核评论回复成功")
    void reply_Success_ApprovedComment() {
        BlogComment comment = buildComment(1L, 1L, (byte) 1);
        when(blogCommentMapper.selectByPrimaryKey(1L)).thenReturn(comment);
        when(blogCommentMapper.updateByPrimaryKeySelective(any(BlogComment.class))).thenReturn(1);

        Boolean result = commentService.reply(1L, "这是回复内容");

        assertThat(result).isTrue();
        ArgumentCaptor<BlogComment> captor = ArgumentCaptor.forClass(BlogComment.class);
        verify(blogCommentMapper).updateByPrimaryKeySelective(captor.capture());
        BlogComment updated = captor.getValue();
        assertThat(updated.getReplyBody()).isEqualTo("这是回复内容");
        assertThat(updated.getReplyCreateTime()).isNotNull();
    }

    @Test
    @DisplayName("reply - 评论不存在返回false")
    void reply_CommentNotFound() {
        when(blogCommentMapper.selectByPrimaryKey(999L)).thenReturn(null);

        Boolean result = commentService.reply(999L, "回复内容");

        assertThat(result).isFalse();
        verify(blogCommentMapper, never()).updateByPrimaryKeySelective(any());
    }

    @Test
    @DisplayName("reply - 待审核评论(status=0)返回false")
    void reply_CommentPending() {
        BlogComment comment = buildComment(1L, 1L, (byte) 0);
        when(blogCommentMapper.selectByPrimaryKey(1L)).thenReturn(comment);

        Boolean result = commentService.reply(1L, "回复内容");

        assertThat(result).isFalse();
        verify(blogCommentMapper, never()).updateByPrimaryKeySelective(any());
    }

    @Test
    @DisplayName("reply - 已拒绝评论(status=2)返回false")
    void reply_CommentRejected() {
        BlogComment comment = buildComment(1L, 1L, (byte) 2);
        when(blogCommentMapper.selectByPrimaryKey(1L)).thenReturn(comment);

        Boolean result = commentService.reply(1L, "回复内容");

        assertThat(result).isFalse();
        verify(blogCommentMapper, never()).updateByPrimaryKeySelective(any());
    }

    // ===== checkDone 测试 =====

    @Test
    @DisplayName("checkDone - 审核通过成功")
    void checkDone_Success() {
        Integer[] ids = {1, 2, 3};
        when(blogCommentMapper.checkDone(ids)).thenReturn(3);

        Boolean result = commentService.checkDone(ids);

        assertThat(result).isTrue();
        verify(blogCommentMapper).checkDone(ids);
    }

    @Test
    @DisplayName("checkDone - 审核失败返回false")
    void checkDone_Failed() {
        Integer[] ids = {1};
        when(blogCommentMapper.checkDone(ids)).thenReturn(0);

        Boolean result = commentService.checkDone(ids);

        assertThat(result).isFalse();
    }

    // ===== deleteBatch 测试 =====

    @Test
    @DisplayName("deleteBatch - 批量删除成功")
    void deleteBatch_Success() {
        Integer[] ids = {1, 2};
        when(blogCommentMapper.deleteBatch(ids)).thenReturn(2);

        Boolean result = commentService.deleteBatch(ids);

        assertThat(result).isTrue();
    }

    // ===== getCommentPageByBlogIdAndPageNum 测试 =====

    @Test
    @DisplayName("getCommentPageByBlogIdAndPageNum - 分页查询成功")
    void getCommentPageByBlogIdAndPageNum_Success() {
        List<BlogComment> comments = Arrays.asList(
                buildComment(1L, 1L, (byte) 1),
                buildComment(2L, 1L, (byte) 1)
        );
        when(blogCommentMapper.findBlogCommentList(any(Map.class))).thenReturn(comments);
        when(blogCommentMapper.getTotalBlogComments(any(Map.class))).thenReturn(2);

        PageResult result = commentService.getCommentPageByBlogIdAndPageNum(1L, 1);

        assertThat(result).isNotNull();
        assertThat(result.getList()).hasSize(2);
        assertThat(result.getTotalCount()).isEqualTo(2);
        assertThat(result.getPageSize()).isEqualTo(8);
    }

    @Test
    @DisplayName("getCommentPageByBlogIdAndPageNum - page<1返回null")
    void getCommentPageByBlogIdAndPageNum_InvalidPage() {
        PageResult result = commentService.getCommentPageByBlogIdAndPageNum(1L, 0);

        assertThat(result).isNull();
        verifyNoInteractions(blogCommentMapper);
    }

    @Test
    @DisplayName("getCommentPageByBlogIdAndPageNum - 负数页码返回null")
    void getCommentPageByBlogIdAndPageNum_NegativePage() {
        PageResult result = commentService.getCommentPageByBlogIdAndPageNum(1L, -1);

        assertThat(result).isNull();
    }

    @Test
    @DisplayName("getCommentPageByBlogIdAndPageNum - 无评论数据返回null")
    void getCommentPageByBlogIdAndPageNum_EmptyResults() {
        when(blogCommentMapper.findBlogCommentList(any(Map.class))).thenReturn(Collections.emptyList());

        PageResult result = commentService.getCommentPageByBlogIdAndPageNum(1L, 1);

        assertThat(result).isNull();
    }

    @Test
    @DisplayName("getCommentPageByBlogIdAndPageNum - mapper返回null时返回null")
    void getCommentPageByBlogIdAndPageNum_NullResults() {
        when(blogCommentMapper.findBlogCommentList(any(Map.class))).thenReturn(null);

        PageResult result = commentService.getCommentPageByBlogIdAndPageNum(1L, 1);

        assertThat(result).isNull();
    }

    // ===== getCommentsPage 测试 =====

    @Test
    @DisplayName("getCommentsPage - 管理端分页查询成功")
    void getCommentsPage_Success() {
        PageQueryUtil pageUtil = buildPageUtil(1, 10);
        List<BlogComment> comments = Arrays.asList(
                buildComment(1L, 1L, (byte) 0),
                buildComment(2L, 1L, (byte) 1)
        );
        when(blogCommentMapper.findBlogCommentList(pageUtil)).thenReturn(comments);
        when(blogCommentMapper.getTotalBlogComments(pageUtil)).thenReturn(2);

        PageResult result = commentService.getCommentsPage(pageUtil);

        assertThat(result).isNotNull();
        assertThat(result.getList()).hasSize(2);
        assertThat(result.getCurrPage()).isEqualTo(1);
    }

    // ===== getTotalComments 测试 =====

    @Test
    @DisplayName("getTotalComments - 返回评论总数")
    void getTotalComments_Success() {
        when(blogCommentMapper.getTotalBlogComments(null)).thenReturn(42);

        int total = commentService.getTotalComments();

        assertThat(total).isEqualTo(42);
    }
}
