package com.campus.lab.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

/**
 * AI 推荐响应：推荐结果由规则计算，summary 可由大模型解释或规则兜底。
 */
@Data
@AllArgsConstructor
public class AiRecommendVO {

    private String summary;

    /** true 表示 summary 由规则生成，没有调用大模型 */
    private boolean fallback;

    private List<AiRecommendItemVO> items;
}
