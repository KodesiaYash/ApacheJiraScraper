package com.apache.jira.llmdata.scrapescheduler.config;

import com.apache.jira.llmdata.scrapescheduler.control.job.JiraScrapeJob;
import org.quartz.CronScheduleBuilder;
import org.quartz.JobBuilder;
import org.quartz.JobDetail;
import org.quartz.Trigger;
import org.quartz.TriggerBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class QuartzConfig {

    @Bean
    public JobDetail jiraJobDetail() {
        return JobBuilder.newJob(JiraScrapeJob.class)
                .withIdentity("jiraScrapeJob")
                .storeDurably()
                .build();
    }

    @Bean
    public Trigger jiraTrigger(JobDetail jiraJobDetail) {
        return TriggerBuilder.newTrigger()
                .forJob(jiraJobDetail)
                .withIdentity("jiraTrigger")
                // every 6 hours
                .withSchedule(CronScheduleBuilder.cronSchedule("0 0 */6 * * ?"))
                .build();
    }
}
