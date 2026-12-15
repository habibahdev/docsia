package com.docsia.docsia.config;

import com.docsia.docsia.conversation.ConversationProperties;
import java.time.Clock;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
@EnableConfigurationProperties(ConversationProperties.class)
public class AppConfig {

  /** Horloge injectée partout : remplaçable par Clock.fixed(...) dans les tests. */
  @Bean
  public Clock clock() {
    return Clock.systemUTC();
  }
}
