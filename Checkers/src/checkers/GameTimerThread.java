/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package checkers;

import java.time.Duration;
import java.time.LocalTime;
import javax.swing.JLabel;

/**
 * Поток для отслеживания времени игры и обновления отображения таймера.
 */
public class GameTimerThread extends Thread {
    private volatile boolean running = true;
    private LocalTime startTime;
    private Duration gameDuration;
    private JLabel timerLabel;
    private GameStats stats;
    
    /** Конструктор, запоминает время старта, ссылку на метку для отображения и объект статистики. */
    public GameTimerThread(JLabel timerLabel, GameStats stats) {
        this.startTime = LocalTime.now();
        this.timerLabel = timerLabel;
        this.stats = stats;
    }
    
    /** Основной цикл потока: каждую секунду обновляет отображение времени. */
    @Override
    public void run() {
        while (running) {
            try {
                Thread.sleep(1000);
                gameDuration = Duration.between(startTime, LocalTime.now());
                updateTimerDisplay();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }
    
    /** Обновляет текст на метке таймера в формате "минуты:секунды". */
    private void updateTimerDisplay() {
        if (timerLabel != null && gameDuration != null) {
            long minutes = gameDuration.toMinutes();
            long seconds = gameDuration.minusMinutes(minutes).getSeconds();
            String timeString = String.format("Время: %d:%02d", minutes, seconds);
            timerLabel.setText(timeString);
        }
    }
    
    /** Останавливает поток, фиксирует итоговую длительность и сохраняет её в статистику. */
    public void stopTimer() {
        running = false;
        gameDuration = Duration.between(startTime, LocalTime.now());
        stats.setGameDuration(gameDuration);
        this.interrupt();
    }
    
    /** Возвращает итоговую длительность игры. */
    public Duration getGameDuration() {
        return gameDuration;
    }
}