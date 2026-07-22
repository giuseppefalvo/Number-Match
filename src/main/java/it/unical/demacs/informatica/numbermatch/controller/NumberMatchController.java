package it.unical.demacs.informatica.numbermatch.controller;

import it.unical.demacs.informatica.numbermatch.model.Cell;
import it.unical.demacs.informatica.numbermatch.model.Move;
import it.unical.demacs.informatica.numbermatch.model.SelectMove;
import it.unical.demacs.informatica.numbermatch.service.GameRules;
import it.unical.demacs.informatica.numbermatch.service.GridManager;
import it.unical.demacs.informatica.numbermatch.service.asp.MyCallback;
import it.unical.mat.embasp.base.Handler;
import it.unical.mat.embasp.base.OptionDescriptor;
import it.unical.mat.embasp.languages.asp.ASPInputProgram;
import it.unical.mat.embasp.languages.asp.ASPMapper;
import it.unical.mat.embasp.platforms.desktop.DesktopHandler;
import it.unical.mat.embasp.specializations.dlv2.desktop.DLV2DesktopService;
import javafx.animation.PauseTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.SequentialTransition;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.GridPane;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.prefs.Preferences;

public class NumberMatchController {

    private static final String ENCODING_RESOURCE =
            "src/main/resources/encodings/number-match";
    private static final String DLV_EXECUTABLE = "lib/dlv.exe";
    private static final int ASP_BASE_SCORE = 100;
    private static final int LEVEL_BONUS = 150;

    @FXML private ScrollPane scrollPane;
    @FXML private GridPane gridNumber;
    @FXML private Label contLevel;
    @FXML private Label contCurrentScore;
    @FXML private Label contBestScore;
    @FXML private Label contAddButton;
    @FXML private Label contHelpButton;
    @FXML private Button newGameButton;

    private final List<Label> numbersSelected = new ArrayList<>();

    private GridManager gridManager;
    private GameRules gameRules;
    private Handler aspHandler;
    private Preferences preferences;

    private int score;
    private int bestScore;
    private boolean resolvingMove;

    @FXML
    public void initialize() {
        gridManager = new GridManager(gridNumber);
        gameRules = new GameRules(gridManager);

        initializeAspHandler();
        registerAspClasses();
        loadPreferences();

        gridManager.populateWithRandomNumbers();
        updateInputProgramWithCurrentGrid();

        Platform.runLater(() -> {
            gridNumber.requestLayout();
            scrollPane.setVvalue(0.0);
        });
    }

    private void initializeAspHandler() {
        aspHandler = new DesktopHandler(
                new DLV2DesktopService(DLV_EXECUTABLE)
        );

        aspHandler.addOption(new OptionDescriptor("--printonlyoptimum"));
    }

    private void registerAspClasses() {
        try {
            ASPMapper mapper = ASPMapper.getInstance();
            mapper.registerClass(Cell.class);
            mapper.registerClass(Move.class);
            mapper.registerClass(SelectMove.class);
        } catch (Exception exception) {
            exception.printStackTrace();
        }
    }

    private void addAspEncoding() {
        ASPInputProgram encoding = new ASPInputProgram();

        try {
            encoding.addFilesPath(ENCODING_RESOURCE);
            aspHandler.addProgram(encoding);
        } catch (Exception exception) {
            exception.printStackTrace();
        }
    }

    private void loadPreferences() {
        preferences = Preferences.userNodeForPackage(NumberMatchController.class);
        bestScore = preferences.getInt("bestScore", 0);
        contBestScore.setText(String.valueOf(bestScore));
    }

    @FXML
    public void newGameClick(MouseEvent event) {
        try {
            Parent root = FXMLLoader.load(
                    getClass().getResource(
                            "/it/unical/demacs/informatica/numbermatch/number-match.fxml"
                    )
            );

            Stage stage = (Stage) newGameButton.getScene().getWindow();
            stage.getScene().setRoot(root);
        } catch (IOException exception) {
            exception.printStackTrace();
        }
    }

    @FXML
    public void addNumberClick(MouseEvent event) {
        int additionsRemaining = Integer.parseInt(contAddButton.getText());
        if (additionsRemaining <= 0) {
            return;
        }

        contAddButton.setText(String.valueOf(additionsRemaining - 1));
        gridManager.appendNumbers(gridManager.getUnmatchedNumbers());
        updateInputProgramWithCurrentGrid();
    }

    @FXML
    public boolean helpButtonClick(MouseEvent event) {
        int hintsRemaining = Integer.parseInt(contHelpButton.getText());
        if (hintsRemaining <= 0 || gameRules.countAvailableMoves() == 0) {
            return false;
        }

        contHelpButton.setText(String.valueOf(hintsRemaining - 1));

        List<Label> availableLabels = gridManager.getAvailableLabels();
        clearHintStyles(availableLabels);

        for (int i = 0; i < availableLabels.size(); i++) {
            for (int j = i + 1; j < availableLabels.size(); j++) {
                Label first = availableLabels.get(i);
                Label second = availableLabels.get(j);

                Cell firstCell = gridManager.getCell(first);
                Cell secondCell = gridManager.getCell(second);

                if (gameRules.isCompatible(firstCell, secondCell)) {
                    applyHintEffect(first, second);
                    return true;
                }
            }
        }

        return false;
    }

    private void clearHintStyles(List<Label> labels) {
        for (Label label : labels) {
            label.getStyleClass().remove("hint-cell");
        }
    }

    private void applyHintEffect(Label first, Label second) {
        first.getStyleClass().add("hint-cell");
        second.getStyleClass().add("hint-cell");

        PauseTransition pause = new PauseTransition(Duration.seconds(2));
        pause.setOnFinished(event -> {
            first.getStyleClass().remove("hint-cell");
            second.getStyleClass().remove("hint-cell");
        });
        pause.play();
    }

    @FXML
    public void gridPaneClick(MouseEvent event) {
        if (resolvingMove) {
            return;
        }

        Label clickedLabel = extractClickedLabel(event);

        if (clickedLabel == null
                || gridManager.isMatched(clickedLabel)) {
            return;
        }

        toggleSelection(clickedLabel);

        if (numbersSelected.size() != 2) {
            return;
        }

        Label firstLabel = numbersSelected.get(0);
        Label secondLabel = numbersSelected.get(1);

        Cell firstCell = gridManager.getCell(firstLabel);
        Cell secondCell = gridManager.getCell(secondLabel);

        GameRules.MoveEvaluation evaluation =
                gameRules.evaluate(firstCell, secondCell);

        if (evaluation.compatible()) {
            handleSuccessfulMatch(
                    firstLabel,
                    secondLabel,
                    evaluation.score()
            );
        } else {
            handleFailedMatch();
        }
    }

    private Label extractClickedLabel(MouseEvent event) {
        Node node = event.getPickResult().getIntersectedNode();

        while (node != null && !(node instanceof Label)) {
            node = node.getParent();
        }

        return node instanceof Label label ? label : null;
    }

    private void toggleSelection(Label label) {
        if (numbersSelected.contains(label)) {
            label.getStyleClass().remove("selected-cell");
            numbersSelected.remove(label);
            return;
        }

        label.getStyleClass().add("selected-cell");
        numbersSelected.add(label);
    }

    private void handleSuccessfulMatch(Label first, Label second, int moveScore) {
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(() -> handleSuccessfulMatch(first, second, moveScore));
            return;
        }

        resolvingMove = true;
        List<Label> matchedLabels = List.of(first, second);
        numbersSelected.clear();

        for (Label label : matchedLabels) {
            updateLabelForMatched(label);
        }

        score += moveScore;
        contCurrentScore.setText(String.valueOf(score));

        PauseTransition pause = new PauseTransition(Duration.seconds(0.5));
        pause.setOnFinished(event -> {
            for (Label label : matchedLabels) {
                gridManager.markMatched(label);

                label.getStyleClass().remove("matched-temp");
                label.getStyleClass().add("matched-cell");
            }

            PauseTransition after =
                    new PauseTransition(Duration.millis(100));

            after.setOnFinished(innerEvent -> {
                boolean gridEmpty =
                        gridManager.clearCompletedRowsAndIsGridEmpty();

                if (gridEmpty) {
                    nextLevel();
                }

                checkGameOverCondition();
                updateInputProgramWithCurrentGrid();
                resolvingMove = false;
            });

            after.play();
        });
        pause.play();
    }

    private void handleFailedMatch() {
        resolvingMove = true;
        List<Label> failedLabels = new ArrayList<>(numbersSelected);
        numbersSelected.clear();

        for (Label label : failedLabels) {
            label.getStyleClass().removeAll(
                    "selected-cell",
                    "matched-temp",
                    "matched-cell"
            );
            label.getStyleClass().add("not-matched");
        }

        PauseTransition pause = new PauseTransition(Duration.seconds(0.5));
        pause.setOnFinished(event -> {
            for (Label label : failedLabels) {
                label.getStyleClass().remove("not-matched");
            }
            resolvingMove = false;
        });
        pause.play();
    }

    private void updateLabelForMatched(Label label) {
        label.getStyleClass().removeAll(
                "selected-cell",
                "not-matched",
                "matched-cell",
                "matched-temp"
        );
        label.getStyleClass().add("matched-temp");
        label.setMouseTransparent(true);
    }

    private void updateInputProgramWithCurrentGrid() {
        aspHandler.removeAll();
        addAspEncoding();

        ASPInputProgram facts = new ASPInputProgram();

        List<Cell> activeCells = new ArrayList<>();

        for (Cell cell : gridManager.getAllCells()) {
            try {
                facts.addObjectInput(cell);

                if (cell.getValue() != 0) {
                    activeCells.add(cell);
                }
            } catch (Exception exception) {
                exception.printStackTrace();
            }
        }

        for (int i = 0; i < activeCells.size(); i++) {
            for (int j = i + 1; j < activeCells.size(); j++) {
                Cell first = activeCells.get(i);
                Cell second = activeCells.get(j);

                GameRules.MoveEvaluation evaluation =
                        gameRules.evaluate(first, second);

                if (!evaluation.compatible()) {
                    continue;
                }

                Move move = new Move(
                        first.getRow(),
                        first.getCol(),
                        second.getRow(),
                        second.getCol(),
                        ASP_BASE_SCORE - evaluation.score()
                );

                try {
                    facts.addObjectInput(move);
                } catch (Exception exception) {
                    exception.printStackTrace();
                }
            }
        }

        aspHandler.addProgram(facts);
        aspHandler.startAsync(new MyCallback(this));
    }

    private void checkGameOverCondition() {
        int availableMoves = gameRules.countAvailableMoves();
        int additionsRemaining = Integer.parseInt(contAddButton.getText());

        if (availableMoves != 0 || additionsRemaining != 0) {
            return;
        }

        System.out.println("Hai perso!");

        if (score > bestScore) {
            bestScore = score;
            preferences.putInt("bestScore", bestScore);
            contBestScore.setText(String.valueOf(bestScore));
        }

        playNewGameButtonPulse();
    }

    private void playNewGameButtonPulse() {
        ScaleTransition scaleUp = new ScaleTransition(
                Duration.seconds(0.3),
                newGameButton
        );
        scaleUp.setToX(1.15);
        scaleUp.setToY(1.15);

        ScaleTransition scaleDown = new ScaleTransition(
                Duration.seconds(0.3),
                newGameButton
        );
        scaleDown.setToX(1.0);
        scaleDown.setToY(1.0);

        SequentialTransition pulse = new SequentialTransition(scaleUp, scaleDown);
        pulse.setCycleCount(15);
        pulse.play();
    }

    private void nextLevel() {
        int currentLevel = Integer.parseInt(contLevel.getText());
        contLevel.setText(String.valueOf(currentLevel + 1));
        contAddButton.setText("5");

        score += LEVEL_BONUS;
        contCurrentScore.setText(String.valueOf(score));

        numbersSelected.clear();
        gridManager.populateWithRandomNumbers();
        scrollPane.setVvalue(0.0);
    }

    public int getContAddButton() {
        return Integer.parseInt(contAddButton.getText());
    }

    public void playAspMove(
            int row1,
            int col1,
            int row2,
            int col2,
            int moveScore
    ) {
        Label firstLabel =
                gridManager.getLabelAt(row1, col1);

        Label secondLabel =
                gridManager.getLabelAt(row2, col2);

        if (firstLabel == null || secondLabel == null) {
            return;
        }

        Cell firstCell = gridManager.getCell(firstLabel);
        Cell secondCell = gridManager.getCell(secondLabel);

        if (gridManager.isMatched(firstCell)
                || gridManager.isMatched(secondCell)) {
            return;
        }

        numbersSelected.clear();
        numbersSelected.add(firstLabel);
        numbersSelected.add(secondLabel);

        handleSuccessfulMatch(
                firstLabel,
                secondLabel,
                moveScore
        );
    }

    public void addNumbersFromAsp() {
        addNumberClick(null);
    }
}