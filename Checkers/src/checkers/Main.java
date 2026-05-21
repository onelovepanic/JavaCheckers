package checkers;

import javax.swing.*;
import java.awt.*;

/**
 * Главный класс для запуска игры. Предлагает выбор режима:
 * - Локальная игра (на одном компьютере)
 * - Создать сервер (играть белыми)
 * - Подключиться к серверу (играть чёрными)
 */
public class Main extends JFrame {
    
    /** Конструктор: создаёт окно выбора режима. */
    public Main() {
        setTitle("Шашки – выбор режима");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(350, 200);
        setLocationRelativeTo(null);
        setLayout(new GridLayout(3, 1, 10, 10));
        
        JButton localBtn = new JButton("Играть на одном компьютере");
        JButton serverBtn = new JButton("Создать игру (сервер – белые)");
        JButton clientBtn = new JButton("Подключиться к игре (клиент – чёрные)");
        
        localBtn.addActionListener(e -> {
            dispose();
            new CheckersGame(); // локальная игра
        });
        
        serverBtn.addActionListener(e -> {
            dispose();
            try {
                new CheckersGame(true, null, 8080); // серверный режим
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Ошибка запуска сервера: " + ex.getMessage());
            }
        });
        
        clientBtn.addActionListener(e -> {
            String serverIp = JOptionPane.showInputDialog(this, "Введите IP-адрес сервера (для localhost оставьте пустым):", "localhost");
            if (serverIp == null) serverIp = "localhost";
            if (serverIp.trim().isEmpty()) serverIp = "localhost";
            dispose();
            try {
                new CheckersGame(false, serverIp, 8080);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Ошибка подключения: " + ex.getMessage());
                System.exit(0);
            }
        });
        
        add(localBtn);
        add(serverBtn);
        add(clientBtn);
        
        setVisible(true);
    }
    
    /** Точка входа. */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Main());
    }
}