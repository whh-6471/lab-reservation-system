package com.campus.lab.service;

import com.campus.lab.form.AiChatForm;
import com.campus.lab.security.AuthenticatedUser;
import com.campus.lab.vo.AiChatVO;
import com.campus.lab.vo.AiStatusVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * AI 问答编排：鉴权由 Controller，限流、上下文、模型调用和兜底在这里完成。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiAssistantService {

    private final AiLlmClient llmClient;
    private final AiRateLimitService rateLimitService;
    private final AiContextService contextService;

    public AiChatVO chat(AiChatForm form, AuthenticatedUser user) {
        rateLimitService.check(user.getId());
        String context = contextService.buildContext(user, form.getMessage());
        Optional<AiLlmClient.LlmAnswer> answer = llmClient.chat(
                contextService.systemPrompt(),
                context + "\n请依据以上业务上下文回答【用户本次问题】，不确定时明确说明。");

        if (answer.isPresent()) {
            AiLlmClient.LlmAnswer llmAnswer = answer.get();
            log.info("AI 问答成功 userId={} mode=llm tokens={}", user.getId(), llmAnswer.totalTokens());
            return new AiChatVO(llmAnswer.content(), contextService.sources(), false, llmAnswer.model());
        }

        log.info("AI 问答使用规则兜底 userId={}", user.getId());
        return new AiChatVO(contextService.fallbackAnswer(user, form.getMessage()),
                contextService.sources(), true, "rule");
    }

    public AiStatusVO status() {
        boolean available = llmClient.isAvailable();
        return new AiStatusVO(available, llmClient.getModel(), available ? "llm" : "rule");
    }
}
