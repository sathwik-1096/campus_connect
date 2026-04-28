package com.campusconnect.portal.controller;

import com.campusconnect.portal.dto.NoticeCreateRequest;
import com.campusconnect.portal.dto.NoticeLikeResponse;
import com.campusconnect.portal.dto.NoticeResponse;
import com.campusconnect.portal.service.NoticeService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/notices")
public class NoticeController {

    private final NoticeService noticeService;

    public NoticeController(NoticeService noticeService) {
        this.noticeService = noticeService;
    }

    @GetMapping
    public List<NoticeResponse> getAllNotices(@RequestParam(required = false) Long actorUserId) {
        return noticeService.getAllNotices(actorUserId);
    }

    @PostMapping
    public NoticeResponse createNotice(@Valid @RequestBody NoticeCreateRequest request) {
        return noticeService.createNotice(request);
    }

    @DeleteMapping("/{noticeId}")
    public void deleteNotice(@PathVariable Long noticeId, @RequestParam Long actorUserId) {
        noticeService.deleteNotice(noticeId, actorUserId);
    }

    @PostMapping("/{noticeId}/likes")
    public NoticeLikeResponse toggleLike(@PathVariable Long noticeId, @RequestParam Long actorUserId) {
        return noticeService.toggleLike(noticeId, actorUserId);
    }
}
