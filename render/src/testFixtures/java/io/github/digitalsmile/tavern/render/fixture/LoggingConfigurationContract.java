package io.github.digitalsmile.tavern.render.fixture;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.joran.JoranConfigurator;
import ch.qos.logback.core.status.Status;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Logback is an application's SLF4J backend, and the `logback.xml` it ships loads cleanly (ADR 0039). An
/// application's test extends it to check its own: the `logback.xml` of its main resources, the one on its
/// classpath. The applications bring Logback to their tests; these fixtures only compile against it.
public abstract class LoggingConfigurationContract {

    @Test
    void slf4jLogsThroughLogback() {
        assertInstanceOf(LoggerContext.class, LoggerFactory.getILoggerFactory());
    }

    @Test
    void theShippedConfigurationLoads() throws Exception {
        var url = getClass().getResource("/logback.xml");
        assertNotNull(url, "logback.xml");
        var context = new LoggerContext();
        try {
            var configurator = new JoranConfigurator();
            configurator.setContext(context);
            configurator.doConfigure(url);
            var errors = context.getStatusManager().getCopyOfStatusList().stream()
                    .filter(status -> status.getLevel() >= Status.WARN).toList();
            assertTrue(errors.isEmpty(), errors::toString);
            assertEquals(Level.INFO, context.getLogger("dev.goldberry").getLevel());
            assertEquals(Level.INFO, context.getLogger("io.github.digitalsmile.tavern").getLevel());
            assertEquals(Level.WARN, context.getLogger(Logger.ROOT_LOGGER_NAME).getLevel());
        } finally {
            context.stop();
        }
    }
}
