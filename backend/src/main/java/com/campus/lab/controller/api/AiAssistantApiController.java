package com.campus.lab.controller.api;

import com.campus.lab.common.ApiResult;
import com.campus.lab.form.AiChatForm;
import com.campus.lab.form.AiRecommendForm;
import com.campus.lab.security.AuthenticatedUser;
import com.campus.lab.service.AiAssistantService;
import com.campus.lab.service.AiRecommendService;
import com.campus.lab.vo.AiChatVO;
import com.campus.lab.vo.AiRecommendVO;
import com.campus.lab.vo.AiStatusVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * AI 智能问答与实验室推荐接口。
 * 所有登录角色均可问答；推荐仅返回规则候选和解释，不直接写预约。
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/ai")
public class AiAssistantApiController {

    private final AiAssistantService assistantService;
    private final AiRecommendService recommendService;

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/status")
    public ApiResult<AiStatusVO> status() {
        return ApiResult.ok(assistantService.status());
    }

    @PreAuthorize("isAuthenticated()")
    @PostMapping("/chat")
    public ApiResult<AiChatVO> chat(@Valid @RequestBody AiChatForm form,
                                    @AuthenticationPrincipal AuthenticatedUser user) {
        return ApiResult.ok(assistantService.chat(form, user));
    }

    @PreAuthorize("isAuthenticated()")
    @PostMapping("/recommend")
    public ApiResult<AiRecommendVO> recommend(@Valid @RequestBody AiRecommendForm form,
                                              @AuthenticationPrincipal AuthenticatedUser user) {
        return ApiResult.ok(recommendService.recommend(form, user));
    }
}
