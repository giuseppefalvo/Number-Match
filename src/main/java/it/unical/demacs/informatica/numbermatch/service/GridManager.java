package it.unical.demacs.informatica.numbermatch.service;

import it.unical.demacs.informatica.numbermatch.model.Cell;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class GridManager {

    public static final int COLUMN_COUNT = 9;
    public static final int INITIAL_NUMBER_COUNT = 36;

    private static final String CELL_STYLE = "cell";
    private static final String MATCHED_STYLE = "matched-cell";

    private final GridPane grid;
    private final Random random = new Random();

    public GridManager(GridPane grid) {
        this.grid = grid;
    }

    public void populateWithRandomNumbers() {
        reset();

        for (int index = 0; index < INITIAL_NUMBER_COUNT; index++) {
            int row = index / COLUMN_COUNT;
            int column = index % COLUMN_COUNT;
            int number = random.nextInt(1, 10);

            Label label = createCellLabel(number, row, column);
            grid.add(label, column, row);
        }
    }

    public void appendNumbers(List<Integer> numbers) {
        int[] position = getNextAvailableGridPosition();

        int column = position[0];
        int row = position[1];

        for (int number : numbers) {
            Label label = createCellLabel(number, row, column);
            grid.add(label, column, row);

            column++;

            if (column >= COLUMN_COUNT) {
                column = 0;
                row++;
            }
        }
    }

    private Label createCellLabel(
            int number,
            int row,
            int column
    ) {
        Label label = new Label(String.valueOf(number));

        label.getStyleClass().add(CELL_STYLE);
        label.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        label.setAlignment(Pos.CENTER);

        GridPane.setHgrow(label, Priority.ALWAYS);
        GridPane.setVgrow(label, Priority.ALWAYS);

        Cell cell = new Cell(row, column, number);

        // Collega la Label al model Cell
        label.setUserData(cell);

        return label;
    }

    public Cell getCell(Label label) {
        if (label == null) {
            return null;
        }

        Object userData = label.getUserData();

        if (userData instanceof Cell cell) {
            return cell;
        }

        throw new IllegalStateException(
                "La Label non è associata a una Cell"
        );
    }

    public List<Label> getAllLabels() {
        return grid.getChildren()
                .stream()
                .filter(Label.class::isInstance)
                .map(Label.class::cast)
                .toList();
    }

    public List<Cell> getAllCells() {
        return getAllLabels()
                .stream()
                .map(this::getCell)
                .toList();
    }

    public List<Label> getAvailableLabels() {
        return getAllLabels()
                .stream()
                .filter(label -> !isMatched(label))
                .toList();
    }

    public List<Cell> getAvailableCells() {
        return getAllCells()
                .stream()
                .filter(cell -> !isMatched(cell))
                .toList();
    }

    public List<Integer> getUnmatchedNumbers() {
        return getAvailableCells()
                .stream()
                .map(Cell::getValue)
                .toList();
    }

    public int[] getNextAvailableGridPosition() {
        int cellCount = getAllCells().size();

        int column = cellCount % COLUMN_COUNT;
        int row = cellCount / COLUMN_COUNT;

        return new int[]{column, row};
    }

    public Label getLabelAt(int row, int column) {
        for (Label label : getAllLabels()) {
            Cell cell = getCell(label);

            if (cell.getRow() == row
                    && cell.getCol() == column) {
                return label;
            }
        }

        return null;
    }

    public Cell getCellAt(int row, int column) {
        Label label = getLabelAt(row, column);

        return label == null
                ? null
                : getCell(label);
    }

    public int getRow(Label label) {
        return getCell(label).getRow();
    }

    public int getColumn(Label label) {
        return getCell(label).getCol();
    }

    public boolean isMatched(Label label) {
        Cell cell = getCell(label);
        return isMatched(cell);
    }

    public boolean isMatched(Cell cell) {
        return cell.getValue() == 0;
    }

    public void markMatched(Label label) {
        Cell cell = getCell(label);
        cell.setValue(0);
    }

    public boolean clearCompletedRowsAndIsGridEmpty() {
        int maxRow = getAllCells()
                .stream()
                .mapToInt(Cell::getRow)
                .max()
                .orElse(0);

        for (int row = 0; row <= maxRow; row++) {
            List<Label> rowLabels = new ArrayList<>();

            for (Label label : getAllLabels()) {
                Cell cell = getCell(label);

                if (cell.getRow() == row) {
                    rowLabels.add(label);
                }
            }

            boolean completed =
                    rowLabels.size() == COLUMN_COUNT
                            && rowLabels.stream().allMatch(this::isMatched);

            if (!completed) {
                continue;
            }

            grid.getChildren().removeAll(rowLabels);

            for (Node node : grid.getChildren()) {
                if (!(node instanceof Label label)) {
                    continue;
                }

                Cell cell = getCell(label);

                if (cell.getRow() > row) {
                    int newRow = cell.getRow() - 1;

                    cell.setRow(newRow);
                    GridPane.setRowIndex(label, newRow);
                }
            }

            row--;
            maxRow--;
        }

        return getAvailableCells().isEmpty();
    }

    public void reset() {
        grid.getChildren().removeIf(Label.class::isInstance);
    }
}