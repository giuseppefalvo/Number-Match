package it.unical.demacs.informatica.numbermatch.model;

import it.unical.mat.embasp.languages.Id;
import it.unical.mat.embasp.languages.Param;

import java.util.Objects;

@Id("cell")
public class Cell {
    @Param(0)
    private int row;
    @Param(1)
    private int col;
    @Param(2)
    private int value;

    public Cell() {}

    public Cell(int row, int col, int value) {
        this.row = row;
        this.col = col;
        this.value = value;
    }

    public int getRow() { return row; }
    public int getCol() { return col; }
    public int getValue() { return value; }

    public void setRow(int row) {this.row = row;}
    public void setCol(int col) {this.col = col;}
    public void setValue(int value) {this.value = value;}
}