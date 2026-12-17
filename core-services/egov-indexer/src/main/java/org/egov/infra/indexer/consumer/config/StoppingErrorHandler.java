package org.egov.infra.indexer.consumer.config;

import lombok.RequiredArgsConstructor;


import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.config.KafkaListenerEndpointRegistry;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class StoppingErrorHandler implements CommonErrorHandler {

  
  private final KafkaListenerEndpointRegistry kafkaListenerEndpointRegistry;
  
//  @Override
//  public void handle(Exception thrownException, ConsumerRecord<?, ?> record) {
//    kafkaListenerEndpointRegistry.stop();
//  }


}
