package com.chegg.ratelimiter.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Annotation to specify rate limiting for an endpoint.
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface RateLimit {
    
    /**
     * Max requests allowed per window.
     * Default is -1 which means no limit.
     */
    int limit() default -1;
    
    /**
     * Duration of the time window in seconds.
     * Default is 60 seconds.
     */
    int windowSizeInSeconds() default 60;
}
