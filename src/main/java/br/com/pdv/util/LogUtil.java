package br.com.pdv.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Utilitário de log centralizado usando SLF4J/Logback.
 */
public class LogUtil {

    private LogUtil() {}

    public static Logger getLogger(Class<?> clazz) {
        return LoggerFactory.getLogger(clazz);
    }

    public static void info(Class<?> clazz, String msg) {
        LoggerFactory.getLogger(clazz).info(msg);
    }

    public static void warn(Class<?> clazz, String msg) {
        LoggerFactory.getLogger(clazz).warn(msg);
    }

    public static void error(Class<?> clazz, String msg, Throwable t) {
        LoggerFactory.getLogger(clazz).error(msg, t);
    }

    public static void error(Class<?> clazz, String msg) {
        LoggerFactory.getLogger(clazz).error(msg);
    }

    public static void debug(Class<?> clazz, String msg) {
        LoggerFactory.getLogger(clazz).debug(msg);
    }
}
// Already defined above - this file is complete
