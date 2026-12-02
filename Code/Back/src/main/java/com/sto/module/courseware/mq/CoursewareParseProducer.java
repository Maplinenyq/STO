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
}
