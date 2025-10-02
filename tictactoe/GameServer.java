package tictactoe;

import java.io.*;
import java.net.*;

public class GameServer {
    private static final int PORT = 12345;
    private static Socket player1;
    private static Socket player2;

    private static String[][] board = new String[3][3];
    private static String currentTurn = "X"; // X starts
    private static boolean gameOver = false;

    public static void main(String[] args) throws IOException {
        // Initialize empty board
        for (int r = 0; r < 3; r++)
            for (int c = 0; c < 3; c++)
                board[r][c] = "";

        ServerSocket serverSocket = new ServerSocket(PORT);
        System.out.println("🎮 Tic-Tac-Toe Server started on port " + PORT);

        // Accept two players
        player1 = serverSocket.accept();
        System.out.println("Player 1 connected!");
        PrintWriter out1 = new PrintWriter(player1.getOutputStream(), true);
        out1.println("WELCOME X");

        player2 = serverSocket.accept();
        System.out.println("Player 2 connected!");
        PrintWriter out2 = new PrintWriter(player2.getOutputStream(), true);
        out2.println("WELCOME O");

        // Start player handlers
        new Thread(new PlayerHandler(player1, "X", out1, out2)).start();
        new Thread(new PlayerHandler(player2, "O", out2, out1)).start();
    }

    static class PlayerHandler implements Runnable {
        private Socket player;
        private String symbol;
        private PrintWriter outSelf;
        private PrintWriter outOpponent;

        public PlayerHandler(Socket player, String symbol, PrintWriter outSelf, PrintWriter outOpponent) {
            this.player = player;
            this.symbol = symbol;
            this.outSelf = outSelf;
            this.outOpponent = outOpponent;
        }

        public void run() {
            try {
                BufferedReader in = new BufferedReader(new InputStreamReader(player.getInputStream()));
                String move;
                while ((move = in.readLine()) != null && !gameOver) {
                    String[] parts = move.split(",");
                    int r = Integer.parseInt(parts[0]);
                    int c = Integer.parseInt(parts[1]);

                    synchronized (board) {
                        // Invalid move check
                        if (!symbol.equals(currentTurn) || !board[r][c].isEmpty() || gameOver) {
                            continue;
                        }

                        // Place symbol on board
                        board[r][c] = symbol;
                        System.out.println("Move: " + symbol + " -> (" + r + "," + c + ")");

                        // Broadcast move to both players
                        outSelf.println("MOVE," + r + "," + c + "," + symbol);
                        outOpponent.println("MOVE," + r + "," + c + "," + symbol);

                        // Check for win/draw
                        if (checkWinner(symbol)) {
                            outSelf.println("WIN," + symbol);
                            outOpponent.println("WIN," + symbol);
                            gameOver = true;
                        } else if (checkDraw()) {
                            outSelf.println("DRAW");
                            outOpponent.println("DRAW");
                            gameOver = true;
                        } else {
                            // Switch turn
                            currentTurn = currentTurn.equals("X") ? "O" : "X";
                        }
                    }
                }
            } catch (IOException e) {
                System.out.println(symbol + " disconnected.");
            } finally {
                try { if (player != null) player.close(); } catch (IOException ignored) {}
            }
        }
    }

    // Check winner
    private static boolean checkWinner(String sym) {
        for (int i = 0; i < 3; i++) {
            if (sym.equals(board[i][0]) && sym.equals(board[i][1]) && sym.equals(board[i][2])) return true;
            if (sym.equals(board[0][i]) && sym.equals(board[1][i]) && sym.equals(board[2][i])) return true;
        }
        if (sym.equals(board[0][0]) && sym.equals(board[1][1]) && sym.equals(board[2][2])) return true;
        if (sym.equals(board[0][2]) && sym.equals(board[1][1]) && sym.equals(board[2][0])) return true;
        return false;
    }

    // Check draw
    private static boolean checkDraw() {
        for (int r = 0; r < 3; r++)
            for (int c = 0; c < 3; c++)
                if (board[r][c].isEmpty()) return false;
        return true;
    }
}
