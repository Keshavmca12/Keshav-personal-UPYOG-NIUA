package org.egov.pg.service.gateways.nttdata;

import java.net.URI;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Map;

import org.egov.pg.models.Transaction;
import org.egov.pg.service.Gateway;
import org.egov.tracer.model.CustomException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.util.UriComponents;
import org.springframework.web.util.UriComponentsBuilder;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.gson.Gson;

import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class NttdataGateway implements Gateway {

    private static final String GATEWAY_NAME = "NTTDATA";
    private static final String AUTH_DECRYPT_KEY = "75AEF0FA1B94B3C10D4F5B268F757F11";
    private static final String AUTH_ENCRYPT_KEY = "A4476C2062FFA58980DC8F79EB6A799E";
    private static final String DEFAULT_MERCH_PASSWORD = "Test@123";
    private static final String STATUS_CODE_SUCCESS = "OTS0000";
    private static final String STATUS_CODE_PENDING = "OTS0551";
    private static final String MERCH_ID_PREFIX = "merchId";
    private static final String ENC_DATA_PREFIX = "encData";
    private static final String ENC_DATA_SEPARATOR = "\\&encData=";
    private static final String MERCH_ID_SEPARATOR = "\\&merchId=";
    private static final String ENC_DATA_PARAM = "encData=";
    private static final String SIGNATURE_KEY = "KEY123657234";
    private static final String PARAM_MERCH_ID = "merchId";
    private static final ZoneId ZONE_ID = ZoneId.of("Asia/Kolkata");

    private final String merchantHost;
    private final String merchantPathAtom;
    private final String merchantPathStatus;
    private final String merchantId;
    private final boolean active;
    private final ObjectMapper objectMapper;

    private final String originalReturnUrlKey;
    private final String redirectUrl;

    @Autowired
    public NttdataGateway(ObjectMapper objectMapper, Environment environment) {
        this.objectMapper = objectMapper;

        active = Boolean.valueOf(environment.getRequiredProperty("nttdata.active"));
        merchantId = environment.getRequiredProperty("nttdata.merchant.id");
        merchantHost = environment.getRequiredProperty("nttdata.merchant.checkout.host");
        merchantPathAtom = environment.getRequiredProperty("nttdata.gateway.url.atom");
        merchantPathStatus = environment.getRequiredProperty("nttdata.gateway.url.status");
        redirectUrl = environment.getRequiredProperty("nttdata.redirect.url");
        originalReturnUrlKey = environment.getRequiredProperty("nttdata.original.return.url.key");
    }

    public ResponseParser decryptData(String encData) {
        String decData = AuthEncryption.getAuthDecrypted(encData, AUTH_DECRYPT_KEY);

        try {
            return objectMapper.readValue(decData, ResponseParser.class);
        } catch (JsonProcessingException e) {
            log.error("Failed to parse decrypted NTT data", e);
        }
        return null;
    }

    @Override
    public URI generateRedirectURI(Transaction transaction) {
        try {
            log.info("NTT DATA AUTH flow started for txnId={}", transaction.getTxnId());
            String json = buildAuthRequestJson(transaction);
            log.info("Final JsonOutput----: {}", json);

            String encryptedData = AuthEncryption.getAuthEncrypted(json, AUTH_ENCRYPT_KEY);
            log.info("EncryptedData------: {}", encryptedData);

            String atomTokenId = fetchAtomTokenId(encryptedData);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

            MultiValueMap<String, String> params = new LinkedMultiValueMap<>();
            params.add("atomTokenId", atomTokenId);
            params.add(PARAM_MERCH_ID, merchantId);
            params.add("custEmail", transaction.getUser().getEmailId());
            params.add("custMobile", transaction.getUser().getMobileNumber());
            params.add("returnURL", getReturnUrl(transaction.getCallbackUrl(), redirectUrl));
            UriComponents uriComponents = UriComponentsBuilder.fromHttpUrl(merchantHost).queryParams(params)
                    .build();

            return uriComponents.toUri();
        } catch (Exception e) {
            log.error("NTT Data fetch Token failed", e);
            throw new CustomException("CHECKSUM_GEN_FAILED", " gateway redirect URI cannot be generated");
        }
    }

    private String buildAuthRequestJson(Transaction transaction) {
        MerchDetails merchDetails = new MerchDetails();
        merchDetails.setMerchId(merchantId);
        merchDetails.setMerchTxnId(transaction.getTxnId());
        merchDetails.setUserId("");
        merchDetails.setPassword(DEFAULT_MERCH_PASSWORD);
        DateTimeFormatter myFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        merchDetails.setMerchTxnDate(myFormat.format(LocalDateTime.now(ZONE_ID)));
        PayDetails payDetails = new PayDetails();
        payDetails.setAmount(transaction.getTxnAmount());
        payDetails.setCustAccNo(transaction.getConsumerCode());
        payDetails.setTxnCurrency("INR");
        payDetails.setProduct("NSE");

        CustDetails custDetails = new CustDetails();
        custDetails.setCustEmail(transaction.getUser().getEmailId());
        custDetails.setCustMobile(transaction.getUser().getMobileNumber());

        HeadDetails headDetails = new HeadDetails();
        headDetails.setApi("AUTH");
        headDetails.setVersion("OTSv1.1");
        headDetails.setPlatform("FLASH");

        Extras extras = new Extras();
        extras.setUdf1("");
        extras.setUdf2("");
        extras.setUdf3("");
        extras.setUdf4("");
        extras.setUdf5("");

        PayInstrument payInstrument = new PayInstrument();
        payInstrument.setMerchDetails(merchDetails);
        payInstrument.setPayDetails(payDetails);
        payInstrument.setCustDetails(custDetails);
        payInstrument.setHeadDetails(headDetails);
        payInstrument.setExtras(extras);

        OtsTransaction otsTxn = new OtsTransaction();
        otsTxn.setPayInstrument(payInstrument);

        return new Gson().toJson(otsTxn);
    }

    private String fetchAtomTokenId(String encryptedData) {
        try {
            String serverResp = AipayService.getAtomTokenId(merchantId, encryptedData, merchantPathAtom);
            log.info("serverResp Result------: {}", serverResp);
            if (serverResp != null && serverResp.startsWith(MERCH_ID_PREFIX)) {
                return parseAtomTokenFromAuthResponse(serverResp);
            }
            throw new CustomException(null, "Auth API response is not Valid!! ");
        } catch (CustomException e) {
            throw e;
        } catch (Exception e) {
            log.error("Some Error Occured in token API Call", e);
            throw new CustomException(null, "Some Error Occured in token API Call");
        }
    }

    private String parseAtomTokenFromAuthResponse(String serverResp) {
        String decryptResponse = serverResp.split(ENC_DATA_SEPARATOR)[1];
        log.info("serrResp---: {}", decryptResponse);

        String decryptedData = AuthEncryption.getAuthDecrypted(decryptResponse, AUTH_DECRYPT_KEY);
        log.info("DecryptedData------: {}", decryptedData);

        ServerResponse serverResponse = new Gson().fromJson(decryptedData, ServerResponse.class);
        log.info("serverResponse-----: {}", serverResponse);
        String atomTokenId = serverResponse.getAtomTokenId();
        log.info("TokenId------------: {}", atomTokenId);
        return atomTokenId;
    }

    @Override
    public Transaction fetchStatus(Transaction currentStatus, Map<String, String> params) {
        try {
            log.info("NTT status fetch for txnId={}", currentStatus.getTxnId());
            String json = buildStatusRequestJson(currentStatus);
            log.info("Final JsonOutput----: {}", json);

            String encryptedData = AuthEncryption.getAuthEncrypted(json, AUTH_ENCRYPT_KEY);
            log.info("EncryptedData------: {}", encryptedData);

            return fetchAndTransformStatus(currentStatus, encryptedData);
        } catch (CustomException e) {
            throw e;
        } catch (Exception e) {
            log.error("NTT Data fetch status failed", e);
            throw new CustomException("CHECKSUM_GEN_FAILED", "Gateway Status API error!!!");
        }
    }

    private String buildStatusRequestJson(Transaction currentStatus) {
        MerchDetails merchDetails = new MerchDetails();
        merchDetails.setMerchId(merchantId);
        merchDetails.setMerchTxnId(currentStatus.getTxnId());
        merchDetails.setPassword(DEFAULT_MERCH_PASSWORD);
        DateTimeFormatter myFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        merchDetails.setMerchTxnDate(myFormat.format(LocalDateTime.now(ZONE_ID)));
        PayDetails payDetails = new PayDetails();
        payDetails.setAmount(currentStatus.getTxnAmount());
        payDetails.setTxnCurrency("INR");
        String signature = merchantId + DEFAULT_MERCH_PASSWORD + currentStatus.getTxnId()
                + currentStatus.getTxnAmount() + "INR" + "TXNVERIFICATION";
        payDetails.setSignature(AtomSignature.generateSignature(SIGNATURE_KEY, signature));

        HeadDetails headDetails = new HeadDetails();
        headDetails.setApi("TXNVERIFICATION");
        headDetails.setSource("OTS");

        PayInstrument payInstrument = new PayInstrument();
        payInstrument.setMerchDetails(merchDetails);
        payInstrument.setPayDetails(payDetails);
        payInstrument.setHeadDetails(headDetails);

        OtsTransaction otsTxn = new OtsTransaction();
        otsTxn.setPayInstrument(payInstrument);

        return new Gson().toJson(otsTxn);
    }

    private Transaction fetchAndTransformStatus(Transaction currentStatus, String encryptedData)
            throws JsonProcessingException {
        try {
            String serverResp = AipayService.getTransactionStatus(merchantId, encryptedData, merchantPathStatus);
            log.info("serverResp Result------: {}", serverResp);
            if (serverResp != null && serverResp.startsWith(ENC_DATA_PREFIX)) {
                String decryptedData = parseDecryptedStatusPayload(serverResp);
                if (!decryptedData.contains(STATUS_CODE_SUCCESS)) {
                    throw new CustomException(null, "Response from Fetch API is " + decryptedData);
                }
                ResponseParser resp = objectMapper.readValue(decryptedData, ResponseParser.class);
                return transformRawResponse(resp, currentStatus);
            }
            throw new CustomException(null, "Auth API response is not Valid!! ");
        } catch (CustomException e) {
            throw e;
        } catch (Exception e) {
            log.error("Some Error Occured in Status API Call", e);
            throw new CustomException(null, "Some Error Occured in Status API Call");
        }
    }

    private String parseDecryptedStatusPayload(String serverResp) {
        String decryptResponsee = serverResp.split(MERCH_ID_SEPARATOR)[0];
        String decryptResponse = decryptResponsee.split(ENC_DATA_PARAM)[1];
        log.info("serrResp---: {}", decryptResponse);

        String decryptedData = AuthEncryption.getAuthDecrypted(decryptResponse, AUTH_DECRYPT_KEY);
        log.info("DecryptedData------: {}", decryptedData);
        return decryptedData;
    }

    @Override
    public boolean isActive() {
        return active;
    }

    @Override
    public String gatewayName() {
        return GATEWAY_NAME;
    }

    @Override
    public String transactionIdKeyInResponse() {
        return "transactionId";
    }

    private Transaction transformRawResponse(ResponseParser resp, Transaction currentStatus) {
        Transaction.TxnStatusEnum status;

        if (resp != null && resp.getPayInstrument() != null) {
            if (resp.getPayInstrument().get(0).getResponseDetails().getStatusCode().equals(STATUS_CODE_SUCCESS)) {
                status = Transaction.TxnStatusEnum.SUCCESS;

                return Transaction.builder()
                        .txnId(currentStatus.getTxnId())
                        .txnAmount(resp.getPayInstrument().get(0).getPayDetails().getTotalAmount())
                        .txnStatus(status)
                        .gatewayTxnId(resp.getPayInstrument().get(0).getPayModeSpecificData().getBankDetails()
                                .getBankTxnId())
                        .gatewayStatusCode(resp.getPayInstrument().get(0).getResponseDetails().getStatusCode())
                        .gatewayStatusMsg(resp.getPayInstrument().get(0).getResponseDetails().getMessage())
                        .responseJson(resp)
                        .build();
            } else {
                if (resp.getPayInstrument().get(0).getResponseDetails().getStatusCode()
                        .equalsIgnoreCase(STATUS_CODE_PENDING)) {
                    status = Transaction.TxnStatusEnum.PENDING;
                } else {
                    status = Transaction.TxnStatusEnum.FAILURE;
                }
                return Transaction.builder()
                        .txnId(currentStatus.getTxnId())
                        .txnStatus(status)
                        .gatewayTxnId(resp.getPayInstrument().get(0).getPayModeSpecificData().getBankDetails()
                                .getBankTxnId())
                        .gatewayStatusCode(resp.getPayInstrument().get(0).getResponseDetails().getStatusCode())
                        .gatewayStatusMsg(resp.getPayInstrument().get(0).getResponseDetails().getMessage())
                        .responseJson(resp)
                        .build();
            }
        } else {
            log.error("Some Error Occured in Status API Call");
            throw new CustomException(null, "Some Error Occured in token API Call");
        }
    }

    private String getReturnUrl(String callbackUrl, String baseurl) {
        return UriComponentsBuilder.fromHttpUrl(baseurl).queryParam(originalReturnUrlKey, callbackUrl).build()
                .toUriString();
    }

    @Override
    public String generateRedirectFormData(Transaction transaction) {
        // NTTDATA uses redirect URI flow; form-based redirect is not supported.
        return null;
    }

}