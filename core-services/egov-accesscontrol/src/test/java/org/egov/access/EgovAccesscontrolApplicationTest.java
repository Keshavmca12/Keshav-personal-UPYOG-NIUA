package org.egov.access;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.context.junit4.SpringRunner;

import com.fasterxml.jackson.databind.ObjectMapper;

@RunWith(SpringRunner.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
public class EgovAccesscontrolApplicationTest {

	@Autowired
	private ApplicationContext applicationContext;

	@Test
	public void contextLoadsAndExposesJsonBeans() {
		assertThat(applicationContext.getBean(MappingJackson2HttpMessageConverter.class)).isNotNull();
		assertThat(applicationContext.getBean(ObjectMapper.class)).isNotNull();
		assertThat(applicationContext.getBean(EgovAccesscontrolApplication.class)).isNotNull();
	}

}