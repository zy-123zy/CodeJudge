package com.example.system.mq;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import static org.mockito.Mockito.*;

class EsSyncProducerTransactionTest {
    @Test
    void sendsOnlyAfterCommit() {
        var rabbit = mock(RabbitTemplate.class);
        var producer = new EsSyncProducer();
        ReflectionTestUtils.setField(producer, "rabbitTemplate", rabbit);
        TransactionSynchronizationManager.initSynchronization();
        try {
            producer.sendProblemUpdate("p1");
            producer.sendProblemListUpdate("l1");
            verifyNoInteractions(rabbit);
            TransactionSynchronizationManager.getSynchronizations().forEach(s -> s.afterCommit());
            verify(rabbit, times(2)).convertAndSend(anyString(), anyString(), any(Object.class));
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    void rollbackDoesNotPublish() {
        var rabbit = mock(RabbitTemplate.class);
        var producer = new EsSyncProducer();
        ReflectionTestUtils.setField(producer, "rabbitTemplate", rabbit);
        TransactionSynchronizationManager.initSynchronization();
        try {
            producer.sendProblemCreate("p1");
            TransactionSynchronizationManager.getSynchronizations().forEach(s ->
                    s.afterCompletion(org.springframework.transaction.support.TransactionSynchronization.STATUS_ROLLED_BACK));
            verifyNoInteractions(rabbit);
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }
}
