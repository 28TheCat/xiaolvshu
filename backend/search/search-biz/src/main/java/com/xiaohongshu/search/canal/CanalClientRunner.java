package com.xiaohongshu.search.canal;

import com.alibaba.otter.canal.client.CanalConnector;
import com.alibaba.otter.canal.client.CanalConnectors;
import com.alibaba.otter.canal.protocol.Message;
import com.alibaba.otter.canal.protocol.CanalEntry.Entry;
import com.alibaba.otter.canal.protocol.CanalEntry.EntryType;
import java.net.InetSocketAddress;
import java.util.concurrent.TimeUnit;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Long-polling Canal consumer. A batch is ACKed only after every row event is handled. */
@Component
@ConditionalOnProperty(prefix = "canal", name = "enabled", havingValue = "true")
public class CanalClientRunner implements ApplicationRunner, AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(CanalClientRunner.class);
    private final CanalProperties properties;
    private final List<CanalChangeHandler> changeHandlers;
    private final AtomicBoolean running = new AtomicBoolean();
    private volatile CanalConnector connector;
    private Thread worker;

    public CanalClientRunner(CanalProperties properties, List<CanalChangeHandler> changeHandlers) {
        this.properties = properties;
        this.changeHandlers = List.copyOf(changeHandlers);
    }

    @Override
    public void run(ApplicationArguments args) {
        running.set(true);
        worker = new Thread(this::consume, "canal-search-consumer");
        worker.setDaemon(true);
        worker.start();
    }

    private void consume() {
        while (running.get()) {
            try {
                CanalConnector active = connector;
                boolean created = active == null;
                if (active == null) {
                    active = CanalConnectors.newSingleConnector(
                            new InetSocketAddress(properties.getHost(), properties.getPort()),
                            properties.getDestination(), properties.getUsername(), properties.getPassword());
                    connector = active;
                }
                if (created || !active.checkValid()) {
                    active.connect();
                    active.subscribe(properties.getSubscribe());
                    active.rollback();
                    log.info("Connected to Canal {}:{}, destination={}, subscribe={}", properties.getHost(),
                            properties.getPort(), properties.getDestination(), properties.getSubscribe());
                }
                Message message = active.getWithoutAck(properties.getBatchSize(), properties.getPollTimeoutMs(),
                        TimeUnit.MILLISECONDS);
                if (message == null || message.getId() == -1 || message.getEntries().isEmpty()) {
                    continue;
                }
                for (Entry entry : message.getEntries()) {
                    if (entry.getEntryType() != EntryType.TRANSACTIONBEGIN
                            && entry.getEntryType() != EntryType.TRANSACTIONEND) {
                        for (CanalChangeHandler changeHandler : changeHandlers) {
                            changeHandler.handle(entry);
                        }
                    }
                }
                active.ack(message.getId());
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception exception) {
                log.error("Canal batch processing failed; rolling back and reconnecting", exception);
                CanalConnector active = connector;
                if (active != null) {
                    try { active.rollback(); } catch (Exception rollbackError) {
                        log.warn("Canal rollback failed", rollbackError);
                    }
                    try { active.disconnect(); } catch (Exception disconnectError) {
                        log.warn("Canal disconnect failed", disconnectError);
                    }
                    connector = null;
                }
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
        disconnect();
    }

    @Override
    public void close() {
        running.set(false);
        Thread current = worker;
        if (current != null) {
            current.interrupt();
            try { current.join(5000); } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
            }
        }
        disconnect();
    }

    private void disconnect() {
        CanalConnector active = connector;
        connector = null;
        if (active != null) {
            try { active.disconnect(); } catch (Exception exception) {
                log.warn("Failed to disconnect Canal client", exception);
            }
        }
    }
}
