package checkers;

/**
 * Поток для подсчёта количества ходов в игре.
 */
public class MoveCounterThread extends Thread {
    private volatile boolean running = true;
    private int moveCount = 0;
    private GameStats stats;
    
    /** Конструктор, сохраняющий ссылку на объект статистики. */
    public MoveCounterThread(GameStats stats) {
        this.stats = stats;
    }
    
    /** Основной цикл потока: просто ожидает, не выполняя полезной работы. */
    @Override
    public void run() {
        while (running) {
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                break;
            }
        }
    }
    
    /** Увеличивает локальный счётчик ходов и обновляет статистику. */
    public void incrementMove() {
        moveCount++;
        stats.incrementMoveCount();
    }
    
    /** Останавливает поток и прерывает его ожидание. */
    public void stopCounting() {
        running = false;
        interrupt();
    }
    
    /** Возвращает текущее количество ходов. */
    public int getMoveCount() {
        return moveCount;
    }
}