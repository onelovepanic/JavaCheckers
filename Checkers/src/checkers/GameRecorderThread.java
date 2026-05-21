package checkers;

import java.io.*;

/**
 * Поток для записи результата игры в файл.
 */
public class GameRecorderThread extends Thread {
    private GameStats stats;
    private static final String LOG_FILE = "game_results.txt";
    
    /** Конструктор, сохраняющий ссылку на объект статистики. */
    public GameRecorderThread(GameStats stats) {
        this.stats = stats;
    }
    
    /** Запускает запись результата игры в файл в отдельном потоке. */
    @Override
    public void run() {
        try (PrintWriter out = new PrintWriter(new FileWriter(LOG_FILE, true))) {
            out.println(stats.toString());
            out.flush();
        } catch (IOException ignored) {
        }
    }
}