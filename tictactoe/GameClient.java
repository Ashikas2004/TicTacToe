package tictactoe;

import java.io.*;
import java.net.*;
import java.util.Scanner;

public class GameClient {
    private static final String SERVER = "localhost";
    private static final int PORT = 12345;

    private static String[][] board = new String[3][3];
    private static String mySymbol;
    private static String opponentSymbol;
    private static volatile boolean myTurn;
    private static volatile boolean gameOver = false;

    public static void main(String[] args) {
        try (Socket socket = new Socket(SERVER, PORT);
             BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
             Scanner scanner = new Scanner(System.in)) {

            // init board
            for (int i = 0; i < 3; i++)
                for (int j = 0; j < 3; j++)
                    board[i][j] = " ";

            // Read welcome
            String welcome = in.readLine(); // "WELCOME X"
            System.out.println("Server: " + welcome);
            if (welcome != null && welcome.startsWith("WELCOME")) {
                String[] p = welcome.split("\\s+");
                mySymbol = p[1];
                opponentSymbol = mySymbol.equals("X") ? "O" : "X";
                myTurn = mySymbol.equals("X");
            }

            // Reader thread
            new Thread(() -> {
                try {
                    String line;
                    while ((line = in.readLine()) != null) {
                        if (line.startsWith("MOVE,")) {
                            String[] p = line.split(",");
                            int r = Integer.parseInt(p[1]);
                            int c = Integer.parseInt(p[2]);
                            String sym = p[3];
                            if (board[r][c].equals(" ")) {
                                board[r][c] = sym;
                                System.out.println("Move: " + sym + " -> (" + r + "," + c + ")");
                                printBoard();
                            }
                            // If opponent moved, it's our turn
                            if (!sym.equals(mySymbol)) {
                                myTurn = true;
                            }
                        } else if (line.startsWith("WIN,")) {
                            String[] p = line.split(",");
                            System.out.println("WIN: " + p[1]);
                            gameOver = true;
                            break;
                        } else if (line.equals("DRAW")) {
                            System.out.println("DRAW");
                            gameOver = true;
                            break;
                        } else {
                            System.out.println("Server: " + line);
                        }
                    }
                } catch (IOException e) {
                    if (!gameOver) e.printStackTrace();
                }
            }).start();

            // Main loop to send moves
            while (!gameOver) {
                if (!myTurn) {
                    Thread.sleep(100); // avoid tight busy loop
                    continue;
                }
                System.out.print("Enter your move (row,col) 0..2: ");
                String move = scanner.nextLine().trim();
                if (!move.matches("[0-2],[0-2]")) {
                    System.out.println("Invalid format. Use e.g. 0,2");
                    continue;
                }
                String[] p = move.split(",");
                int r = Integer.parseInt(p[0]);
                int c = Integer.parseInt(p[1]);
                if (!board[r][c].equals(" ")) {
                    System.out.println("Cell occupied, pick another.");
                    continue;
                }
                // send to server; server will broadcast MOVE and possibly WIN/DRAW
                out.println(move);
                myTurn = false;
            }

            System.out.println("Game ended.");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void printBoard() {
        System.out.println("+---+---+---+");
        for (int i = 0; i < 3; i++) {
            System.out.printf("| %s | %s | %s |%n", board[i][0], board[i][1], board[i][2]);
            System.out.println("+---+---+---+");
        }
    }
}
