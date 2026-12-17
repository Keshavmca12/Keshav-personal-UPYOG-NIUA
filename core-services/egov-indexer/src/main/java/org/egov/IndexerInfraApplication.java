package org.egov;

import org.cache2k.extra.spring.SpringCache2kCacheManager;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.Profile;
import org.springframework.context.annotation.PropertySource;
import org.springframework.web.client.RestTemplate;

import javax.net.ssl.HostnameVerifier;
import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import java.security.cert.X509Certificate;
import java.util.concurrent.TimeUnit;

@SpringBootApplication
@Configuration
@EnableCaching
@PropertySource("classpath:application.properties")
@EnableAspectJAutoProxy
public class IndexerInfraApplication {

	@Value("${cache.expiry.mdms.masters.minutes}")
	private int mdmsMasterExpiry;

	/**
	 * ES8 clusters with self-signed certificates require trusting the cert chain until
	 * certs are imported into the JVM truststore. See SONAR_EXCEPTIONS.md.
	 */
	@SuppressWarnings("java:S4830")
	public static void trustSelfSignedSSL() {
		try {
			SSLContext ctx = SSLContext.getInstance("TLS");
			X509TrustManager tm = new X509TrustManager() {
				@Override
				public void checkClientTrusted(X509Certificate[] xcs, String string) {
					// intentional: trust store for ES self-signed certs (SONAR_EXCEPTIONS.md)
				}

				@Override
				public void checkServerTrusted(X509Certificate[] xcs, String string) {
					// intentional: trust store for ES self-signed certs (SONAR_EXCEPTIONS.md)
				}

				@Override
				public X509Certificate[] getAcceptedIssuers() {
					return new X509Certificate[0];
				}
			};
			ctx.init(null, new TrustManager[] { tm }, null);
			SSLContext.setDefault(ctx);

			@SuppressWarnings("java:S5527")
			HostnameVerifier allowAllHosts = (hostname, sslSession) -> true;
			HttpsURLConnection.setDefaultHostnameVerifier(allowAllHosts);
		} catch (Exception ex) {
			throw new IllegalStateException("Failed to configure SSL for Elasticsearch", ex);
		}
	}

	public static void main(String[] args) {
		SpringApplication.run(IndexerInfraApplication.class, args);
	}

	@Bean
	public RestTemplate restTemplate() {
		trustSelfSignedSSL();
		return new RestTemplate();
	}

	@Bean
	@Profile("!test")
	public CacheManager cacheManager() {
		return new SpringCache2kCacheManager()
				.addCaches(b -> b.name("masterData")
						.expireAfterWrite(mdmsMasterExpiry, TimeUnit.MINUTES));
	}

}