package com.fitsync.training.infrastructure;

import com.fitsync.training.application.ListExercisesHandler;
import com.fitsync.training.domain.ExerciseRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Plugs the Training use cases into Spring. The handlers carry no Spring annotations, so they are declared here
 * with the adapters that implement their ports.
 */
@Configuration(proxyBeanMethods = false)
class TrainingConfiguration {

    @Bean
    ListExercisesHandler listExercisesHandler(ExerciseRepository exercises) {
        return new ListExercisesHandler(exercises);
    }
}
