/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package checkers;

import javax.swing.*;
import java.awt.*;

/**
 * Панель с кнопками управления игрой: "Начать заново" и "Объявить ничью".
 * Выносит UI и базовую логику нажатия, делегируя действия через переданные колбэки.
 */
public class GameControlPanel extends JPanel {
    
    /**
     * Создаёт панель с кнопками.
     * @param onRestartAction действие при нажатии "Начать заново" (должно перезапускать игру)
     * @param onDrawAction действие при нажатии "Объявить ничью" (должно отправлять запрос или завершать ничьей)
     */
    public GameControlPanel(Runnable onRestartAction, Runnable onDrawAction) {
        setLayout(new FlowLayout(FlowLayout.CENTER, 10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        JButton restartBtn = new JButton("Начать заново");
        JButton drawBtn = new JButton("Объявить ничью");
        
        restartBtn.addActionListener(e -> {
            if (onRestartAction != null) onRestartAction.run();
        });
        
        drawBtn.addActionListener(e -> {
            if (onDrawAction != null) onDrawAction.run();
        });
        
        add(restartBtn);
        add(drawBtn);
    }
}