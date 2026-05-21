package checkers;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.*;
import java.util.List;
import java.util.concurrent.TimeUnit;
import javax.imageio.ImageIO;
import java.io.File;

public class CheckersGame extends JFrame {
    private final int BOARD_SIZE = 8;
    private final int CELL_SIZE = 70;
    private JPanel boardPanel;
    private CellButton[][] cells;
    private Piece[][] board;
    private String currentPlayer = "WHITE";
    private CellButton selectedCell = null;
    private Point selectedPosition = null;
    private List<Point> validMoves = new ArrayList<>();
    private JLabel statusLabel;
    private JLabel timerLabel;
    private JLabel moveCountLabel;
    private boolean mustContinueCapture = false;
    private Point continueCapturePosition = null;
    
    private Image whitePieceImage, blackPieceImage, whiteKingImage, blackKingImage;
    private GameStats gameStats;
    private MoveCounterThread moveCounterThread;
    private boolean gameActive = true;
    private long startTime;
    private javax.swing.Timer uiTimer;
    
    // Сетевые поля
    private boolean isNetworkGame = false;
    private NetworkManager networkManager;
    private boolean myTurn = true;
    
    // ---------- Конструкторы ----------
    public CheckersGame() {
        this(false, null, 0, true);
    }
    
    public CheckersGame(boolean isServer, String serverAddress, int port) throws IOException {
        this(isServer, serverAddress, port, false);
    }
    
    private CheckersGame(boolean isServer, String serverAddress, int port, boolean localOnly) {
        isNetworkGame = !localOnly;
        
        setTitle("Шашки" + (isNetworkGame ? (isServer ? " – Сервер (белые)" : " – Клиент (чёрные)") : ""));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(CELL_SIZE * BOARD_SIZE + 40, CELL_SIZE * BOARD_SIZE + 150);
        setLocationRelativeTo(null);
        
        loadImages();
        initBoard();
        initGameData();
        createUI();
       // startTimer();
        
       if (isNetworkGame) {
    try {
      networkManager = new NetworkManager(isServer, serverAddress, port,
    this::onNetworkMoveReceived,
    this::onNetworkGameEnd,
    this::onDrawRequest,
    this::onDrawAccept,
    this::onDrawReject,
    () -> {},                 // onRestartRequest – не используется
    this::resetGame           // onRestartAccept – сразу перезапуск
);
        myTurn = isServer;
        if (!myTurn) {
            statusLabel.setText("Ожидание хода соперника (чёрные)");
            // Таймер запустится после получения TIME от сервера
        } else {
            statusLabel.setText("Ваш ход (белые)");
            // Сервер уже получил время в конструкторе, но таймер ещё не запущен – запустим в onNetworkTimeReceived
        }
    } catch (IOException e) {
        JOptionPane.showMessageDialog(this, "Ошибка сети: " + e.getMessage());
        dispose();
        return;
    }
} else {
    myTurn = true;
    statusLabel.setText("Ход белых");
    startTimer(); // локальная игра – запускаем таймер сразу
}
       setVisible(true);
    }
    
   private void loadImages() {
    int imgSize = CELL_SIZE - 10; // 60, если CELL_SIZE=70
    try {
        whitePieceImage = loadScaledImage("images/white_checker.png", imgSize, imgSize);
        blackPieceImage = loadScaledImage("images/black_checker.png", imgSize, imgSize);
        whiteKingImage = loadScaledImage("images/white_king.png", imgSize, imgSize);
        blackKingImage = loadScaledImage("images/black_king.png", imgSize, imgSize);
        
      
        if (whitePieceImage == null) whitePieceImage = createPieceImage(Color.WHITE);
        if (blackPieceImage == null) blackPieceImage = createPieceImage(Color.BLACK);
        if (whiteKingImage == null) whiteKingImage = createKingImage(Color.WHITE);
        if (blackKingImage == null) blackKingImage = createKingImage(Color.BLACK);
    } catch (Exception e) {
        
        whitePieceImage = createPieceImage(Color.WHITE);
        blackPieceImage = createPieceImage(Color.BLACK);
        whiteKingImage = createKingImage(Color.WHITE);
        blackKingImage = createKingImage(Color.BLACK);
    }
}
    
    private Image createPieceImage(Color color) {
        BufferedImage img = new BufferedImage(CELL_SIZE - 10, CELL_SIZE - 10, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2d = img.createGraphics();
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setColor(color == Color.WHITE ? Color.WHITE : Color.DARK_GRAY);
        g2d.fillOval(0, 0, CELL_SIZE - 10, CELL_SIZE - 10);
        g2d.setColor(Color.BLACK);
        g2d.drawOval(0, 0, CELL_SIZE - 10, CELL_SIZE - 10);
        g2d.dispose();
        return img;
    }
    
    private Image createKingImage(Color color) {
        BufferedImage img = new BufferedImage(CELL_SIZE - 10, CELL_SIZE - 10, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2d = img.createGraphics();
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setColor(color == Color.WHITE ? Color.WHITE : Color.DARK_GRAY);
        g2d.fillOval(0, 0, CELL_SIZE - 10, CELL_SIZE - 10);
        g2d.setColor(Color.RED);
        g2d.setFont(new Font("Arial", Font.BOLD, 30));
        g2d.drawString(color == Color.WHITE ? "♔" : "♚", (CELL_SIZE - 10) / 2 - 8, (CELL_SIZE - 10) / 2 + 10);
        g2d.setColor(Color.BLACK);
        g2d.drawOval(0, 0, CELL_SIZE - 10, CELL_SIZE - 10);
        g2d.dispose();
        return img;
    }
    
    private void initBoard() {
        board = new Piece[BOARD_SIZE][BOARD_SIZE];
        for (int row = 0; row < 3; row++)
            for (int col = 0; col < BOARD_SIZE; col++)
                if ((row + col) % 2 == 1) board[row][col] = new Piece("BLACK", false);
        for (int row = 5; row < 8; row++)
            for (int col = 0; col < BOARD_SIZE; col++)
                if ((row + col) % 2 == 1) board[row][col] = new Piece("WHITE", false);
    }
    
    private void initGameData() {
        gameStats = new GameStats();
        moveCounterThread = new MoveCounterThread(gameStats);
        moveCounterThread.start();
        gameActive = true;
        mustContinueCapture = false;
        continueCapturePosition = null;
        currentPlayer = "WHITE";
    }
    
    private void createUI() {
    JPanel mainPanel = new JPanel(new BorderLayout());
    boardPanel = new JPanel(new GridLayout(BOARD_SIZE, BOARD_SIZE));
    boardPanel.setPreferredSize(new Dimension(CELL_SIZE * BOARD_SIZE, CELL_SIZE * BOARD_SIZE));
    createBoardUI();

    JPanel infoPanel = new JPanel(new GridLayout(1, 3, 10, 10));
    infoPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
    timerLabel = new JLabel("Время: 0:00", SwingConstants.CENTER);
    timerLabel.setFont(new Font("Arial", Font.BOLD, 14));
    moveCountLabel = new JLabel("Шагов: 0", SwingConstants.CENTER);
    moveCountLabel.setFont(new Font("Arial", Font.BOLD, 14));
    statusLabel = new JLabel("Ход белых", SwingConstants.CENTER);
    statusLabel.setFont(new Font("Arial", Font.BOLD, 16));
    infoPanel.add(timerLabel);
    infoPanel.add(moveCountLabel);
    infoPanel.add(statusLabel);

    // Создаём панель управления с колбэками
    Runnable restartAction = () -> {
        if (isNetworkGame && networkManager != null) {
            networkManager.sendRestartRequest();
        }
        resetGame();
    };
    Runnable drawAction = () -> {
        if (gameActive) {
            if (isNetworkGame && networkManager != null) {
                networkManager.sendDrawRequest();
                JOptionPane.showMessageDialog(this, "Предложение ничьей отправлено сопернику.", "Ничья", JOptionPane.INFORMATION_MESSAGE);
            } else {
                gameActive = false;
                JOptionPane.showMessageDialog(this, "Игра окончена вничью!", "Ничья", JOptionPane.INFORMATION_MESSAGE);
                endGameAndSave("Ничья");
                resetGame();
            }
        }
    };
    GameControlPanel controlPanel = new GameControlPanel(restartAction, drawAction);

    mainPanel.add(infoPanel, BorderLayout.NORTH);
    mainPanel.add(boardPanel, BorderLayout.CENTER);
    mainPanel.add(controlPanel, BorderLayout.SOUTH);
    add(mainPanel);
}
    
    private void createBoardUI() {
        cells = new CellButton[BOARD_SIZE][BOARD_SIZE];
        boardPanel.removeAll();
        for (int row = 0; row < BOARD_SIZE; row++) {
            for (int col = 0; col < BOARD_SIZE; col++) {
                CellButton button = new CellButton(row, col);
                button.setPreferredSize(new Dimension(CELL_SIZE, CELL_SIZE));
                button.setBackground((row + col) % 2 == 0 ? new Color(240, 217, 181) : new Color(181, 136, 99));
                updateButtonImage(button, row, col);
                button.addActionListener(e -> handleCellClick((CellButton) e.getSource()));
                cells[row][col] = button;
                boardPanel.add(button);
            }
        }
        boardPanel.revalidate();
        boardPanel.repaint();
    }
    
    private void updateButtonImage(CellButton button, int row, int col) {
        Piece piece = board[row][col];
        if (piece != null) {
            if (piece.color.equals("WHITE")) {
                button.setIcon(new ImageIcon(piece.isKing ? whiteKingImage : whitePieceImage));
            } else {
                button.setIcon(new ImageIcon(piece.isKing ? blackKingImage : blackPieceImage));
            }
        } else {
            button.setIcon(null);
        }
        button.repaint();
    }
    
    private void startTimer() {
        startTime = System.currentTimeMillis();
        uiTimer = new javax.swing.Timer(1000, e -> {
            if (gameActive) {
                long elapsed = System.currentTimeMillis() - startTime;
                long minutes = TimeUnit.MILLISECONDS.toMinutes(elapsed);
                long seconds = TimeUnit.MILLISECONDS.toSeconds(elapsed) - TimeUnit.MINUTES.toSeconds(minutes);
                timerLabel.setText(String.format("Время: %d:%02d", minutes, seconds));
            }
        });
        uiTimer.start();
    }
    
    private void endGameAndSave(String winner) {
        gameActive = false;
        if (uiTimer != null) uiTimer.stop();
        if (moveCounterThread != null) moveCounterThread.stopCounting();
        long elapsed = System.currentTimeMillis() - startTime;
        gameStats.setWinner(winner);
        gameStats.setGameDuration(java.time.Duration.ofMillis(elapsed));
        new GameRecorderThread(gameStats).start();
        
        if (isNetworkGame && networkManager != null) {
            networkManager.sendWin(winner);
        }
    }
    
    private int getPieceRow(Piece piece) {
        for (int i = 0; i < BOARD_SIZE; i++)
            for (int j = 0; j < BOARD_SIZE; j++)
                if (board[i][j] == piece) return i;
        return -1;
    }
    
    private int getPieceCol(Piece piece) {
        for (int i = 0; i < BOARD_SIZE; i++)
            for (int j = 0; j < BOARD_SIZE; j++)
                if (board[i][j] == piece) return j;
        return -1;
    }
    
    private boolean hasAnyMandatoryCapture() {
        return Arrays.stream(board)
            .flatMap(Arrays::stream)
            .filter(Objects::nonNull)
            .filter(piece -> piece.color.equals(currentPlayer))
            .anyMatch(piece -> !getCaptureMoves(getPieceRow(piece), getPieceCol(piece), piece.isKing).isEmpty());
    }
    
    private void handleCellClick(CellButton clickedCell) {
        if (!gameActive) return;
        if (isNetworkGame && !myTurn) {
            JOptionPane.showMessageDialog(this, "Сейчас ход соперника", "Ожидание", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        
        int row = clickedCell.row;
        int col = clickedCell.col;
        
        if (mustContinueCapture) {
            if (isValidCaptureMove(continueCapturePosition.x, continueCapturePosition.y, row, col)) {
                makeMove(continueCapturePosition.x, continueCapturePosition.y, row, col);
            } else {
                JOptionPane.showMessageDialog(this, "Вы обязаны продолжить взятие той же фигурой!", "Нарушение правил", JOptionPane.WARNING_MESSAGE);
            }
            return;
        }
        
        if (selectedCell == null) {
            if (board[row][col] != null && board[row][col].color.equals(currentPlayer)) {
                List<Point> capturesForThisPiece = getCaptureMoves(row, col, board[row][col].isKing);
                if (hasAnyMandatoryCapture() && capturesForThisPiece.isEmpty()) {
                    JOptionPane.showMessageDialog(this, "У вас есть возможность взять фигуру другой шашкой! Вы обязаны выбрать шашку, которая может бить.", "Обязательное взятие", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                selectPiece(row, col);
            }
        } else {
            if (isValidMove(selectedPosition.x, selectedPosition.y, row, col)) {
                makeMove(selectedPosition.x, selectedPosition.y, row, col);
                clearSelection();
            } else if (board[row][col] != null && board[row][col].color.equals(currentPlayer)) {
                selectPiece(row, col);
            } else {
                clearSelection();
            }
        }
    }
    
    private void selectPiece(int row, int col) {
        clearSelection();
        selectedCell = cells[row][col];
        selectedPosition = new Point(row, col);
        selectedCell.setBorder(BorderFactory.createLineBorder(Color.YELLOW, 3));
        validMoves = getAllValidMoves(row, col);
    }
    
    private void clearSelection() {
        if (selectedCell != null) selectedCell.setBorder(null);
        selectedCell = null;
        selectedPosition = null;
        validMoves.clear();
    }
    
     private List<Point> getAllValidMoves(int row, int col) {
    List<Point> moves = new ArrayList<>();
    Piece piece = board[row][col];
    if (piece == null) return moves;
    
    List<Point> captureMoves = getCaptureMoves(row, col, piece.isKing);
    if (!captureMoves.isEmpty()) {
        return captureMoves; // только взятия, если есть обязательные
    }
    
    // Если нет взятий, то ищем обычные ходы
    int[][] directions;
    if (piece.isKing) {
        directions = new int[][]{{-1, -1}, {-1, 1}, {1, -1}, {1, 1}};
    } else if (piece.color.equals("WHITE")) {
        directions = new int[][]{{-1, -1}, {-1, 1}};
    } else {
        directions = new int[][]{{1, -1}, {1, 1}};
    }
    
    for (int[] dir : directions) {
        int distance = 1;
        while (true) {
            int newRow = row + dir[0] * distance;
            int newCol = col + dir[1] * distance;
            if (!isValidPosition(newRow, newCol)) break;
            if (board[newRow][newCol] == null) {
                if (!piece.isKing && distance == 1) moves.add(new Point(newRow, newCol));
                else if (piece.isKing) moves.add(new Point(newRow, newCol));
            } else break;
            if (!piece.isKing) break;
            distance++;
        }
    }
    return moves;
}
    
    private List<Point> getCaptureMoves(int row, int col, boolean isKing) {
        List<Point> captures = new ArrayList<>();
        int[][] directions = {{-1, -1}, {-1, 1}, {1, -1}, {1, 1}};
        
        for (int[] dir : directions) {
            if (!isKing) {
                int newRow = row + dir[0];
                int newCol = col + dir[1];
                int jumpRow = row + dir[0] * 2;
                int jumpCol = col + dir[1] * 2;
                if (isValidPosition(jumpRow, jumpCol) && isValidPosition(newRow, newCol) &&
                    board[newRow][newCol] != null && !board[newRow][newCol].color.equals(currentPlayer) &&
                    board[jumpRow][jumpCol] == null) {
                    captures.add(new Point(jumpRow, jumpCol));
                }
            } else {
                int distance = 1;
                Integer enemyDistance = null;
                while (true) {
                    int checkRow = row + dir[0] * distance;
                    int checkCol = col + dir[1] * distance;
                    if (!isValidPosition(checkRow, checkCol)) break;
                    if (board[checkRow][checkCol] != null) {
                        if (enemyDistance == null && !board[checkRow][checkCol].color.equals(currentPlayer)) {
                            enemyDistance = distance;
                        } else break;
                    }
                    if (enemyDistance != null && distance > enemyDistance) {
                        int jumpRow = row + dir[0] * (enemyDistance + 1);
                        int jumpCol = col + dir[1] * (enemyDistance + 1);
                        if (isValidPosition(jumpRow, jumpCol) && board[jumpRow][jumpCol] == null) {
                            captures.add(new Point(jumpRow, jumpCol));
                        }
                        break;
                    }
                    distance++;
                }
            }
        }
        return captures;
    }
    
    private boolean isValidCaptureMove(int fromRow, int fromCol, int toRow, int toCol) {
        Piece piece = board[fromRow][fromCol];
        if (piece == null) return false;
        int rowDiff = toRow - fromRow;
        int colDiff = toCol - fromCol;
        if (Math.abs(rowDiff) != Math.abs(colDiff)) return false;
        int stepRow = Integer.signum(rowDiff);
        int stepCol = Integer.signum(colDiff);
        int distance = Math.abs(rowDiff);
        
        if (piece.isKing) {
            boolean foundEnemy = false;
            int enemyDistance = -1;
            for (int i = 1; i <= distance; i++) {
                int checkRow = fromRow + stepRow * i;
                int checkCol = fromCol + stepCol * i;
                if (board[checkRow][checkCol] != null) {
                    if (foundEnemy || board[checkRow][checkCol].color.equals(currentPlayer)) return false;
                    foundEnemy = true;
                    enemyDistance = i;
                }
            }
            return foundEnemy && enemyDistance == distance - 1;
        } else {
            if (distance != 2) return false;
            int midRow = fromRow + stepRow;
            int midCol = fromCol + stepCol;
            return board[midRow][midCol] != null && !board[midRow][midCol].color.equals(currentPlayer) && board[toRow][toCol] == null;
        }
    }
    
    private boolean isValidMove(int fromRow, int fromCol, int toRow, int toCol) {
    Piece piece = board[fromRow][fromCol];
    if (piece == null) return false;
    
    int rowDiff = toRow - fromRow;
    int colDiff = toCol - fromCol;
    if (Math.abs(rowDiff) != Math.abs(colDiff)) return false;
    
    List<Point> captureMoves = getCaptureMoves(fromRow, fromCol, piece.isKing);
    
    // Если у этой фигуры есть взятия, то разрешён только ход-взятие
    if (!captureMoves.isEmpty()) {
        for (Point capture : captureMoves) {
            if (capture.x == toRow && capture.y == toCol) return true;
        }
        return false;
    }
    
    // Если у этой фигуры нет взятий, но у других фигур текущего игрока есть - запрещаем любой ход этой фигуры
    if (hasAnyMandatoryCapture()) {
        return false;
    }
    
    // Проверка обычного хода
    if (piece.isKing) {
        int stepRow = Integer.signum(rowDiff);
        int stepCol = Integer.signum(colDiff);
        for (int i = 1; i <= Math.abs(rowDiff); i++) {
            int checkRow = fromRow + stepRow * i;
            int checkCol = fromCol + stepCol * i;
            if (board[checkRow][checkCol] != null) return false;
        }
        return true;
    } else {
        if (Math.abs(rowDiff) != 1) return false;
        if (piece.color.equals("WHITE") && toRow >= fromRow) return false;
        if (piece.color.equals("BLACK") && toRow <= fromRow) return false;
        return board[toRow][toCol] == null;
    }
}    
   
   private boolean applyMove(int fromRow, int fromCol, int toRow, int toCol) {
    if (!isValidMove(fromRow, fromCol, toRow, toCol)) return false;
    
    Piece piece = board[fromRow][fromCol];
    // Взятие — это когда между началом и концом есть вражеская фигура, которую мы перепрыгиваем
    boolean isCapture = Math.abs(toRow - fromRow) > 1 && isValidCaptureMove(fromRow, fromCol, toRow, toCol);
    boolean wasKing = piece.isKing;
    
    board[toRow][toCol] = piece;
    board[fromRow][fromCol] = null;
    
    if (isCapture) {
        removeCapturedPiece(fromRow, fromCol, toRow, toCol, wasKing);
        
        // Превращение в дамку (сразу после взятия)
        boolean becameKing = false;
        if (!piece.isKing) {
            if ((piece.color.equals("WHITE") && toRow == 0) ||
                (piece.color.equals("BLACK") && toRow == BOARD_SIZE - 1)) {
                piece.isKing = true;
                becameKing = true;
            }
        }
        
        // Проверяем дальнейшие взятия (уже с учётом возможной дамки)
        List<Point> furtherCaptures = getCaptureMoves(toRow, toCol, piece.isKing);
        if (!furtherCaptures.isEmpty()) {
            mustContinueCapture = true;
            continueCapturePosition = new Point(toRow, toCol);
            updateUI();
            statusLabel.setText("Продолжите взятие!");
            clearSelection();
            selectedCell = cells[toRow][toCol];
            selectedPosition = new Point(toRow, toCol);
            selectedCell.setBorder(BorderFactory.createLineBorder(Color.YELLOW, 3));
            validMoves = furtherCaptures;
            return true;
        }
        
        if (becameKing) {
            JOptionPane.showMessageDialog(this, 
                piece.color.equals("WHITE") ? "Белая шашка стала дамкой!" : "Черная шашка стала дамкой!", 
                "Превращение", JOptionPane.INFORMATION_MESSAGE);
        }
    } else {
        // Обычный ход (не взятие) – превращение, если достиг края
        if (!piece.isKing && ((piece.color.equals("WHITE") && toRow == 0) || (piece.color.equals("BLACK") && toRow == BOARD_SIZE - 1))) {
            piece.isKing = true;
            JOptionPane.showMessageDialog(this, 
                piece.color.equals("WHITE") ? "Белая шашка стала дамкой!" : "Черная шашка стала дамкой!", 
                "Превращение", JOptionPane.INFORMATION_MESSAGE);
        }
    }
    
    // Смена игрока (только если не требуется продолжение взятия)
    currentPlayer = currentPlayer.equals("WHITE") ? "BLACK" : "WHITE";
    statusLabel.setText("Ход " + (currentPlayer.equals("WHITE") ? "белых" : "черных"));
    mustContinueCapture = false;
    continueCapturePosition = null;
    
    updateUI();
    clearSelection();
    return true;
}
    
    private void makeMove(int fromRow, int fromCol, int toRow, int toCol) {
    if (!gameActive) return;
    if (isNetworkGame && !myTurn) return;
    
    boolean success = applyMove(fromRow, fromCol, toRow, toCol);
    if (!success) return;
    
    // Увеличиваем счётчик ходов только если это не продолжение серии? 
    // Лучше увеличивать после каждого завершённого хода (включая промежуточные), 
    // но в шашках вся серия считается одним ходом. Поэтому увеличиваем только после окончания серии.
    if (!mustContinueCapture) {
        moveCounterThread.incrementMove();
        moveCountLabel.setText("Шагов: " + moveCounterThread.getMoveCount());
    }
    
    // В сетевой игре отправляем ход сопернику после каждого выполненного перемещения (включая промежуточные)
    if (isNetworkGame) {
        networkManager.sendMove(fromRow, fromCol, toRow, toCol);
        if (!mustContinueCapture) {
            // Если серия закончена, передаём ход сопернику
            myTurn = false;
            statusLabel.setText("Ожидание хода соперника");
        }
        // Если серия продолжается, myTurn остаётся true, и мы не меняем статус
    }
    
    checkWinCondition();
}
    
    private void onNetworkMoveReceived(String moveData) {
    if (!gameActive) return;
    String[] parts = moveData.split(",");
    int fromRow = Integer.parseInt(parts[0]);
    int fromCol = Integer.parseInt(parts[1]);
    int toRow = Integer.parseInt(parts[2]);
    int toCol = Integer.parseInt(parts[3]);
    SwingUtilities.invokeLater(() -> {
        if (myTurn) return; // свой ход не принимаем
        boolean success = applyMove(fromRow, fromCol, toRow, toCol);
        if (success) {
            // Если после применения хода серия не закончена (mustContinueCapture == true),
            // то ход остаётся за соперником (myTurn остаётся false), и мы ждём следующий ход.
            if (!mustContinueCapture) {
                myTurn = true;
                statusLabel.setText("Ваш ход");
                moveCounterThread.incrementMove();
                moveCountLabel.setText("Шагов: " + moveCounterThread.getMoveCount());
            }
            // Если серия продолжается, ничего не меняем, myTurn остаётся false, ожидаем следующий ход.
        } else {
            networkManager.sendWin("Нарушение правил у соперника");
        }
        checkWinCondition();
    });
}
    
    private void onNetworkGameEnd(String winnerMsg) {
        SwingUtilities.invokeLater(() -> {
            if (!gameActive) return;
            gameActive = false;
            JOptionPane.showMessageDialog(this, "Игра окончена: " + winnerMsg, "Конец игры", JOptionPane.INFORMATION_MESSAGE);
            endGameAndSave(winnerMsg);
            restartGame();
        });
    }
    
    private void removeCapturedPiece(int fromRow, int fromCol, int toRow, int toCol, boolean isKing) {
        int stepRow = Integer.signum(toRow - fromRow);
        int stepCol = Integer.signum(toCol - fromCol);
        if (isKing) {
            for (int i = 1; i < Math.abs(toRow - fromRow); i++) {
                int checkRow = fromRow + stepRow * i;
                int checkCol = fromCol + stepCol * i;
                if (board[checkRow][checkCol] != null) {
                    board[checkRow][checkCol] = null;
                    break;
                }
            }
        } else {
            board[fromRow + stepRow][fromCol + stepCol] = null;
        }
    }
    
    private void checkWinCondition() {
        long whiteCount = Arrays.stream(board).flatMap(Arrays::stream).filter(Objects::nonNull).filter(p -> p.color.equals("WHITE")).count();
        long blackCount = Arrays.stream(board).flatMap(Arrays::stream).filter(Objects::nonNull).filter(p -> p.color.equals("BLACK")).count();
        boolean hasWhiteMoves = Arrays.stream(board).flatMap(Arrays::stream).filter(Objects::nonNull).filter(p -> p.color.equals("WHITE")).anyMatch(p -> !getAllValidMoves(getPieceRow(p), getPieceCol(p)).isEmpty());
        boolean hasBlackMoves = Arrays.stream(board).flatMap(Arrays::stream).filter(Objects::nonNull).filter(p -> p.color.equals("BLACK")).anyMatch(p -> !getAllValidMoves(getPieceRow(p), getPieceCol(p)).isEmpty());
        
        String winner = null;
        if (whiteCount == 0 || !hasWhiteMoves) winner = "черные";
        if (blackCount == 0 || !hasBlackMoves) winner = "белые";
        
        if (winner != null && gameActive) {
            gameActive = false;
            JOptionPane.showMessageDialog(this, "Победили " + winner + "!", "Игра окончена", JOptionPane.INFORMATION_MESSAGE);
            if (isNetworkGame && networkManager != null) networkManager.sendWin(winner);
            endGameAndSave(winner);
            restartGame();
        }
    }
    
    private void updateUI() {
        for (int row = 0; row < BOARD_SIZE; row++)
            for (int col = 0; col < BOARD_SIZE; col++)
                updateButtonImage(cells[row][col], row, col);
        boardPanel.repaint();
    }
    
    private void restartGame() {
        initBoard();
        currentPlayer = "WHITE";
        statusLabel.setText("Ход белых");
        clearSelection();
        mustContinueCapture = false;
        continueCapturePosition = null;
        gameActive = true;
        
        if (moveCounterThread != null) moveCounterThread.stopCounting();
        moveCounterThread = new MoveCounterThread(gameStats);
        moveCounterThread.start();
        
        if (uiTimer != null) uiTimer.stop();
        startTime = System.currentTimeMillis();
        uiTimer = new javax.swing.Timer(1000, e -> {
            if (gameActive) {
                long elapsed = System.currentTimeMillis() - startTime;
                long minutes = TimeUnit.MILLISECONDS.toMinutes(elapsed);
                long seconds = TimeUnit.MILLISECONDS.toSeconds(elapsed) - TimeUnit.MINUTES.toSeconds(minutes);
                timerLabel.setText(String.format("Время: %d:%02d", minutes, seconds));
            }
        });
        uiTimer.start();
        
        updateUI();
        moveCountLabel.setText("Шагов: 0");
        
        if (isNetworkGame) {
            myTurn = getTitle().contains("Сервер");
            if (myTurn) statusLabel.setText("Ваш ход (белые)");
            else statusLabel.setText("Ожидание хода соперника (чёрные)");
        }
    }
    
    private boolean isValidPosition(int row, int col) {
        return row >= 0 && row < BOARD_SIZE && col >= 0 && col < BOARD_SIZE;
    }
    
    class CellButton extends JButton {
        int row, col;
        CellButton(int row, int col) { this.row = row; this.col = col; setOpaque(true); setBorderPainted(true); setContentAreaFilled(true); }
    }
    
    class Piece {
        String color;
        boolean isKing;
        Piece(String color, boolean isKing) { this.color = color; this.isKing = isKing; }
    }
    
    private void onNetworkTimeReceived(Long syncTime) {
    this.startTime = syncTime;
    startTimer(); // запускает таймер с этим временем
}
    
    private Image loadScaledImage(String path, int width, int height) {
    try {
        BufferedImage original = ImageIO.read(new File(path));
        return original.getScaledInstance(width, height, Image.SCALE_SMOOTH);
    } catch (IOException e) {
        return null;
    }
}

    private void resetGame() {
    // Сброс доски
    initBoard();
    currentPlayer = "WHITE";
    clearSelection();
    mustContinueCapture = false;
    continueCapturePosition = null;
    gameActive = true;

    // Сброс потока подсчёта ходов
    if (moveCounterThread != null) moveCounterThread.stopCounting();
    moveCounterThread = new MoveCounterThread(gameStats);
    moveCounterThread.start();

    // Сброс таймера
    if (uiTimer != null) uiTimer.stop();
    startTime = System.currentTimeMillis();
    uiTimer = new javax.swing.Timer(1000, e -> {
        if (gameActive) {
            long elapsed = System.currentTimeMillis() - startTime;
            long minutes = TimeUnit.MILLISECONDS.toMinutes(elapsed);
            long seconds = TimeUnit.MILLISECONDS.toSeconds(elapsed) - TimeUnit.MINUTES.toSeconds(minutes);
            timerLabel.setText(String.format("Время: %d:%02d", minutes, seconds));
        }
    });
    uiTimer.start();

    // Обновление UI
    updateUI();
    moveCountLabel.setText("Шагов: 0");
    statusLabel.setText("Ход белых");

    // Сброс сетевого статуса (если игра с сетью)
    if (isNetworkGame) {
        myTurn = getTitle().contains("Сервер");
        if (myTurn) {
            statusLabel.setText("Ваш ход (белые)");
        } else {
            statusLabel.setText("Ожидание хода соперника (чёрные)");
        }
    } else {
        myTurn = true;
        statusLabel.setText("Ход белых");
    }
}

    private void onDrawRequest() {
    int option = JOptionPane.showConfirmDialog(this, 
        "Соперник предлагает ничью. Согласны?", 
        "Ничья", 
        JOptionPane.YES_NO_OPTION);
    boolean accept = (option == JOptionPane.YES_OPTION);
    networkManager.sendDrawResponse(accept);
    if (accept) {
        resetGame();
    }
}

    private void onDrawAccept() {
    JOptionPane.showMessageDialog(this, "Соперник согласился на ничью. Игра начинается заново.");
    resetGame();
}

    private void onDrawReject() {
    JOptionPane.showMessageDialog(this, "Соперник отклонил предложение ничьей. Игра продолжается.");
}
}