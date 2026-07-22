module it.unical.demacs.informatica.numbermatch {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.logging;
    requires org.antlr.antlr4.runtime;
    requires java.desktop;
    requires java.prefs;

    exports it.unical.demacs.informatica.numbermatch;
    opens it.unical.demacs.informatica.numbermatch.controller to javafx.fxml;
    opens it.unical.demacs.informatica.numbermatch.model;
}