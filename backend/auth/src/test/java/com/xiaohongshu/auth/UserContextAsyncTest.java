package com.xiaohongshu.auth;

import com.xiaohongshu.auth.config.UserContextAsyncConfig;
import com.xiaohongshu.common.UserContext;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.task.TaskExecutionAutoConfiguration;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

@SpringJUnitConfig({UserContextAsyncConfig.class, UserContextAsyncTest.AsyncReader.class})
@ImportAutoConfiguration(TaskExecutionAutoConfiguration.class)
@TestPropertySource(properties = "spring.task.execution.pool.core-size=1")
class UserContextAsyncTest {
    @Autowired AsyncTaskExecutor executor;
    @Autowired AsyncReader reader;

    @Test
    void asyncTaskUsesSubmissionIdentityAndDoesNotLeakIntoTheNextTask() throws Exception {
        var releaseWorker = new CountDownLatch(1);
        var blocker = executor.submit(() -> releaseWorker.await(10, TimeUnit.SECONDS));
        try {
            UserContext.setUserId(42);
            var first = reader.currentUserId();
            UserContext.setUserId(73);
            var second = reader.currentUserId();
            UserContext.clear();
            var anonymous = reader.currentUserId();
            releaseWorker.countDown();

            assertEquals(42L, first.get(10, TimeUnit.SECONDS));
            assertEquals(73L, second.get(10, TimeUnit.SECONDS));
            assertNull(anonymous.get(10, TimeUnit.SECONDS));
        } finally {
            UserContext.clear();
            releaseWorker.countDown();
            blocker.get(10, TimeUnit.SECONDS);
        }
    }

    @Test
    void newThreadDoesNotInheritRequestIdentity() throws Exception {
        try {
            UserContext.setUserId(42);
            var task = new FutureTask<>(UserContext::getUserId);
            new Thread(task).start();
            assertNull(task.get(10, TimeUnit.SECONDS));
        } finally {
            UserContext.clear();
        }
    }

    static class AsyncReader {
        @Async
        public CompletableFuture<Long> currentUserId() {
            return CompletableFuture.completedFuture(UserContext.getUserId());
        }
    }
}
