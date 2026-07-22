package it.unical.demacs.informatica.numbermatch.service.asp;

import java.lang.reflect.InvocationTargetException;

import it.unical.demacs.informatica.numbermatch.controller.NumberMatchController;
import it.unical.demacs.informatica.numbermatch.model.SelectMove;
import it.unical.mat.embasp.base.Callback;
import it.unical.mat.embasp.base.Output;
import it.unical.mat.embasp.languages.asp.AnswerSet;
import it.unical.mat.embasp.languages.asp.AnswerSets;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.util.Duration;

public class MyCallback implements Callback {

    private final NumberMatchController controller;

    public MyCallback(NumberMatchController controller) {
        this.controller = controller;
    }

    @Override
    public void callback(Output output) {
        if (!(output instanceof AnswerSets answers)) {
            return;
        }

        Platform.runLater(() -> processAnswerSets(answers));
    }

    private void processAnswerSets(AnswerSets answers) {
        for (AnswerSet answerSet : answers.getOptimalAnswerSets()) {
            try {
                for (Object atom : answerSet.getAtoms()) {
                    if (atom instanceof SelectMove move) {
                        scheduleMove(move);
                        return;
                    }
                }
            } catch (
                    IllegalAccessException |
                    InvocationTargetException |
                    NoSuchMethodException |
                    InstantiationException exception
            ) {
                throw new RuntimeException(
                        "Errore durante la lettura della risposta ASP",
                        exception
                );
            }
        }

        scheduleNumberAddition();
    }

    private void scheduleMove(SelectMove move) {
        PauseTransition pause =
                new PauseTransition(Duration.millis(500));

        pause.setOnFinished(event ->
                controller.playAspMove(
                        move.getX1(),
                        move.getY1(),
                        move.getX2(),
                        move.getY2(),
                        100 - move.getScore()
                )
        );

        pause.play();
    }

    private void scheduleNumberAddition() {
        if (controller.getContAddButton() <= 0) {
            return;
        }

        PauseTransition pause =
                new PauseTransition(Duration.millis(500));

        pause.setOnFinished(event ->
                controller.addNumbersFromAsp()
        );

        pause.play();
    }
}