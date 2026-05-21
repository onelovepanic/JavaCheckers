package checkers;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Класс для хранения статистики игры: победитель, длительность, количество ходов.
 */
public class GameStats {
    private String winner;
    private Duration gameDuration;
    private int moveCount;
    private LocalDateTime startTime;
    
    /** Создаёт объект статистики, фиксирует время начала игры и обнуляет счётчик ходов. */
    public GameStats() {
        this.startTime = LocalDateTime.now();
        this.moveCount = 0;
    }
    
    /** Устанавливает победителя и вычисляет длительность игры на основе текущего времени. */
    public void setWinner(String winner) {
        this.winner = winner;
        this.gameDuration = Duration.between(startTime, LocalDateTime.now());
    }
    
    /** Увеличивает счётчик ходов на 1. */
    public void incrementMoveCount() { 
        moveCount++; 
    }
    
    /** Устанавливает длительность игры (используется при принудительном завершении игры). */
    public void setGameDuration(Duration duration) {
        this.gameDuration = duration;
    }
    
    /** Возвращает длительность игры. */
    public Duration getGameDuration() {
        return gameDuration;
    }
    
    /** Возвращает имя победителя. */
    public String getWinner() {
        return winner;
    }
    
    /** Возвращает количество сделанных ходов. */
    public int getMoveCount() {
        return moveCount;
    }
    
    /** Возвращает отформатированную строку длительности в формате "минуты:секунды". */
    public String getFormattedDuration() {
        if (gameDuration == null) return "0:00";
        long minutes = gameDuration.toMinutes();
        long seconds = gameDuration.getSeconds() % 60;
        return String.format("%d:%02d", minutes, seconds);
    }
    
    /** Возвращает строковое представление результата игры для записи в файл. */
    @Override
    public String toString() {
        return String.format("Победил: %s, игра длилась: %s, количество шагов: %d",
            winner, getFormattedDuration(), moveCount);
    }
}