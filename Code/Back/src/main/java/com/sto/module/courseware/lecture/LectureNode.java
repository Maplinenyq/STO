package com.sto.module.courseware.lecture;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * 编排节点：spotlight 表示聚光，speech 表示教师讲解（第一版不带音频）。
 * target / targetLabel 只描述聚光目标，前端据此定位高亮区域。
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record LectureNode(String id, String type, String target, String targetLabel,
                          String text, String audio, Long durationMs, String voiceStatus) {

    public static final String TYPE_SPOTLIGHT = "spotlight";
    public static final String TYPE_SPEECH = "speech";
    public static final String VOICE_NONE = "none";

    public LectureNode {
        id = id == null ? "" : id.trim();
        type = type == null ? TYPE_SPEECH : type.trim();
        target = target == null ? "" : target.trim();
        targetLabel = targetLabel == null ? "" : targetLabel.trim();
        text = text == null ? "" : text.trim();
        audio = audio == null ? "" : audio.trim();
        voiceStatus = voiceStatus == null || voiceStatus.isBlank() ? VOICE_NONE : voiceStatus.trim();
    }

    public static LectureNode spotlight(String id, String target, String targetLabel) {
        return new LectureNode(id, TYPE_SPOTLIGHT, target, targetLabel, "", "", null, VOICE_NONE);
    }

    public static LectureNode speech(String id, String text) {
        return new LectureNode(id, TYPE_SPEECH, "", "", text, "", null, VOICE_NONE);
    }
}
