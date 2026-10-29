package pe.edu.utp.simap.logging;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.slf4j.LoggerFactory;

import java.util.List;

/** Captura en memoria lo que se escribe en un logger de Logback, para verificarlo en las pruebas. */
final class CapturaLog implements AutoCloseable {
    private final Logger logger;
    private final ListAppender<ILoggingEvent> lista = new ListAppender<>();
    private final Level nivelAnterior;
    private final boolean aditivoAnterior;

    CapturaLog(String nombreLogger) {
        logger = (Logger) LoggerFactory.getLogger(nombreLogger);
        nivelAnterior = logger.getLevel();
        aditivoAnterior = logger.isAdditive();
        logger.setLevel(Level.DEBUG);
        logger.setAdditive(false); // no ensucia la consola de las pruebas
        lista.start();
        logger.addAppender(lista);
    }

    List<ILoggingEvent> eventos() {
        return lista.list;
    }

    String ultimo() {
        return lista.list.get(lista.list.size() - 1).getFormattedMessage();
    }

    @Override
    public void close() {
        logger.detachAppender(lista);
        logger.setLevel(nivelAnterior);
        logger.setAdditive(aditivoAnterior);
    }
}
