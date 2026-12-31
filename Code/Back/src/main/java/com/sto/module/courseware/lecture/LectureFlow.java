package com.sto.module.courseware.lecture;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/**
 * 课堂讲解流程：按顺序执行每个讲解段里的节点（聚光、语音等）。
 * 第一版由 deck.json 的逐页 note 直接生成，后续可接入讲稿改写、配音与更多动作类型。
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record LectureFlow(int version, Long coursewareId, List<LectureBeat> beats) {

    public static final int CURRENT_VERSION = 1;

    public LectureFlow {
        beats = beats == null ? List.of() : beats;
    }

    public LectureFlow(Long coursewareId, List<LectureBeat> beats) {
        this(CURRENT_VERSION, coursewareId, beats);
    }
}
