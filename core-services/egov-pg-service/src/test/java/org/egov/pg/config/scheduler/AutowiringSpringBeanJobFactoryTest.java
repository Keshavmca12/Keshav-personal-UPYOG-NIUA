package org.egov.pg.config.scheduler;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.quartz.Job;
import org.quartz.JobBuilder;
import org.quartz.JobDetail;
import org.quartz.JobExecutionContext;
import org.quartz.spi.TriggerFiredBundle;
import org.springframework.beans.factory.config.AutowireCapableBeanFactory;
import org.springframework.context.ApplicationContext;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@RunWith(MockitoJUnitRunner.class)
public class AutowiringSpringBeanJobFactoryTest {

    @Mock
    private ApplicationContext applicationContext;

    @Test
    public void autowiresJobInstanceAfterCreation() throws Exception {
        AutowiringSpringBeanJobFactory factory = new AutowiringSpringBeanJobFactory();
        AutowireCapableBeanFactory beanFactory = mock(AutowireCapableBeanFactory.class);
        when(applicationContext.getAutowireCapableBeanFactory()).thenReturn(beanFactory);
        factory.setApplicationContext(applicationContext);

        TriggerFiredBundle bundle = new TriggerFiredBundle(
                JobBuilder.newJob(TestJob.class).withIdentity("testJob").build(),
                mock(org.quartz.spi.OperableTrigger.class),
                mock(org.quartz.Calendar.class),
                false,
                null,
                null,
                null,
                null);

        Object jobInstance = factory.createJobInstance(bundle);

        verify(beanFactory).autowireBean(jobInstance);
    }

    public static class TestJob implements Job {
        @Override
        public void execute(JobExecutionContext context) {
        }
    }
}