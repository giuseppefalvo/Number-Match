package it.unical.demacs.informatica.numbermatch.service;

import it.unical.demacs.informatica.numbermatch.model.Cell;

import java.util.List;

public class GameRules {

    public static final int TARGET_SUM = 10;

    private static final int ROW_COMPLETION_BONUS = 10;

    private final GridManager gridManager;

    public GameRules(GridManager gridManager) {
        this.gridManager = gridManager;
    }

    public MoveEvaluation evaluate(
            Cell first,
            Cell second
    ) {
        if (first == null
                || second == null
                || first == second
                || first.getValue() == 0
                || second.getValue() == 0) {
            return MoveEvaluation.incompatible();
        }

        boolean valuesCompatible =
                first.getValue() == second.getValue()
                        || first.getValue() + second.getValue() == TARGET_SUM;

        if (!valuesCompatible) {
            return MoveEvaluation.incompatible();
        }

        ConnectionResult connection =
                evaluateConnection(first, second);

        if (!connection.connectable()) {
            return MoveEvaluation.incompatible();
        }

        int score = calculateScore(
                first,
                second,
                connection.middleCount()
        );

        return new MoveEvaluation(
                true,
                score,
                connection.middleCount()
        );
    }

    public boolean isCompatible(
            Cell first,
            Cell second
    ) {
        return evaluate(first, second).compatible();
    }

    public int countAvailableMoves() {
        int count = 0;

        List<Cell> cells = gridManager.getAvailableCells();

        for (int i = 0; i < cells.size(); i++) {
            for (int j = i + 1; j < cells.size(); j++) {
                if (isCompatible(cells.get(i), cells.get(j))) {
                    count++;
                }
            }
        }

        return count;
    }

    private ConnectionResult evaluateConnection(
            Cell first,
            Cell second
    ) {
        int row1 = first.getRow();
        int col1 = first.getCol();

        int row2 = second.getRow();
        int col2 = second.getCol();

        boolean sameRow = row1 == row2;
        boolean sameColumn = col1 == col2;
        boolean sameDiagonal =
                Math.abs(row2 - row1) == Math.abs(col2 - col1);

        if (sameRow || sameColumn || sameDiagonal) {
            return evaluateDirectPath(
                    row1,
                    col1,
                    row2,
                    col2
            );
        }

        if (Math.abs(row1 - row2) == 1) {
            return evaluateRowJump(
                    row1,
                    col1,
                    row2,
                    col2
            );
        }

        return ConnectionResult.blocked();
    }

    private ConnectionResult evaluateDirectPath(
            int row1,
            int col1,
            int row2,
            int col2
    ) {
        int rowStep = Integer.compare(row2, row1);
        int columnStep = Integer.compare(col2, col1);

        int row = row1 + rowStep;
        int column = col1 + columnStep;

        int middleCount = 0;

        while (row != row2 || column != col2) {
            Cell middle = gridManager.getCellAt(row, column);

            if (middle != null) {
                if (!gridManager.isMatched(middle)) {
                    return ConnectionResult.blocked();
                }

                middleCount++;
            }

            row += rowStep;
            column += columnStep;
        }

        return new ConnectionResult(true, middleCount);
    }

    private ConnectionResult evaluateRowJump(
            int row1,
            int col1,
            int row2,
            int col2
    ) {
        int firstRow = Math.min(row1, row2);
        int secondRow = Math.max(row1, row2);

        int firstColumn =
                firstRow == row1 ? col1 : col2;

        int secondColumn =
                secondRow == row2 ? col2 : col1;

        ConnectionResult endOfFirstRow =
                evaluateDirectPath(
                        firstRow,
                        firstColumn,
                        firstRow,
                        GridManager.COLUMN_COUNT
                );

        if (!endOfFirstRow.connectable()) {
            return ConnectionResult.blocked();
        }

        ConnectionResult startOfSecondRow =
                evaluateDirectPath(
                        secondRow,
                        -1,
                        secondRow,
                        secondColumn
                );

        if (!startOfSecondRow.connectable()) {
            return ConnectionResult.blocked();
        }

        return new ConnectionResult(
                true,
                endOfFirstRow.middleCount()
                        + startOfSecondRow.middleCount()
        );
    }

    private int calculateScore(
            Cell first,
            Cell second,
            int middleCount
    ) {
        int row1 = first.getRow();
        int col1 = first.getCol();

        int row2 = second.getRow();
        int col2 = second.getCol();

        boolean straightConnection =
                row1 == row2
                        || col1 == col2
                        || Math.abs(row2 - row1)
                        == Math.abs(col2 - col1);

        int score;

        if (straightConnection) {
            score = middleCount == 0 ? 1 : 4;
        } else {
            score = middleCount == 0 ? 2 : 4;
        }

        if (row1 == row2) {
            if (areOnlyTwoUnmatchedInRow(
                    row1,
                    first,
                    second
            )) {
                score += ROW_COMPLETION_BONUS;
            }
        } else {
            boolean firstAlone =
                    isOnlyUnmatchedInRow(row1, first);

            boolean secondAlone =
                    isOnlyUnmatchedInRow(row2, second);

            if (firstAlone || secondAlone) {
                score += ROW_COMPLETION_BONUS;
            }
        }

        return score;
    }

    private boolean isOnlyUnmatchedInRow(
            int row,
            Cell excluded
    ) {
        for (Cell cell : gridManager.getAllCells()) {
            if (cell == excluded) {
                continue;
            }

            if (cell.getRow() == row
                    && !gridManager.isMatched(cell)) {
                return false;
            }
        }

        return true;
    }

    private boolean areOnlyTwoUnmatchedInRow(
            int row,
            Cell first,
            Cell second
    ) {
        int unmatchedCount = 0;

        for (Cell cell : gridManager.getAllCells()) {
            if (cell.getRow() != row
                    || gridManager.isMatched(cell)) {
                continue;
            }

            if (cell != first && cell != second) {
                return false;
            }

            unmatchedCount++;
        }

        return unmatchedCount == 2;
    }

    public record MoveEvaluation(
            boolean compatible,
            int score,
            int middleCount
    ) {
        public static MoveEvaluation incompatible() {
            return new MoveEvaluation(false, 0, 0);
        }
    }

    private record ConnectionResult(
            boolean connectable,
            int middleCount
    ) {
        private static ConnectionResult blocked() {
            return new ConnectionResult(false, 0);
        }
    }
}