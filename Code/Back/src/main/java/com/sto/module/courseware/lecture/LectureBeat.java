package com.sto.module.courseware.lecture;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/**
 * 一个讲解段：对应流程面板里的一组卡片，page 指向要展示的幻灯片页码。
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record LectureBeat(String id, int page, String title, List<LectureNode> nodes) {

    public LectureBeat {
        title = title == null ? "" : title.trim();
        nodes = nodes == null ? List.of() : nodes;
    }
}
