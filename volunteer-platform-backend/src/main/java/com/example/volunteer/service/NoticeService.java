package com.example.volunteer.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.volunteer.common.BizException;
import com.example.volunteer.common.Roles;
import com.example.volunteer.config.UserContext;
import com.example.volunteer.entity.Notice;
import com.example.volunteer.mapper.NoticeMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 公告管理服务
 * 负责系统公告的发布、修改、删除和分页查询，仅限管理员操作。
 */
@Service
public class NoticeService {
    private final NoticeMapper noticeMapper;

    /**
     * 构造函数，通过 Spring 注入 NoticeMapper 实例。
     * @param noticeMapper 公告表数据访问层
     */
    public NoticeService(NoticeMapper noticeMapper) {
        this.noticeMapper = noticeMapper;
    }

    /**
     * 分页查询公告列表，支持按发布状态筛选。
     * @param params 分页参数（page/size）和筛选条件（status）
     * @return 公告分页数据
     */
    public IPage<Notice> list(Map<String, Object> params) {
        Page<Notice> page = new Page<>(num(params.get("page"), 1), num(params.get("size"), 10));
        LambdaQueryWrapper<Notice> qw = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(str(params.get("status")))) qw.eq(Notice::getStatus, str(params.get("status")));
        return noticeMapper.selectPage(page, qw.orderByDesc(Notice::getCreateTime));
    }

    /**
     * 管理员新增公告，默认状态为"已发布"。
     * @param body 公告数据（title、content、status）
     */
    public void add(Map<String, Object> body) {
        requireAdmin();
        Notice n = new Notice();
        fill(n, body);
        n.setCreatorId(UserContext.require().getId());
        n.setCreateTime(LocalDateTime.now());
        noticeMapper.insert(n);
    }

    /**
     * 管理员更新公告内容。
     * @param body 公告数据（id 必填，title/content/status 可选）
     */
    public void update(Map<String, Object> body) {
        requireAdmin();
        Notice n = noticeMapper.selectById(num(body.get("id"), 0));
        if (n == null) throw new BizException("公告不存在");
        fill(n, body);
        n.setUpdateTime(LocalDateTime.now());
        noticeMapper.updateById(n);
    }

    /**
     * 管理员删除公告（物理删除）。
     * @param id 公告ID
     */
    public void delete(Long id) {
        requireAdmin();
        noticeMapper.deleteById(id);
    }

    /**
     * 将请求参数填充到公告实体对象中。
     * @param n    公告实体
     * @param body 请求参数（title/content/status）
     */
    private void fill(Notice n, Map<String, Object> body) {
        n.setTitle(str(body.get("title")));
        n.setContent(str(body.get("content")));
        n.setStatus(StringUtils.hasText(str(body.get("status"))) ? str(body.get("status")) : "published");
    }

    /**
     * 校验当前登录用户是否为管理员，否则抛出权限异常。
     */
    private void requireAdmin() {
        if (!Roles.ADMIN.equals(UserContext.require().getRole())) throw new BizException("权限不足");
    }

    /** 安全转换为字符串，null 返回空字符串 */
    private String str(Object v) { return v == null ? "" : String.valueOf(v); }
    /** 安全转换为 long，null 或空返回默认值 */
    private long num(Object v, long d) { return v == null || !StringUtils.hasText(String.valueOf(v)) ? d : Long.parseLong(String.valueOf(v)); }
}
