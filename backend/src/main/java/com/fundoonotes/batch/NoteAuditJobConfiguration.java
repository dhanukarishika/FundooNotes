package com.fundoonotes.batch;

import com.fundoonotes.entity.Note;
import jakarta.persistence.EntityManagerFactory;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.database.JpaPagingItemReader;
import org.springframework.batch.item.database.builder.JpaPagingItemReaderBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
public class NoteAuditJobConfiguration {
    @Bean
    @StepScope
    public JpaPagingItemReader<Note> noteAuditReader(EntityManagerFactory entityManagerFactory) {
        return new JpaPagingItemReaderBuilder<Note>()
                .name("noteAuditReader")
                .entityManagerFactory(entityManagerFactory)
                .queryString("select n from Note n order by n.id")
                .pageSize(20)
                .build();
    }

    @Bean
    public Step noteAuditStep(JobRepository repository,
            PlatformTransactionManager transactionManager,
            JpaPagingItemReader<Note> noteAuditReader,
            NoteAuditProcessor processor, NoteAuditWriter writer) {
        return new StepBuilder("noteAuditStep", repository)
                .<Note, NoteAuditRow>chunk(20, transactionManager)
                .reader(noteAuditReader)
                .processor(processor)
                .writer(writer)
                .build();
    }

    @Bean
    public Job noteAuditJob(JobRepository repository, Step noteAuditStep) {
        return new JobBuilder("noteAuditJob", repository).start(noteAuditStep).build();
    }
}
