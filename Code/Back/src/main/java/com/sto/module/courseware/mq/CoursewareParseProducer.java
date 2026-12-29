package com.sto.module.courseware.mq;

import com.sto.config.RabbitMQConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CoursewareParseProducer {

    private final RabbitTemplate rabbitTemplate;

    public void send(CoursewareParseMessage message) {
        rabbitTemplate.convertAndSend(
                RabbitMQConfig.EXCHANGE, RabbitMQConfig.PARSE_ROUTING_KEY, message);
    }

    /** 单页改动后异步重建检索索引：页图与状态已由增量渲染处理，这里只补解析与切片。 */
    public void sendReindex(Long coursewareId, String relativePath, String fileType) {
        send(new CoursewareParseMessage(coursewareId, relativePath, fileType, true));
    }
}
