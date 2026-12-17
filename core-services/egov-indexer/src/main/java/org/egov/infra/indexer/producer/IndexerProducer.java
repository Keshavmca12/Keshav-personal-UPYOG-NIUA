package org.egov.infra.indexer.producer;

import lombok.RequiredArgsConstructor;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class IndexerProducer {
	
	public static final Logger logger = LoggerFactory.getLogger(IndexerProducer.class);

	
    private final KafkaTemplate<String, Object> kafkaTemplate;
	
	/**
	 * Kafka Producer
	 * 
	 * @param topicName
	 * @param value
	 */
    public void producer(String topicName, Object value) {
    	kafkaTemplate.send(topicName, value);
    }

	public void producer(String topicName, String key, Object value) {
		kafkaTemplate.send(topicName, key, value);
	}

}
