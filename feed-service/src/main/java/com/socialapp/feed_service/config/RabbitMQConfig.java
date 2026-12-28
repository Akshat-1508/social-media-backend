package com.socialapp.feed_service.config;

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

    public static final String FEED_POST_CREATED_QUEUE = "feed.post-created.queue";
    public static final String FEED_POST_LIKED_QUEUE = "feed.post-liked.queue";
    public static final String FEED_COMMENT_ADDED_QUEUE = "feed.comment-added.queue";
    public static final String FEED_USER_FOLLOWED_QUEUE = "feed.user-followed.queue";
    public static final String FEED_USER_UNFOLLOWED_QUEUE = "feed.user-unfollowed.queue";

    @Bean
    public TopicExchange socialEventsExchange() {
        return new TopicExchange(SOCIAL_EVENTS_EXCHANGE);
    }

    @Bean
    public Queue feedPostCreatedQueue() {
        return new Queue(FEED_POST_CREATED_QUEUE, true);
    }

    @Bean
    public Queue feedPostLikedQueue() {
        return new Queue(FEED_POST_LIKED_QUEUE, true);
    }

    @Bean
    public Queue feedCommentAddedQueue() {
        return new Queue(FEED_COMMENT_ADDED_QUEUE, true);
    }

    @Bean
    public Queue feedUserFollowedQueue() {
        return new Queue(FEED_USER_FOLLOWED_QUEUE, true);
    }

    @Bean
    public Queue feedUserUnfollowedQueue() {
        return new Queue(FEED_USER_UNFOLLOWED_QUEUE, true);
    }

    @Bean
    public Binding bindPostCreated(Queue feedPostCreatedQueue, TopicExchange socialEventsExchange) {
        return BindingBuilder.bind(feedPostCreatedQueue).to(socialEventsExchange).with("post.created");
    }

    @Bean
    public Binding bindPostLiked(Queue feedPostLikedQueue, TopicExchange socialEventsExchange) {
        return BindingBuilder.bind(feedPostLikedQueue).to(socialEventsExchange).with("post.liked");
    }

    @Bean
    public Binding bindCommentAdded(Queue feedCommentAddedQueue, TopicExchange socialEventsExchange) {
        return BindingBuilder.bind(feedCommentAddedQueue).to(socialEventsExchange).with("comment.added");
    }

    @Bean
    public Binding bindUserFollowed(Queue feedUserFollowedQueue, TopicExchange socialEventsExchange) {
        return BindingBuilder.bind(feedUserFollowedQueue).to(socialEventsExchange).with("user.followed");
    }

    @Bean
    public Binding bindUserUnfollowed(Queue feedUserUnfollowedQueue, TopicExchange socialEventsExchange) {
        return BindingBuilder.bind(feedUserUnfollowedQueue).to(socialEventsExchange).with("user.unfollowed");
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}