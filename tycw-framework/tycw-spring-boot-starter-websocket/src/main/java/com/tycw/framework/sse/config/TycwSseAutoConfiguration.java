package com.tycw.framework.sse.config;

import com.tycw.framework.sse.core.sender.kafka.KafkaSseMessageConsumer;
import com.tycw.framework.sse.core.sender.kafka.KafkaSseMessageSender;
import com.tycw.framework.sse.core.sender.local.LocalSseMessageSender;
import com.tycw.framework.sse.core.sender.rabbitmq.RabbitMQSseMessageConsumer;
import com.tycw.framework.sse.core.sender.rabbitmq.RabbitMQSseMessageSender;
import com.tycw.framework.sse.core.sender.redis.RedisSseMessageConsumer;
import com.tycw.framework.sse.core.sender.redis.RedisSseMessageSender;
import com.tycw.framework.sse.core.sender.rocketmq.RocketMQSseMessageConsumer;
import com.tycw.framework.sse.core.sender.rocketmq.RocketMQSseMessageSender;
import com.tycw.framework.mq.redis.config.TycwRedisMQConsumerAutoConfiguration;
import com.tycw.framework.mq.redis.core.RedisMQTemplate;
import com.tycw.framework.sse.core.controller.SseController;
import com.tycw.framework.sse.core.session.SseEmitterSessionManager;
import com.tycw.framework.sse.core.scheduler.SseHeartbeatScheduler;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.util.Assert;

/**
 * SSE 自动配置，默认关闭，通过 tycw.sse.enable=true 开启
 *
 * 1. 消息发送器按 tycw.sse.sender-type 创建，MQ 使用 tycw.sse.sender-xxx 配置，与 WebSocket 的发送器、消息、Consumer 相互独立
 * 2. Bean 名称统一使用 tycwSse 前缀，与 AI 等模块自有的 SSE 生成流隔离
 *
 * @author 通用财务
 */
@AutoConfiguration(before = TycwRedisMQConsumerAutoConfiguration.class) // before TycwRedisMQConsumerAutoConfiguration 的原因是，需要保证 RedisSseMessageConsumer 先创建，才能创建 RedisMessageListenerContainer
@ConditionalOnProperty(prefix = "tycw.sse", name = "enable", havingValue = "true")
@EnableConfigurationProperties(SseProperties.class)
public class TycwSseAutoConfiguration {

    @Bean
    public SseEmitterSessionManager tycwSseEmitterSessionManager(SseProperties sseProperties) {
        return new SseEmitterSessionManager(sseProperties.getSendTimeout().toMillis());
    }

    @Bean
    public SseHeartbeatScheduler tycwSseHeartbeatScheduler(SseEmitterSessionManager tycwSseEmitterSessionManager,
                                                            SseProperties sseProperties) {
        return new SseHeartbeatScheduler(tycwSseEmitterSessionManager,
                sseProperties.getHeartbeatInterval().toMillis(), sseProperties.getSendTimeout().toMillis());
    }

    @Bean
    public SseController tycwSseController(SseEmitterSessionManager tycwSseEmitterSessionManager,
                                            SseProperties sseProperties) {
        return new SseController(tycwSseEmitterSessionManager, sseProperties);
    }

    // ==================== Sender 相关 ====================

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnProperty(prefix = "tycw.sse", name = "sender-type", havingValue = "local", matchIfMissing = true)
    public static class LocalSseMessageSenderConfiguration {

        @Bean
        public LocalSseMessageSender tycwSseMessageSender(SseEmitterSessionManager tycwSseEmitterSessionManager,
                                                           SseProperties sseProperties) {
            return new LocalSseMessageSender(tycwSseEmitterSessionManager,
                    sseProperties.getSendTimeout().toMillis(), sseProperties.getMaxSendFailures());
        }

    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnProperty(prefix = "tycw.sse", name = "sender-type", havingValue = "redis")
    public static class RedisSseMessageSenderConfiguration {

        @Bean
        public RedisSseMessageSender tycwSseMessageSender(SseEmitterSessionManager tycwSseEmitterSessionManager,
                                                           SseProperties sseProperties, RedisMQTemplate redisMQTemplate) {
            return new RedisSseMessageSender(tycwSseEmitterSessionManager,
                    sseProperties.getSendTimeout().toMillis(), sseProperties.getMaxSendFailures(), redisMQTemplate);
        }

        @Bean
        public RedisSseMessageConsumer tycwSseRedisMessageConsumer(RedisSseMessageSender tycwSseMessageSender) {
            return new RedisSseMessageConsumer(tycwSseMessageSender);
        }

    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnProperty(prefix = "tycw.sse", name = "sender-type", havingValue = "rocketmq")
    public static class RocketMQSseMessageSenderConfiguration {

        @Bean
        public RocketMQSseMessageSender tycwSseMessageSender(SseEmitterSessionManager tycwSseEmitterSessionManager,
                                                              SseProperties sseProperties, RocketMQTemplate rocketMQTemplate) {
            String topic = sseProperties.getSenderRocketmq().getTopic();
            Assert.hasText(topic, "tycw.sse.sender-rocketmq.topic 不能为空");
            return new RocketMQSseMessageSender(tycwSseEmitterSessionManager,
                    sseProperties.getSendTimeout().toMillis(), sseProperties.getMaxSendFailures(), rocketMQTemplate, topic);
        }

        @Bean
        public RocketMQSseMessageConsumer tycwSseRocketMQMessageConsumer(RocketMQSseMessageSender tycwSseMessageSender) {
            return new RocketMQSseMessageConsumer(tycwSseMessageSender);
        }

    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnProperty(prefix = "tycw.sse", name = "sender-type", havingValue = "rabbitmq")
    public static class RabbitMQSseMessageSenderConfiguration {

        @Bean
        public RabbitMQSseMessageSender tycwSseMessageSender(SseEmitterSessionManager tycwSseEmitterSessionManager,
                                                              SseProperties sseProperties, RabbitTemplate rabbitTemplate,
                                                              @Qualifier("tycwSseTopicExchange") TopicExchange tycwSseTopicExchange) {
            return new RabbitMQSseMessageSender(tycwSseEmitterSessionManager,
                    sseProperties.getSendTimeout().toMillis(), sseProperties.getMaxSendFailures(), rabbitTemplate, tycwSseTopicExchange);
        }

        @Bean
        public RabbitMQSseMessageConsumer tycwSseRabbitMQMessageConsumer(RabbitMQSseMessageSender tycwSseMessageSender) {
            return new RabbitMQSseMessageConsumer(tycwSseMessageSender);
        }

        /**
         * 创建 SSE 使用的 Topic Exchange
         */
        @Bean
        public TopicExchange tycwSseTopicExchange(SseProperties sseProperties) {
            String exchange = sseProperties.getSenderRabbitmq().getExchange();
            Assert.hasText(exchange, "tycw.sse.sender-rabbitmq.exchange 不能为空");
            return new TopicExchange(exchange,
                    true,  // durable: 是否持久化
                    false);  // exclusive: 是否排它
        }

    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnProperty(prefix = "tycw.sse", name = "sender-type", havingValue = "kafka")
    public static class KafkaSseMessageSenderConfiguration {

        @Bean
        public KafkaSseMessageSender tycwSseMessageSender(SseEmitterSessionManager tycwSseEmitterSessionManager,
                                                           SseProperties sseProperties, KafkaTemplate<Object, Object> kafkaTemplate) {
            String topic = sseProperties.getSenderKafka().getTopic();
            Assert.hasText(topic, "tycw.sse.sender-kafka.topic 不能为空");
            return new KafkaSseMessageSender(tycwSseEmitterSessionManager,
                    sseProperties.getSendTimeout().toMillis(), sseProperties.getMaxSendFailures(), kafkaTemplate, topic);
        }

        @Bean
        public KafkaSseMessageConsumer tycwSseKafkaMessageConsumer(KafkaSseMessageSender tycwSseMessageSender) {
            return new KafkaSseMessageConsumer(tycwSseMessageSender);
        }

    }

}
