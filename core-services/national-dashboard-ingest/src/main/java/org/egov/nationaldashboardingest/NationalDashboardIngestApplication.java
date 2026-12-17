package org.egov.nationaldashboardingest;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.egov.tracer.config.TracerConfiguration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.scheduling.annotation.EnableScheduling;

import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import java.io.IOException;
import java.io.InputStream;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import java.util.Properties;
import java.util.TimeZone;

/**
 * Entry point bootstrap class for the National Dashboard Ingest microservice.
 * <p>
 * Configures the Spring Boot application container, enabling:
 * <ul>
 *   <li>Kafka message consumption and production ({@link EnableKafka}) for event-driven bulk ingestion.</li>
 *   <li>Task scheduling ({@link EnableScheduling}) for background jobs and audit reconciliation.</li>
 *   <li>Tracer integration ({@link TracerConfiguration}) for distributed request tracing and logging.</li>
 *   <li>Customized {@link ObjectMapper} bean for Jackson JSON serialization with case-insensitivity.</li>
 * </ul>
 * Optional permissive SSL trust ({@code app.ssl.trust-self-signed}) is documented in {@code SONAR_EXCEPTIONS.md}.
 * </p>
 */
@SpringBootApplication
@EnableKafka
@EnableScheduling
@Import({ TracerConfiguration.class })
public class NationalDashboardIngestApplication {

	@Value("${app.timezone}")
	private String timeZone;

	/**
	 * Configures and registers a customized {@link ObjectMapper} bean.
	 * <p>
	 * Configured to:
	 * <ul>
	 *   <li>Accept case-insensitive properties (via {@link MapperFeature#ACCEPT_CASE_INSENSITIVE_PROPERTIES}).</li>
	 *   <li>Ignore unknown JSON properties without failing (via {@link DeserializationFeature#FAIL_ON_UNKNOWN_PROPERTIES}).</li>
	 *   <li>Align timestamps with the configured application timezone.</li>
	 * </ul>
	 * </p>
	 *
	 * @return pre-configured {@link ObjectMapper} instance
	 */
	@Bean
	public ObjectMapper objectMapper(){
		return new ObjectMapper()
				.enable(MapperFeature.ACCEPT_CASE_INSENSITIVE_PROPERTIES)
				.disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
				.setTimeZone(TimeZone.getTimeZone(timeZone));
	}

	/**
	 * Configures the JVM default SSL context to trust self-signed SSL certificates
	 * and disables hostname verification for internal HTTPS communications.
	 * <p>
	 * Dev-only: enable via {@code app.ssl.trust-self-signed=true}. See {@code SONAR_EXCEPTIONS.md}.
	 * </p>
	 */
	public static void trustSelfSignedSSL() {
		try {
			SSLContext ctx = SSLContext.getInstance("TLS");
			X509TrustManager tm = new X509TrustManager() {
				public void checkClientTrusted(X509Certificate[] xcs, String string) throws CertificateException {
					// Intentionally no-op for dev self-signed trust
				}

				public void checkServerTrusted(X509Certificate[] xcs, String string) throws CertificateException {
					// Intentionally no-op for dev self-signed trust
				}

				public X509Certificate[] getAcceptedIssuers() {
					return new X509Certificate[0];
				}
			};
			ctx.init(null, new TrustManager[]{tm}, null);
			SSLContext.setDefault(ctx);

			HttpsURLConnection.setDefaultHostnameVerifier((hostname, sslSession) -> true);
		} catch (Exception ex) {
			ex.printStackTrace();
		}
	}

	private static boolean isTrustSelfSignedSslEnabled() {
		String property = System.getProperty("app.ssl.trust-self-signed");
		if (property != null) {
			return Boolean.parseBoolean(property);
		}
		try (InputStream in = NationalDashboardIngestApplication.class.getClassLoader()
				.getResourceAsStream("application.properties")) {
			if (in == null) {
				return false;
			}
			Properties properties = new Properties();
			properties.load(in);
			return Boolean.parseBoolean(properties.getProperty("app.ssl.trust-self-signed", "false"));
		} catch (IOException e) {
			return false;
		}
	}

	/**
	 * Main application bootstrap method.
	 *
	 * @param args command-line arguments passed to the application
	 */
	public static void main(String[] args) {
		if (isTrustSelfSignedSslEnabled()) {
			trustSelfSignedSSL();
		}
		SpringApplication.run(NationalDashboardIngestApplication.class, args);
	}

}