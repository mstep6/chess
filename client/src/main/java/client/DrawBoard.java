package client;

import chess.*;
import ui.EscapeSequences;

import java.util.Collection;

public class DrawBoard {
    public void drawLabeledColumns(String[] columns) {
        System.out.print(EscapeSequences.SET_BG_COLOR_LIGHT_GREY + "   ");
        System.out.print(EscapeSequences.SET_TEXT_COLOR_BLACK);
        for (var letter : columns) {
            System.out.print(" " + letter + " ");
        }
        System.out.print("   " + EscapeSequences.RESET_BG_COLOR);
        System.out.print(EscapeSequences.RESET_TEXT_COLOR);
    }

    public String switchColors(String currColor) {
        if (currColor.equals(EscapeSequences.SET_BG_COLOR_DARK_GREEN)) {
            return EscapeSequences.SET_BG_COLOR_WHITE;
        }
        return EscapeSequences.SET_BG_COLOR_DARK_GREEN;
    }

    public String getPieceType(ChessPiece piece) {
        ChessPiece.PieceType pieceType = piece.getPieceType();
        String pieceChar = "";
        if (pieceType.equals(ChessPiece.PieceType.PAWN)) {
            pieceChar = "P";
        } else if (pieceType.equals(ChessPiece.PieceType.ROOK)) {
            pieceChar = "R";
        } else if (pieceType.equals(ChessPiece.PieceType.BISHOP)) {
            pieceChar = "B";
        } else if (pieceType.equals(ChessPiece.PieceType.KNIGHT)) {
            pieceChar = "N";
        } else if (pieceType.equals(ChessPiece.PieceType.KING)) {
            pieceChar = "K";
        } else if (pieceType.equals(ChessPiece.PieceType.QUEEN)) {
            pieceChar = "Q";
        }
        return pieceChar;
    }

    public void drawBoardSquares(ChessBoard chessBoard, int i, int j, String squareColor, String textColor) {
        ChessPosition currPos = new ChessPosition(i + 1, j + 1);
        ChessPiece piece = chessBoard.getPiece(currPos);
        if (piece == null) {
            System.out.print(squareColor + "   ");
        } else {
            if (piece.getTeamColor().equals(ChessGame.TeamColor.BLACK)) {
                textColor = EscapeSequences.SET_TEXT_COLOR_BLACK;
            } else {
                textColor = EscapeSequences.SET_TEXT_COLOR_BLUE;
            }
            String pieceChar = getPieceType(piece);
            System.out.print(squareColor + textColor + " " + pieceChar + " ");
        }
    }

    public void drawWhite(ChessBoard chessBoard) {
        System.out.print("\n");
        String[] columns = new String[]{"a", "b", "c", "d", "e", "f", "g", "h"};
        int[] rows = new int[]{1, 2, 3, 4, 5, 6, 7, 8};
        drawLabeledColumns(columns);
        String squareColor = EscapeSequences.SET_BG_COLOR_WHITE;
        String textColor = EscapeSequences.SET_TEXT_COLOR_BLUE;
        for (int i = 7; i >= 0; i--) {
            drawBoardNumbers(rows, i);
            for (int j = 0; j < 8; j++) {
                drawBoardSquares(chessBoard, i, j, squareColor, textColor);
                squareColor = switchColors(squareColor);
            }
            System.out.print(EscapeSequences.RESET_BG_COLOR + EscapeSequences.SET_TEXT_COLOR_BLACK);
            System.out.print(EscapeSequences.SET_BG_COLOR_LIGHT_GREY + " " + rows[i] + " ");
            squareColor = switchColors(squareColor);
        }
        drawBottomOfBoard(columns);
    }

    public void drawBlack(ChessBoard chessBoard) {
        System.out.print("\n");
        String[] columns = new String[]{"h", "g", "f", "e", "d", "c", "b", "a"};
        int[] rows = new int[]{1, 2, 3, 4, 5, 6, 7, 8};

        drawLabeledColumns(columns);

        String squareColor = EscapeSequences.SET_BG_COLOR_WHITE;
        String textColor = EscapeSequences.SET_TEXT_COLOR_BLUE;
        for (int i = 0; i < 8; i++) {
            drawBoardNumbers(rows, i);
            for (int j = 7; j >= 0; j--) {
                drawBoardSquares(chessBoard, i, j, squareColor, textColor);
                squareColor = switchColors(squareColor);
            }
            System.out.print(EscapeSequences.RESET_BG_COLOR + EscapeSequences.SET_TEXT_COLOR_BLACK);
            System.out.print(EscapeSequences.SET_BG_COLOR_LIGHT_GREY + " " + rows[i] + " ");
            squareColor = switchColors(squareColor);
        }
        drawBottomOfBoard(columns);
    }

    public void drawCurrentBoard(ChessBoard chessBoard, ChessGame.TeamColor perspective) {
        if (perspective.equals(ChessGame.TeamColor.WHITE)) {
            drawWhite(chessBoard);
        } else {
            drawBlack(chessBoard);
        }
    }

    public void drawBoardNumbers(int [] rows, int index) {
        System.out.print(EscapeSequences.RESET_BG_COLOR + EscapeSequences.SET_TEXT_COLOR_BLACK);
        System.out.print("\n" + EscapeSequences.SET_BG_COLOR_LIGHT_GREY + " " + rows[index] + " ");
    }

    public void drawBoardSqauresHighlight(ChessBoard chessBoard, int i, int j,
                                          ChessPosition startPos, Collection<ChessMove> validMoves, String squareColor, String textColor) {
        ChessPosition currPos = new ChessPosition(i + 1, j + 1);
        ChessPiece piece = chessBoard.getPiece(currPos);
        ChessMove move = new ChessMove(startPos, currPos, null);
        if (validMoves.contains(new ChessMove(startPos, currPos, ChessPiece.PieceType.BISHOP))
                && squareColor.equals(EscapeSequences.SET_BG_COLOR_DARK_GREEN) && piece == null) {
            System.out.print(EscapeSequences.SET_BG_COLOR_DARK_YELLOW + "   ");
        }
        else if (validMoves.contains(new ChessMove(startPos, currPos, ChessPiece.PieceType.BISHOP))
                && squareColor.equals(EscapeSequences.SET_BG_COLOR_WHITE) && piece == null) {
            System.out.print(EscapeSequences.SET_BG_COLOR_YELLOW + "   ");
        }
        else if (validMoves.contains(new ChessMove(startPos, currPos, ChessPiece.PieceType.BISHOP))
                && squareColor.equals(EscapeSequences.SET_BG_COLOR_WHITE) && piece != null) {
            System.out.print(EscapeSequences.SET_BG_COLOR_YELLOW + " " + getPieceType(piece) + " ");
        }
        else if (validMoves.contains(new ChessMove(startPos, currPos, ChessPiece.PieceType.BISHOP))
                && squareColor.equals(EscapeSequences.SET_BG_COLOR_DARK_GREEN) && piece != null) {
            System.out.print(EscapeSequences.SET_BG_COLOR_DARK_YELLOW + " " + getPieceType(piece) + " ");
        }
        else {
            if (validMoves.contains(move) && piece == null && squareColor.equals(EscapeSequences.SET_BG_COLOR_DARK_GREEN)) {
                System.out.print(EscapeSequences.SET_BG_COLOR_DARK_YELLOW + "   ");
            } else if (validMoves.contains(move) && piece == null && squareColor.equals(EscapeSequences.SET_BG_COLOR_WHITE)) {
                System.out.print(EscapeSequences.SET_BG_COLOR_YELLOW + "   ");
            } else if (validMoves.contains(move) && piece != null && squareColor.equals(EscapeSequences.SET_BG_COLOR_DARK_GREEN)) {
                System.out.print(EscapeSequences.SET_BG_COLOR_DARK_YELLOW + " " + getPieceType(piece) + " ");
            } else if (validMoves.contains(move) && piece != null && squareColor.equals(EscapeSequences.SET_BG_COLOR_WHITE)) {
                System.out.print(EscapeSequences.SET_BG_COLOR_YELLOW + " " + getPieceType(piece) + " ");
            } else if (piece == null) {
                System.out.print(squareColor + "   ");
            } else {
                if (piece.getTeamColor().equals(ChessGame.TeamColor.BLACK)) {
                    textColor = EscapeSequences.SET_TEXT_COLOR_BLACK;
                } else {
                    textColor = EscapeSequences.SET_TEXT_COLOR_BLUE;
                }
                if (currPos.equals(startPos)) {
                    System.out.print(EscapeSequences.SET_BG_COLOR_RED + textColor + " " + getPieceType(piece) + " ");
                } else {
                    String pieceChar = getPieceType(piece);
                    System.out.print(squareColor + textColor + " " + pieceChar + " ");
                }
            }
        }
    }

    public void drawBottomOfBoard(String[] columns) {
        System.out.print(EscapeSequences.RESET_BG_COLOR);
        System.out.print("\n");
        drawLabeledColumns(columns);
        setupUserPrompt();
    }

    public void highlightWhite(ChessBoard chessBoard, Collection<ChessMove> validMoves, ChessPosition startPos) {
        System.out.print("\n");
        String[] columns = new String[]{"a", "b", "c", "d", "e", "f", "g", "h"};
        int[] rows = new int[]{1, 2, 3, 4, 5, 6, 7, 8};
        drawLabeledColumns(columns);
        String squareColor = EscapeSequences.SET_BG_COLOR_WHITE;
        String textColor = EscapeSequences.SET_TEXT_COLOR_BLUE;
        for (int i = 7; i >= 0; i--) {
            drawBoardNumbers(rows, i);
            for (int j = 0; j < 8; j++) {
                drawBoardSqauresHighlight(chessBoard, i, j, startPos, validMoves, squareColor, textColor);
                squareColor = switchColors(squareColor);
            }
            System.out.print(EscapeSequences.RESET_BG_COLOR + EscapeSequences.SET_TEXT_COLOR_BLACK);
            System.out.print(EscapeSequences.SET_BG_COLOR_LIGHT_GREY + " " + rows[i] + " ");
            squareColor = switchColors(squareColor);
        }
        drawBottomOfBoard(columns);
    }

    public void highlightBlack(ChessBoard chessBoard, Collection<ChessMove> validMoves, ChessPosition startPos) {
        System.out.print("\n");
        String[] columns = new String[]{"h", "g", "f", "e", "d", "c", "b", "a"};
        int[] rows = new int[]{1, 2, 3, 4, 5, 6, 7, 8};
        drawLabeledColumns(columns);
        String squareColor = EscapeSequences.SET_BG_COLOR_WHITE;
        String textColor = EscapeSequences.SET_TEXT_COLOR_BLUE;
        for (int i = 0; i < 8; i++) {
            System.out.print(EscapeSequences.RESET_BG_COLOR + EscapeSequences.SET_TEXT_COLOR_BLACK);
            System.out.print("\n" + EscapeSequences.SET_BG_COLOR_LIGHT_GREY + " " + rows[i] + " ");
            for (int j = 7; j >= 0; j--) {
                drawBoardSqauresHighlight(chessBoard, i, j, startPos, validMoves, squareColor, textColor);
                squareColor = switchColors(squareColor);
            }
            System.out.print(EscapeSequences.RESET_BG_COLOR + EscapeSequences.SET_TEXT_COLOR_BLACK);
            System.out.print(EscapeSequences.SET_BG_COLOR_LIGHT_GREY + " " + rows[i] + " ");
            squareColor = switchColors(squareColor);
        }
        drawBottomOfBoard(columns);
    }

    public void setupUserPrompt() {
        System.out.print("\n" + EscapeSequences.RESET_TEXT_COLOR + ">>> " + EscapeSequences.SET_TEXT_COLOR_MAGENTA);
    }

}
