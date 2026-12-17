package org.egov.pg.config.scheduler;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.quartz.Trigger;
import org.springframework.context.ApplicationContext;
import org.springframework.scheduling.quartz.SchedulerFactoryBean;
import org.springframework.transaction.PlatformTransactionManager;

import javax.sql.DataSource;
import java.util.Collections;

import static org.junit.Assert.assertNotNull;
import static org.mockito.Mockito.when;

@RunWith(MockitoJUnitRunner.Silent.class)
public class QuartzConfigTest {

    @Mock
    private PlatformTransactionManager transactionManager;

    @Mock
    private ApplicationContext applicationContext;

    @Mock
    private Trigger trigger;

    private final QuartzConfig quartzConfig = new QuartzConfig();

    @Test
    public void quartzSchedulerBeanIsConfigured() {
        when(trigger.getKey()).thenReturn(org.quartz.TriggerKey.triggerKey("test"));

        DataSource dataSource = org.mockito.Mockito.mock(DataSource.class);
        SchedulerFactoryBean schedulerFactoryBean = quartzConfig.quartzScheduler(dataSource, transactionManager,
                applicationContext, Collections.singletonList(trigger));

        assertNotNull(schedulerFactoryBean);
    }

    @Test
    public void quartzDataSourceBeanCanBeCreated() {
        assertNotNull(quartzConfig.quartzDataSource());
    }

    @Test
    public void postConstructInitDoesNotFailTest() throws Exception {
        java.lang.reflect.Method init = QuartzConfig.class.getDeclaredMethod("init");
        init.setAccessible(true);
        init.invoke(quartzConfig);
    }
}