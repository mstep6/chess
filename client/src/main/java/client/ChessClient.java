package client;

import chess.*;
import chess.ChessPiece.*;
import com.google.gson.Gson;
import model.AuthData;
import model.GameData;
import resultsandrequests.*;
import ui.EscapeSequences;
import websocket.NotificationObserver;
import websocket.WebsocketCommunicator;
import websocket.commands.UserGameCommand;
import websocket.messages.ErrorMessage;
import websocket.messages.LoadGameMessage;
import websocket.messages.NotificationMessage;
import websocket.messages.ServerMessage;

import java.io.IOException;
import java.util.*;


public class ChessClient implements NotificationObserver {
    private final ServerFacade server;
    private final WebsocketCommunicator ws;
    private State userState = State.LOGGED_OUT;
    private AuthData authData;
    private GameState gameState = GameState.OUT_GAME;
    private ChessGame.TeamColor teamColor;
    private Integer currGameID;
    private String currWhiteUsername = null;
    private String currBlackUsername = null;
    private ChessGame currGame = null;

    private Map<String, Integer> columns = Map.of(
            "a", 1, "b", 2, "c", 3, "d", 4,
            "e", 5, "f", 6, "g", 7, "h", 8
    );

    public ChessClient(String serverURL) throws ResponseException {
        server = new ServerFacade(serverURL);
        ws = new WebsocketCommunicator(serverURL, this);
    }

    public void run() {
        System.out.println("\uD83D\uDC51 Welcome to 240 Chess! Type 'help' to get started. \uD83D\uDC51" + EscapeSequences.SET_TEXT_COLOR_MAGENTA);
        help();

        Scanner scanner = new Scanner(System.in);
        var result = "";
        while (true) {
            setupUserPrompt();
            result = scanner.nextLine();
            if (result.equals("quit")) {
                System.out.println("Thank you for playing!");
                break;
            }
            executeCommand(result);
        }
    }

    public void executeCommand(String input) {
        String command = "help";
        try {
            String[] tokens = input.split(" ");
            if (tokens.length > 0) {
                command = tokens[0].toLowerCase();
            }
            String[] params = Arrays.copyOfRange(tokens, 1, tokens.length);
            switch (command) {
                case "register" -> register(params);
                case "login" -> login(params);
                case "help" -> help();
                case "create" -> createGame(params);
                case "list" -> listGames();
                case "join" -> joinGame(params);
                case "observe" -> observeGame(params);
                case "logout" -> logout();
                case "highlight" -> highlight(params);
                case "redraw" -> redrawBoard();
                case "move" -> move(params);
                case "leave" -> leave();
                case "resign" -> resign();
                default -> help();
            }
            ;
        } catch (Exception e) {
            System.out.println(e.getMessage());
        }
    }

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
        PieceType pieceType = piece.getPieceType();
        String pieceChar = "";
        if (pieceType.equals(PieceType.PAWN)) {
            pieceChar = "P";
        } else if (pieceType.equals(PieceType.ROOK)) {
            pieceChar = "R";
        } else if (pieceType.equals(PieceType.BISHOP)) {
            pieceChar = "B";
        } else if (pieceType.equals(PieceType.KNIGHT)) {
            pieceChar = "N";
        } else if (pieceType.equals(PieceType.KING)) {
            pieceChar = "K";
        } else if (pieceType.equals(PieceType.QUEEN)) {
            pieceChar = "Q";
        }
        return pieceChar;
    }

    public void drawWhite(ChessBoard chessBoard) {
        System.out.print("\n");
        String[] columns = new String[]{"a", "b", "c", "d", "e", "f", "g", "h"};
        int[] rows = new int[]{1, 2, 3, 4, 5, 6, 7, 8};

        drawLabeledColumns(columns);

        String squareColor = EscapeSequences.SET_BG_COLOR_WHITE;
        String textColor;
        for (int i = 7; i >= 0; i--) {
            System.out.print(EscapeSequences.RESET_BG_COLOR + EscapeSequences.SET_TEXT_COLOR_BLACK);
            System.out.print("\n" + EscapeSequences.SET_BG_COLOR_LIGHT_GREY + " " + rows[i] + " ");
            for (int j = 0; j < 8; j++) {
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
                squareColor = switchColors(squareColor);
            }
            System.out.print(EscapeSequences.RESET_BG_COLOR + EscapeSequences.SET_TEXT_COLOR_BLACK);
            System.out.print(EscapeSequences.SET_BG_COLOR_LIGHT_GREY + " " + rows[i] + " ");
            squareColor = switchColors(squareColor);
        }
        System.out.print(EscapeSequences.RESET_BG_COLOR);
        System.out.print("\n");
        drawLabeledColumns(columns);
        setupUserPrompt();
    }

    public void drawBlack(ChessBoard chessBoard) {
        System.out.print("\n");
        String[] columns = new String[]{"h", "g", "f", "e", "d", "c", "b", "a"};
        int[] rows = new int[]{1, 2, 3, 4, 5, 6, 7, 8};

        drawLabeledColumns(columns);

        String squareColor = EscapeSequences.SET_BG_COLOR_WHITE;
        String textColor;
        for (int i = 0; i < 8; i++) {
            System.out.print(EscapeSequences.RESET_BG_COLOR + EscapeSequences.SET_TEXT_COLOR_BLACK);
            System.out.print("\n" + EscapeSequences.SET_BG_COLOR_LIGHT_GREY + " " + rows[i] + " ");
            for (int j = 7; j >= 0; j--) {
                ChessPiece piece = chessBoard.getPiece(new ChessPosition(i + 1, j + 1));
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
                squareColor = switchColors(squareColor);
            }
            System.out.print(EscapeSequences.RESET_BG_COLOR + EscapeSequences.SET_TEXT_COLOR_BLACK);
            System.out.print(EscapeSequences.SET_BG_COLOR_LIGHT_GREY + " " + rows[i] + " ");
            squareColor = switchColors(squareColor);
        }
        System.out.print(EscapeSequences.RESET_BG_COLOR);
        System.out.print("\n");
        drawLabeledColumns(columns);
        setupUserPrompt();
    }

    public void drawCurrentBoard(ChessBoard chessBoard, ChessGame.TeamColor perspective) {
        if (perspective.equals(ChessGame.TeamColor.WHITE)) {
            drawWhite(chessBoard);
        } else {
            drawBlack(chessBoard);
        }
    }

    public void highlightWhite(ChessBoard chessBoard, Collection<ChessMove> validMoves, ChessPosition startPos) {
        System.out.print("\n");
        String[] columns = new String[]{"a", "b", "c", "d", "e", "f", "g", "h"};
        int[] rows = new int[]{1, 2, 3, 4, 5, 6, 7, 8};

        drawLabeledColumns(columns);

        String squareColor = EscapeSequences.SET_BG_COLOR_WHITE;
        String textColor;
        for (int i = 7; i >= 0; i--) {
            System.out.print(EscapeSequences.RESET_BG_COLOR + EscapeSequences.SET_TEXT_COLOR_BLACK);
            System.out.print("\n" + EscapeSequences.SET_BG_COLOR_LIGHT_GREY + " " + rows[i] + " ");
            for (int j = 0; j < 8; j++) {
                ChessPosition currPos = new ChessPosition(i + 1, j + 1);
                ChessPiece piece = chessBoard.getPiece(currPos);
                ChessMove move = new ChessMove(startPos, currPos, null);
                if (validMoves.contains(new ChessMove(startPos, currPos, PieceType.BISHOP))
                        && squareColor.equals(EscapeSequences.SET_BG_COLOR_DARK_GREEN) && piece == null) {
                    System.out.print(EscapeSequences.SET_BG_COLOR_DARK_YELLOW + "   ");
                }
                else if (validMoves.contains(new ChessMove(startPos, currPos, PieceType.BISHOP))
                        && squareColor.equals(EscapeSequences.SET_BG_COLOR_WHITE) && piece == null) {
                    System.out.print(EscapeSequences.SET_BG_COLOR_YELLOW + "   ");
                }
                else if (validMoves.contains(new ChessMove(startPos, currPos, PieceType.BISHOP))
                        && squareColor.equals(EscapeSequences.SET_BG_COLOR_WHITE) && piece != null) {
                    System.out.print(EscapeSequences.SET_BG_COLOR_YELLOW + " " + getPieceType(piece) + " ");
                }
                else if (validMoves.contains(new ChessMove(startPos, currPos, PieceType.BISHOP))
                        && squareColor.equals(EscapeSequences.SET_BG_COLOR_DARK_GREEN) && piece != null) {
                    System.out.print(EscapeSequences.SET_BG_COLOR_DARK_YELLOW + " " + getPieceType(piece) + " ");
                }
                else {
                    if (validMoves.contains(move) && piece == null && squareColor.equals(EscapeSequences.SET_BG_COLOR_DARK_GREEN)) {
                        System.out.print(EscapeSequences.SET_BG_COLOR_DARK_YELLOW + "   ");
                    }
                    else if (validMoves.contains(move) && piece == null && squareColor.equals(EscapeSequences.SET_BG_COLOR_WHITE)) {
                        System.out.print(EscapeSequences.SET_BG_COLOR_YELLOW + "   ");
                    }
                    else if (validMoves.contains(move) && piece != null && squareColor.equals(EscapeSequences.SET_BG_COLOR_DARK_GREEN)) {
                        System.out.print(EscapeSequences.SET_BG_COLOR_DARK_YELLOW + " " + getPieceType(piece) + " ");
                    }
                    else if (validMoves.contains(move) && piece != null && squareColor.equals(EscapeSequences.SET_BG_COLOR_WHITE)) {
                        System.out.print(EscapeSequences.SET_BG_COLOR_YELLOW + " " + getPieceType(piece) + " ");
                    }
                    else if (piece == null) {
                        System.out.print(squareColor + "   ");
                    } else {
                        if (piece.getTeamColor().equals(ChessGame.TeamColor.BLACK)) {
                            textColor = EscapeSequences.SET_TEXT_COLOR_BLACK;
                        }
                        else {
                            textColor = EscapeSequences.SET_TEXT_COLOR_BLUE;
                        }
                        if (currPos.equals(startPos)) {
                            System.out.print(EscapeSequences.SET_BG_COLOR_RED + textColor + " " + getPieceType(piece) + " ");
                        }
                        else {
                            String pieceChar = getPieceType(piece);
                            System.out.print(squareColor + textColor + " " + pieceChar + " ");
                        }
                    }
                }
                squareColor = switchColors(squareColor);
            }
            System.out.print(EscapeSequences.RESET_BG_COLOR + EscapeSequences.SET_TEXT_COLOR_BLACK);
            System.out.print(EscapeSequences.SET_BG_COLOR_LIGHT_GREY + " " + rows[i] + " ");
            squareColor = switchColors(squareColor);
        }
        System.out.print(EscapeSequences.RESET_BG_COLOR);
        System.out.print("\n");
        drawLabeledColumns(columns);
        setupUserPrompt();
    }

    public void highlightBlack(ChessBoard chessBoard, Collection<ChessMove> validMoves, ChessPosition startPos) {
        System.out.print("\n");
        String[] columns = new String[]{"h", "g", "f", "e", "d", "c", "b", "a"};
        int[] rows = new int[]{1, 2, 3, 4, 5, 6, 7, 8};

        drawLabeledColumns(columns);

        String squareColor = EscapeSequences.SET_BG_COLOR_WHITE;
        String textColor;
        for (int i = 0; i < 8; i++) {
            System.out.print(EscapeSequences.RESET_BG_COLOR + EscapeSequences.SET_TEXT_COLOR_BLACK);
            System.out.print("\n" + EscapeSequences.SET_BG_COLOR_LIGHT_GREY + " " + rows[i] + " ");
            for (int j = 7; j >= 0; j--) {
                ChessPosition currPos = new ChessPosition(i + 1, j + 1);
                ChessPiece piece = chessBoard.getPiece(currPos);
                ChessMove move = new ChessMove(startPos, currPos, null);
                if (validMoves.contains(new ChessMove(startPos, currPos, PieceType.BISHOP))
                        && squareColor.equals(EscapeSequences.SET_BG_COLOR_DARK_GREEN) && piece == null) {
                    System.out.print(EscapeSequences.SET_BG_COLOR_DARK_YELLOW + "   ");
                }
                else if (validMoves.contains(new ChessMove(startPos, currPos, PieceType.BISHOP))
                        && squareColor.equals(EscapeSequences.SET_BG_COLOR_WHITE) && piece == null) {
                    System.out.print(EscapeSequences.SET_BG_COLOR_YELLOW + "   ");
                }
                else if (validMoves.contains(new ChessMove(startPos, currPos, PieceType.BISHOP))
                        && squareColor.equals(EscapeSequences.SET_BG_COLOR_WHITE) && piece != null) {
                    System.out.print(EscapeSequences.SET_BG_COLOR_YELLOW + " " + getPieceType(piece) + " ");
                }
                else if (validMoves.contains(new ChessMove(startPos, currPos, PieceType.BISHOP))
                        && squareColor.equals(EscapeSequences.SET_BG_COLOR_DARK_GREEN) && piece != null) {
                    System.out.print(EscapeSequences.SET_BG_COLOR_YELLOW + " " + getPieceType(piece) + " ");
                }
            if (validMoves.contains(move) && piece == null && squareColor.equals(EscapeSequences.SET_BG_COLOR_DARK_GREEN)) {
                    System.out.print(EscapeSequences.SET_BG_COLOR_DARK_YELLOW + "   ");
                }
            else if (validMoves.contains(move) && piece == null && squareColor.equals(EscapeSequences.SET_BG_COLOR_WHITE)) {
                System.out.print(EscapeSequences.SET_BG_COLOR_YELLOW + "   ");
            }
            else if (validMoves.contains(move) && piece != null && squareColor.equals(EscapeSequences.SET_BG_COLOR_DARK_GREEN)) {
                    System.out.print(EscapeSequences.SET_BG_COLOR_DARK_YELLOW + " " + getPieceType(piece) + " ");
                }
            else if (validMoves.contains(move) && piece != null && squareColor.equals(EscapeSequences.SET_BG_COLOR_WHITE)) {
                System.out.print(EscapeSequences.SET_BG_COLOR_YELLOW + " " + getPieceType(piece) + " ");
            }
            else if (piece == null) {
                    System.out.print(squareColor + "   ");
                } else {
                    if (piece.getTeamColor().equals(ChessGame.TeamColor.BLACK)) {
                        textColor = EscapeSequences.SET_TEXT_COLOR_BLACK;
                    }
                    else {
                        textColor = EscapeSequences.SET_TEXT_COLOR_BLUE;
                    }
                    if (currPos.equals(startPos)) {
                        System.out.print(EscapeSequences.SET_BG_COLOR_RED + textColor + " " + getPieceType(piece) + " ");
                    }
                    else {
                        String pieceChar = getPieceType(piece);
                        System.out.print(squareColor + textColor + " " + pieceChar + " ");
                    }
                }
                squareColor = switchColors(squareColor);
            }
            System.out.print(EscapeSequences.RESET_BG_COLOR + EscapeSequences.SET_TEXT_COLOR_BLACK);
            System.out.print(EscapeSequences.SET_BG_COLOR_LIGHT_GREY + " " + rows[i] + " ");
            squareColor = switchColors(squareColor);
        }
        System.out.print(EscapeSequences.RESET_BG_COLOR);
        System.out.print("\n");
        drawLabeledColumns(columns);
        setupUserPrompt();
    }

    public void help() {
        setupUserPrompt();
        if (userState.equals(State.LOGGED_OUT)) {
            System.out.println("register <USERNAME> <PASSWORD> <EMAIL> - create an account");
            System.out.println("login <USERNAME> <PASSWORD> - login to your account to play chess");
            System.out.println("quit - quit playing chess");
            System.out.println("help - list possible commands");
        } else if (userState.equals(State.LOGGED_IN) && (gameState.equals(GameState.OUT_GAME))) {
            System.out.println("create <GAME NAME> - create a game");
            System.out.println("list - list all of the current games");
            System.out.println("join <ID> <WHITE | BLACK> - join a game");
            System.out.println("observe <ID> - observe a game");
            System.out.println("logout - logout of your account when you are finished");
            System.out.println("quit - quit playing chess");
            System.out.println("help - list possible commands");
        } else if (userState.equals(State.LOGGED_IN) && (gameState.equals(GameState.IN_GAME))) {
            System.out.println("help - list possible commands");
            System.out.println("redraw - redraw the chess board");
            System.out.println("leave - leave the game");
            System.out.println("move - make a move");
            System.out.println("resign - forfeit the game");
            System.out.println("highlight - highlight legal moves for specified piece");
        }
        else if (userState.equals(State.LOGGED_IN) && (gameState.equals(GameState.GAME_OVER))) {
            System.out.println("help - list possible commands");
            System.out.println("redraw - redraw the chess board");
            System.out.println("leave - leave the game");
        }
        else if (userState.equals(State.LOGGED_IN) && gameState.equals(GameState.OBSERVER)) {
            System.out.println("help - list possible commands");
            System.out.println("redraw - redraw the chess board");
            System.out.println("leave - leave the game");
            System.out.println("highlight - highlight legal moves for specified piece");
        }
    }

    private void setupUserPrompt() {
        System.out.print("\n" + EscapeSequences.RESET_TEXT_COLOR + ">>> " + EscapeSequences.SET_TEXT_COLOR_MAGENTA);
    }

    private void register(String[] params) throws ResponseException {
        if (params.length != 3) {
            throw new ResponseException("You need to input a username, password, and email to register.");
        }
        String username = params[0];
        String password = params[1];
        String email = params[2];
        try {
             checkIfLoggedOut();
             RegisterResult registerResult = server.register(new RegisterRequest(username, password, email));
             if (registerResult == null) {
                 System.out.println("Registration unsuccessful");
             }
             else {
                 userState = State.LOGGED_IN;
                 authData = new AuthData(registerResult.username(), registerResult.authToken());
                 System.out.println("You have successfully registered!\n");
                 help();
             }

        } catch (Exception e) {
            handleErrors(e);
        }
    }

    private void login(String[] params) throws ResponseException {
        if (params.length != 2) {
            throw new ResponseException("You need to input a username and password to login");
        }
        String username = params[0];
        String password = params[1];
        try {
            checkIfLoggedOut();
            LoginResult loginresult = server.login(new LoginRequest(username, password));
            if (loginresult == null) {
                System.out.println("Login unsuccessful");
            }
            else {
                userState = State.LOGGED_IN;
                authData = new AuthData(loginresult.username(), loginresult.authToken());
                System.out.println("You are logged in.\n");
                help();
            }
        } catch (Exception e) {
            handleErrors(e);
        }
    }

    private void createGame(String[] params) throws ResponseException {
        if (params.length == 0) {
            throw new ResponseException("You need to input a game name to create a game");
        }
        String gameName = String.join(" ", params);
        try {
            checkIfLoggedIn();
            CreateGameResult createGameResult = server.createGame(new CreateGameRequest(authData.authToken(), gameName));
            if (createGameResult == null) {
                System.out.println("Error occurred while creating game");
            }
            else {
                System.out.println("This game was created\n");
            }
        } catch (Exception e) {
            handleErrors(e);
        }
    }

    private void listGames() throws IOException, InterruptedException {
        try {
            checkIfLoggedIn();
            ListGamesResult listGamesResult = server.listGames(new ListGamesRequest(authData.authToken()));
            if (listGamesResult == null) {
                System.out.println("Error occurred while listing games");
            }
            else {
                System.out.println("Here is a list of the current games.\n");
                var games = listGamesResult.games();
                for (int i = 1; i <= games.size(); i++) {
                    var game = games.get(i-1);
                    System.out.println(String.format("%d. Game Name: %s White Username: %s Black Username: %s",
                            i, game.gameName(), game.whiteUsername(), game.blackUsername()));
                }
            }
        } catch (Exception e) {
            handleErrors(e);
        }
    }

    private void joinGame(String[] params) throws ResponseException {
        Integer gameID;
        if (params.length != 2) {
            throw new ResponseException("You need to input a game ID and player color to join a game");
        }
        try {
            checkIfLoggedIn();
            try {
                gameID = Integer.parseInt(params[0]);
            } catch (Exception e) {
                throw new ResponseException("You need to input a game ID and player color to join a game");
            }
            String playerColor = params[1].toLowerCase();
            if (playerColor.equals("white")) {
                teamColor = ChessGame.TeamColor.WHITE;
            }
            else {
                teamColor = ChessGame.TeamColor.BLACK;
            }
            JoinGameResult joinGameResult = server.joinGame(new JoinGameRequest(authData.authToken(), teamColor, gameID));
            if (joinGameResult == null) {
                System.out.println("Error occurred while trying to join game");
            }
            else {
                gameState = GameState.IN_GAME;
                if (teamColor.equals(ChessGame.TeamColor.WHITE)) {
                    currWhiteUsername = authData.username();
                }
                else if (teamColor.equals(ChessGame.TeamColor.BLACK)) {
                    currBlackUsername = authData.username();
                }
                System.out.println("You have joined the game.\n");
                ws.connect(authData.authToken(), gameID);
                currGameID = gameID;

                //drawBoard(playerColor);
            }
        } catch (Exception e) {
            handleErrors(e);
        }
    }

    private void observeGame(String[] params) {
        if (params.length != 1) {
            System.out.println("You must specify which game you want to observe.");
        }

        else {
            try {
                checkIfLoggedIn();
                ListGamesResult listGamesResult = server.listGames(new ListGamesRequest(authData.authToken()));
                var games = listGamesResult.games();
                int gameNum = Integer.parseInt(params[0]);
                if (gameNum > games.toArray().length) {
                    throw new ResponseException("Cannot observe a game that doesn't exist");
                }
                else {
                    ws.connect(authData.authToken(), gameNum);
                    gameState = GameState.OBSERVER;
                    currGameID = gameNum;
                    //drawBoard("white");
                }
            } catch (Exception e) {
                handleErrors(e);
            }
        }
    }

    private void logout() throws ResponseException {
        try {
            checkIfLoggedIn();
            LogoutResult logoutResult = server.logout(new LogoutRequest(authData.authToken()));
            if (logoutResult == null) {
                System.out.println("Error occurred while logging out");
            }
            else {
                System.out.println("You are logged out. Thanks for playing!\n");
                userState = State.LOGGED_OUT;
                gameState = GameState.OUT_GAME;
                help();
            }

        } catch(Exception e) {
            handleErrors(e);
        }
    }

    private void highlight(String[] params) {
        Integer col = columns.get(params[0].substring(0, 1));
        int row = Integer.parseInt(params[0].substring(1));
        ChessPosition chessPosition = new ChessPosition(row, col);
        try {
            var validMoves = currGame.validMoves(chessPosition);
            if (validMoves == null) {
                throw new ResponseException("Must input a position that has a piece");
            }
            if (authData.username().equals(currBlackUsername)) {
                highlightBlack(currGame.getBoard(), validMoves, chessPosition);
            }
            else {
                highlightWhite(currGame.getBoard(), validMoves, chessPosition);
            }
        } catch (Exception e) {
            if (e instanceof ResponseException) {
                System.out.println(e.getMessage());
            }
        }


    }

    private void redrawBoard() throws ResponseException {
        ws.redraw(authData.authToken(), currGameID);
    }

    private ChessPiece.PieceType convertPromotionPiece(String promotionPiece) {
        ChessPiece.PieceType type = null;
        if (promotionPiece == null) {
            return null;
        }
        switch(promotionPiece.toLowerCase()) {
            case ("queen") -> type = PieceType.QUEEN;
            case ("bishop") -> type = PieceType.BISHOP;
            case ("knight") -> type = PieceType.KNIGHT;
            case ("rook") -> type = PieceType.ROOK;
        }
        return type;
    }

    private void checkValidPromotionPiece(String piece) throws ResponseException {
        piece = piece.toLowerCase();
        List<String> valid = List.of("queen", "rook", "bishop", "knight");
        if (!valid.contains(piece)) {
            throw new ResponseException("That is not a valid promotion piece");
        }
    }
    private void move(String[] params) throws ResponseException {
        checkIfLoggedIn();
        if (gameState.equals(GameState.OBSERVER)) {
            throw new ResponseException("You cannot make moves as an observer");
        }
        if (gameState.equals(GameState.GAME_OVER)) {
            throw new ResponseException("This game is over, so you can no longer make any moves");
        }
        String positions = "";
        String promotionPiece = null;
        if (params.length == 2) {
            positions = params[0];
            checkValidPromotionPiece(params[1]);
            promotionPiece = params[1];
        }
        else if (params.length == 1) {
            positions = params[0];
        }
        else {
            throw new ResponseException("That is not a valid input. Please type 'move' and the move you would like to make.");
        }
        int startRow = Integer.parseInt(positions.substring(1, 2));
        Integer startCol = columns.get(positions.substring(0, 1));
        int endRow = Integer.parseInt(positions.substring(3));
        Integer endCol = columns.get(positions.substring(2, 3));
        ChessPosition startPosition = new ChessPosition(startRow, startCol);
        ChessPosition endPosition = new ChessPosition(endRow, endCol);
        ChessPiece.PieceType promotionType = convertPromotionPiece(promotionPiece);
        ChessMove chessMove = new ChessMove(startPosition, endPosition, promotionType);
        ws.makeMove(authData.authToken(), currGameID, chessMove);
    }

    private void checkIfLoggedIn() throws ResponseException {
        if (userState != State.LOGGED_IN) {
            throw new ResponseException("You must be logged in.");
        }
    }

    private void checkIfLoggedOut() throws ResponseException {
        if (userState != State.LOGGED_OUT) {
            throw new ResponseException("You must be logged out.");
        }
    }

    private void handleErrors(Exception e) {
        if (e instanceof ResponseException) {
            System.out.println(e.getMessage());
        }
        else if (e instanceof IOException || e instanceof InterruptedException) {
            System.out.println("An error occurred");
        }
        else {
            System.out.println("An error occurred");
        }
    }

    public void loadGame(LoadGameMessage loadGameMessage) {
        ChessGame game = loadGameMessage.getGame();
        currGame = game;
        ChessBoard board = game.getBoard();
        ChessGame.TeamColor perspective = loadGameMessage.getPerspective();
        if (authData.username().equals(currWhiteUsername)) {
            drawCurrentBoard(board, ChessGame.TeamColor.WHITE);
        }
        else if (authData.username().equals(currBlackUsername)) {
            drawCurrentBoard(board, ChessGame.TeamColor.BLACK);
        }
        else if (currWhiteUsername == null && currBlackUsername == null) {
            drawCurrentBoard(board, ChessGame.TeamColor.WHITE);
        }
        else {
            if (perspective.equals(ChessGame.TeamColor.WHITE)) {
                drawCurrentBoard(board, ChessGame.TeamColor.BLACK);
            }
            else if (perspective.equals(ChessGame.TeamColor.BLACK)) {
                drawCurrentBoard(board, ChessGame.TeamColor.WHITE);
            }
        }
    }

    public void leave() throws ResponseException {
        ws.leave(authData.authToken(), currGameID);
        currGameID = null;
        teamColor = null;
        gameState = GameState.OUT_GAME;
        if (authData.username().equals(currWhiteUsername)) {
            currWhiteUsername = null;
        }
        else if (authData.username().equals(currBlackUsername)) {
            currBlackUsername = null;
        }
    }

    public void resign() throws ResponseException {
        if (!Objects.equals(authData.username(), currBlackUsername) && !Objects.equals(authData.username(), currWhiteUsername)) {
            throw new ResponseException("Observer cannot resign from game");
        }
        ws.resign(authData.authToken(), currGameID);
//        currGameID = null;
//        teamColor = null;
        gameState = GameState.GAME_OVER;
//        currBlackUsername = null;
//        currWhiteUsername = null;
    }

    public void displayNotification(NotificationMessage notificationMessage) {
        String notify = notificationMessage.getNotificationMessage();
        if (notify.contains("resigned")) {
            gameState = GameState.GAME_OVER;
        }
        System.out.println(EscapeSequences.SET_TEXT_COLOR_BLUE + "\n> " + notify);
    }

    public void displayError(ErrorMessage errorMessage) {
        String notify = errorMessage.getErrorMessage();
        System.out.println(EscapeSequences.SET_TEXT_COLOR_RED + "\nError: " + notify);
    }

    @Override
    public void notify(ServerMessage serverMessage) {
        //System.out.println(serverMessage.getServerMessageType());
        System.out.print(EscapeSequences.RESET_TEXT_COLOR + EscapeSequences.RESET_BG_COLOR);
        try {
            switch (serverMessage.getServerMessageType()) {
                case NOTIFICATION -> displayNotification((NotificationMessage) serverMessage);
                case ERROR -> displayError((ErrorMessage) serverMessage);
                case LOAD_GAME -> loadGame((LoadGameMessage) serverMessage);
            }
        } catch (Exception e) {
            System.out.println(e.getMessage());
        }
    }
}


