package odr_con.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.google.genai.Client;
import com.google.genai.types.HttpOptions;
import com.google.genai.types.HttpRetryOptions;

@Configuration(proxyBeanMethods = false)
public class GoogleGenAiClientConfiguration {
	@Bean
	@ConditionalOnMissingBean(Client.class)
	Client googleGenAiClient(
			@Value("${spring.ai.google.genai.api-key:}") String apiKey,
			@Value("${AI_REQUEST_TIMEOUT_MS:25000}") int timeoutMs,
			@Value("${AI_SDK_ATTEMPTS:2}") int attempts) {
		HttpOptions httpOptions = HttpOptions.builder()
				.timeout(timeoutMs)
				.retryOptions(HttpRetryOptions.builder()
						.attempts(attempts)
						.initialDelay(0.25)
						.maxDelay(0.5)
						.build())
				.build();
		return Client.builder().apiKey(apiKey).httpOptions(httpOptions).build();
	}
}
