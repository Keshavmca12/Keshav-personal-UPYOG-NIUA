package org.egov.pg.service.gateways.nttdata;

import javax.net.ssl.SSLException;

import org.springframework.http.MediaType;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClient.Builder;

import io.netty.handler.ssl.SslContext;
import io.netty.handler.ssl.SslContextBuilder;
import io.netty.handler.ssl.util.InsecureTrustManagerFactory;
import lombok.extern.slf4j.Slf4j;
import reactor.netty.http.client.HttpClient;

@Slf4j
public class AipayService {

	private static final String logEncryptedText = "&&&&&& Encypted text =";
	private static final String merchIdParam = "merchId=";
	private static final String encDataParam = "&encData=";
	private static final String serverResult = "Server result----------: ";

	private AipayService() {
	}

	public static String getAtomTokenId(String merchantId, String serverResp, String atomUrl) {
		String result = "";
		try {
			log.info("in get atomtokenID method Merchant Id ={} {}{}", merchantId, logEncryptedText, serverResp);
			result = getCertificateSkippedRestObject().build().post()
					.uri(atomUrl + merchIdParam + merchantId + encDataParam + serverResp)
					.contentType(MediaType.APPLICATION_JSON)
					.retrieve()
					.bodyToMono(String.class)
					.block();
			log.info("{}{}", serverResult, result);
		} catch (Exception e) {
			log.error("Error fetching atom token id", e);
		}

		return result;
	}

	public static Builder getCertificateSkippedRestObject() throws SSLException {

		SslContext sslContext = SslContextBuilder.forClient().trustManager(InsecureTrustManagerFactory.INSTANCE)
				.build();
		HttpClient httpClient = HttpClient.create().secure(t -> t.sslContext(sslContext));

		return WebClient.builder().clientConnector(new ReactorClientHttpConnector(httpClient));
	}

	public static String getTransactionStatus(String merchantId, String serverResp, String statusUrl) {
		String result = "";
		try {
			log.info("in fetch Status method Merchant Id ={} {}{}", merchantId, logEncryptedText, serverResp);
			result = getCertificateSkippedRestObject().build().post()
					.uri(statusUrl + merchIdParam + merchantId + encDataParam + serverResp)
					.contentType(MediaType.APPLICATION_JSON)
					.retrieve()
					.bodyToMono(String.class)
					.block();
			log.info("{}{}", serverResult, result);
		} catch (Exception e) {
			log.error("Error fetching transaction status", e);
		}

		return result;
	}

}