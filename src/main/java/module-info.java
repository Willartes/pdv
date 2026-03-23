module br.com.pdv {
    // Core Java
    requires transitive java.sql;
    requires java.desktop;

    // JavaFX
    requires transitive javafx.controls;
    requires transitive javafx.fxml;
    requires transitive javafx.graphics;
    requires transitive javafx.base;

    // Third-party
    requires org.xerial.sqlitejdbc;
    requires itextpdf;
    requires transitive org.slf4j;
    requires ch.qos.logback.classic;
    requires ch.qos.logback.core;

    // Exports
    exports br.com.pdv.application;
    exports br.com.pdv.controller;
    exports br.com.pdv.util;
    exports br.com.pdv.relatorio;
    exports br.com.pdv.dao;
    exports br.com.pdv.model;
    exports br.com.pdv.service;
    exports br.com.pdv.exception;

    // FXML controller injection
    opens br.com.pdv.application to javafx.graphics, javafx.fxml;
    opens br.com.pdv.model to javafx.base;
    opens br.com.pdv.controller to javafx.fxml;
}
