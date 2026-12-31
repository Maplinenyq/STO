package com.sto.module.chat.tool;

import com.sto.module.knowledge.dto.RetrievedChunk;
import com.sto.module.knowledge.service.RetrievalService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 课堂技能：按 Spring AI 标准以 @Tool 暴露给模型，
 * 由模型自行决定何时翻页、何时检索课件。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ClassroomTeachingTools {

    private final RetrievalService retrievalService;

    @Tool(description = "把课件翻到下一页。学生说“下一页、翻页、继续往后看”时调用。返回新的页码")
    public String viewNextPage(ToolContext toolContext) {
        return session(toolContext).turnPage(1);
    }

    @Tool(description = "把课件翻到上一页。学生说“上一页、翻回去、往前看”时调用。返回新的页码")
    public String viewPreviousPage(ToolContext toolContext) {
        return session(toolContext).turnPage(-1);
    }

    @Tool(description = "检索当前课件的内容。学生询问课件里的概念、代码、公式或细节时调用，"
            + "返回匹配的课件片段与页码，不要凭记忆编造课件内容")
    public String searchCourseware(
            @ToolParam(description = "要检索的关键词或问题") String query,
            ToolContext toolContext) {
        ClassroomToolSession session = session(toolContext);
        session.recordKnowledge();
        try {
            List<RetrievedChunk> chunks = retrievalService.retrieve(session.courseId(), query);
            session.addSearchStep(query, chunks.stream().map(RetrievedChunk::pageNo).toList(), false);
            if (chunks.isEmpty()) {
                return "当前课件中没有检索到与「" + query + "」相关的内容。";
            }
            StringBuilder builder = new StringBuilder();
            for (RetrievedChunk chunk : chunks) {
                builder.append("[第").append(chunk.pageNo()).append("页] ")
                        .append(chunk.content().replaceAll("\\s+", " ").trim())
                        .append('\n');
            }
            return builder.toString().trim();
        } catch (Exception e) {
            log.warn("课件检索工具执行失败: {}", e.getMessage());
            session.addSearchStep(query, List.of(), true);
            return "课件检索暂时不可用，请基于已有信息回答。";
        }
    }

    private ClassroomToolSession session(ToolContext toolContext) {
        Object value = toolContext == null ? null
                : toolContext.getContext().get(ClassroomToolSession.CONTEXT_KEY);
        if (value instanceof ClassroomToolSession session) {
            return session;
        }
        throw new IllegalStateException("工具上下文缺失");
    }
}
