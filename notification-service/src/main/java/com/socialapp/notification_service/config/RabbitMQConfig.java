package com.socialapp.notification_service.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String SOCIAL_EVENTS_EXCHANGE = "social.events";

    // One dedicated queue PER event type, instead of one shared queue.
    // This lets each @RabbitListener method declare a concrete event class
    // as its parameter, and Spring infers the correct type automatically -
    // no manual class-name mapping needed at all.
    public static final String POST_LIKED_QUEUE = "notification.post-liked.queue";
    public static final String COMMENT_ADDED_QUEUE = "notification.comment-added.queue";
    public static final String USER_FOLLOWED_QUEUE = "notification.user-followed.queue";

    @Bean
    public TopicExchange socialEventsExchange() {
        return new TopicExchange(SOCIAL_EVENTS_EXCHANGE);
    }

    @Bean
    public Queue postLikedQueue() {
        return new Queue(POST_LIKED_QUEUE, true);
    }

    @Bean
    public Queue commentAddedQueue() {
        return new Queue(COMMENT_ADDED_QUEUE, true);
    }

    @Bean
    public Queue userFollowedQueue() {
        return new Queue(USER_FOLLOWED_QUEUE, true);
    }

    @Bean
    public Binding bindPostLiked(Queue postLikedQueue, TopicExchange socialEventsExchange) {
        return BindingBuilder.bind(postLikedQueue).to(socialEventsExchange).with("post.liked");
    }

    @Bean
    public Binding bindCommentAdded(Queue commentAddedQueue, TopicExchange socialEventsExchange) {
        return BindingBuilder.bind(commentAddedQueue).to(socialEventsExchange).with("comment.added");
    }

    @Bean
    public Binding bindUserFollowed(Queue userFollowedQueue, TopicExchange socialEventsExchange) {
        return BindingBuilder.bind(userFollowedQueue).to(socialEventsExchange).with("user.followed");
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}