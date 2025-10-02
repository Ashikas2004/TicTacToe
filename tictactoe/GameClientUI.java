package tictactoe;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.stage.Stage;

import java.io.*;
import java.net.Socket;

public class GameClientUI extends Application {
    private static final String SERVER = "localhost";
    private static final int PORT = 12345;

    private Socket socket;
    private BufferedReader in;
    private PrintWriter out;

    private Button[][] buttons = new Button[3][3];
    private String[][] board = new String[3][3];
    private String mySymbol;
    private String opponentSymbol;
    private boolean myTurn = false;
    private boolean gameOver = false;
    private Label turnLabel;

    @Override
    public void start(Stage stage) throws Exception {
        // Connect to server
        socket = new Socket(SERVER, PORT);
        in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        out = new PrintWriter(socket.getOutputStream(), true);

        // Read welcome (WELCOME X / WELCOME O)
        String welcome = in.readLine();
        if (welcome != null && welcome.startsWith("WELCOME")) {
            String[] parts = welcome.split("\\s+");
            if (parts.length >= 2) {
                mySymbol = parts[1];
                opponentSymbol = mySymbol.equals("X") ? "O" : "X";
                myTurn = mySymbol.equals("X"); // X always starts
            }
        }
        System.out.println("Assigned symbol: " + mySymbol);

        // Init board
        for (int i = 0; i < 3; i++)
            for (int j = 0; j < 3; j++)
                board[i][j] = "";

        // Build UI
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setStyle("-fx-padding: 20;");

        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 3; c++) {
                Button btn = new Button("");
                btn.setPrefSize(100, 100);
                btn.setStyle("-fx-font-size: 24px; -fx-background-color: lightblue;");
                final int rr = r, cc = c;
                btn.setOnAction(e -> makeMove(rr, cc));
                buttons[r][c] = btn;
                grid.add(btn, c, r);
            }
        }

        turnLabel = new Label();
        updateTurnLabel();
        grid.add(turnLabel, 0, 3, 3, 1);

        stage.setTitle("Tic-Tac-Toe - Player " + mySymbol);
        stage.setScene(new Scene(grid, 350, 420));
        stage.show();

        // Reader thread: listen to server messages
        new Thread(() -> {
            try {
                String msg;
                while ((msg = in.readLine()) != null) {
                    String message = msg;
                    Platform.runLater(() -> handleServerMessage(message));
                    if (gameOver) break;
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }).start();
    }

    private void handleServerMessage(String msg) {
        if (msg.startsWith("MOVE,")) {
            // format: MOVE,r,c,symbol
            String[] p = msg.split(",");
            int r = Integer.parseInt(p[1]);
            int c = Integer.parseInt(p[2]);
            String sym = p[3];

            board[r][c] = sym;
            buttons[r][c].setText(sym);
            buttons[r][c].setDisable(true);

            // If opponent moved, it's now our turn
            if (!sym.equals(mySymbol) && !gameOver) {
                myTurn = true;
            }

            updateTurnLabel();
            return;
        }

        if (msg.startsWith("WIN,")) {
            String[] p = msg.split(",");
            String winner = p[1];
            gameOver = true;
            checkWinnerAndHighlight(winner);
            updateTurnLabel();
            showAlert("Player " + winner + " wins!");
            return;
        }

        if (msg.equals("DRAW")) {
            gameOver = true;
            updateTurnLabel();
            showAlert("It's a draw!");
            return;
        }

        System.out.println("Server: " + msg);
    }

    private void makeMove(int row, int col) {
        if (gameOver) return;
        if (!myTurn) return;
        if (!board[row][col].isEmpty()) return;

        // Update UI
        board[row][col] = mySymbol;
        buttons[row][col].setText(mySymbol);
        buttons[row][col].setDisable(true);

        // Send move to server
        out.println(row + "," + col);

        // End our turn
        myTurn = false;
        updateTurnLabel();
    }

    private void updateTurnLabel() {
        if (gameOver) {
            turnLabel.setText("Game Over");
        } else if (myTurn) {
            turnLabel.setText("Your turn (" + mySymbol + ")");
        } else {
            turnLabel.setText("Opponent's turn (" + opponentSymbol + ")");
        }
    }

    private boolean checkWinnerAndHighlight(String symbol) {
        for (int i = 0; i < 3; i++) {
            if (symbol.equals(board[i][0]) && symbol.equals(board[i][1]) && symbol.equals(board[i][2])) {
                highlight(buttons[i][0], buttons[i][1], buttons[i][2]);
                return true;
            }
            if (symbol.equals(board[0][i]) && symbol.equals(board[1][i]) && symbol.equals(board[2][i])) {
                highlight(buttons[0][i], buttons[1][i], buttons[2][i]);
                return true;
            }
        }
        if (symbol.equals(board[0][0]) && symbol.equals(board[1][1]) && symbol.equals(board[2][2])) {
            highlight(buttons[0][0], buttons[1][1], buttons[2][2]);
            return true;
        }
        if (symbol.equals(board[0][2]) && symbol.equals(board[1][1]) && symbol.equals(board[2][0])) {
            highlight(buttons[0][2], buttons[1][1], buttons[2][0]);
            return true;
        }
        return false;
    }

    private void highlight(Button b1, Button b2, Button b3) {
        b1.setStyle("-fx-background-color: lightgreen; -fx-font-size: 24px; -fx-font-weight: bold;");
        b2.setStyle("-fx-background-color: lightgreen; -fx-font-size: 24px; -fx-font-weight: bold;");
        b3.setStyle("-fx-background-color: lightgreen; -fx-font-size: 24px; -fx-font-weight: bold;");
    }

    private void showAlert(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Game Over");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    @Override
    public void stop() throws Exception {
        gameOver = true;
        if (socket != null && !socket.isClosed()) socket.close();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
