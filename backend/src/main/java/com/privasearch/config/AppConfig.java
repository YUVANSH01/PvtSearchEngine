package com.privasearch.config;

import com.privasearch.indexing.InvertedIndex;
import com.privasearch.preprocessing.TextPipeline;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AppConfig {

    @Bean
    public TextPipeline textPipeline() {
        return new TextPipeline();
    }

    @Bean
    public InvertedIndex invertedIndex() {
        return new InvertedIndex();
    }
}
