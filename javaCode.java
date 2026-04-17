import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

public class MainFrame extends JFrame {

    private JTable table1;
    private JPanel panel1;
    private JButton cleanButton;
    private JButton delButton;
    private JButton addButton;
    private JPanel name;

    private DefaultTableModel tableModel;
    private final String DB_FILE_NAME = "results.csv"; // Имя нашего файла-базы

    public MainFrame() {
        setTitle("Результаты производительности");
        setSize(700, 450);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        panel1 = new JPanel(new BorderLayout(10, 10));
        panel1.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // --- Блок 1: Панель ввода ---
        name = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JTextField nField = new JTextField(5);
        JTextField timeField = new JTextField(10);
        JTextField fibField = new JTextField(20);

        addComponent(name, new JLabel("Число N:"), gbc, 0, 0);
        addComponent(name, nField, gbc, 1, 0);

        addComponent(name, new JLabel("Время (сек):"), gbc, 2, 0);
        addComponent(name, timeField, gbc, 3, 0);

        addComponent(name, new JLabel("Получившееся число:"), gbc, 4, 0);
        addComponent(name, fibField, gbc, 5, 0);

        // --- Блок 2: Кнопки ---
        addButton = new JButton("Добавить");
        delButton = new JButton("Удалить");
        cleanButton = new JButton("Очистить");

        addComponent(name, addButton, gbc, 6, 0);
        addComponent(name, delButton, gbc, 7, 0);
        addComponent(name, cleanButton, gbc, 8, 0);

        // --- Блок 3: Таблица ---
        String[] columnNames = {"Число N", "Время (сек)", "Получившееся число"};
        tableModel = new DefaultTableModel(columnNames, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        table1 = new JTable(tableModel);

        // Настройка ширины колонок
        table1.getColumnModel().getColumn(0).setPreferredWidth(80); // Число N
        table1.getColumnModel().getColumn(1).setPreferredWidth(120); // Время

        JScrollPane scrollPane = new JScrollPane(table1);


        // --- Сборка окна ---
        panel1.add(name, BorderLayout.NORTH);
        panel1.add(scrollPane, BorderLayout.CENTER);































// --- Логика кнопок ---

// Кнопка "Добавить"
        addButton.addActionListener(e -> addRecord(nField, timeField, fibField));

// Кнопка "Удалить"
        delButton.addActionListener(e -> {
            int selectedRow = table1.getSelectedRow();
            if (selectedRow != -1) {
                try {
                    deleteRecordFromFile(selectedRow); // Удаляем из файла
                } catch (IOException ex) {
                    throw new RuntimeException(ex);
                }
                tableModel.removeRow(selectedRow); // Удаляем из таблицы
            } else {
                JOptionPane.showMessageDialog(this, "Пожалуйста, выберите строку для удаления.", "Ошибка", JOptionPane.WARNING_MESSAGE);
            }
        });

// Кнопка "Очистить" - очищает содержимое ячеек выделенной строки в файле
        cleanButton.addActionListener(e -> {
            int selectedRow = table1.getSelectedRow();
            if (selectedRow != -1) {
                try {
                    clearRecordInFile(selectedRow); // Очищаем в файле
                } catch (IOException ex) {
                    throw new RuntimeException(ex);
                }

                // Очищаем видимые ячейки в таблице
                for (int i = 0; i < tableModel.getColumnCount(); i++) {
                    tableModel.setValueAt("", selectedRow, i);
                }
            } else {
                JOptionPane.showMessageDialog(this, "Пожалуйста, выберите строку для очистки.", "Ошибка", JOptionPane.WARNING_MESSAGE);
            }
        });


// --- Горячие клавиши (Key Bindings) ---
        setupKeyBindings(nField, timeField, fibField);


        this.setContentPane(panel1);

// Загружаем данные из файла при запуске окна
        loadDataFromFile();
    }


// --- Методы для работы с ФАЙЛОМ (нашей БД) ---

    /**
     * Загружает данные из results.csv при старте приложения.
     * Если файла нет - ничего не делает.
     */
    private void loadDataFromFile() {
        File file = new File(DB_FILE_NAME);

        if (!file.exists()) {
            // Файла нет. Можно создать пустой или просто ничего не делать.
            // Попробуем создать его для будущих записей.
            try {
                file.createNewFile();
                System.out.println("Файл базы данных создан: " + file.getAbsolutePath());
            } catch (IOException ex) {
                showError("Не удалось создать файл базы данных: " + ex.getMessage());
            }
            return; // Выходим, так как данных для загрузки все равно нет.
        }

        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] values = line.split(";");
                if (values.length == 3) { // Проверяем структуру строки
                    tableModel.addRow(values);
                }
            }
        } catch (IOException ex) {
            showError("Ошибка чтения из файла: " + ex.getMessage());
        }
    }

    /**
     * Добавляет новую запись в конец файла.
     */
    private void addRecordToFile(String nStr, String timeStr, String fibStr) throws IOException {
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(DB_FILE_NAME, true))) { // true - для дозаписи (append)
            bw.write(nStr + ";" + timeStr + ";" + fibStr);
            bw.newLine(); // Новая строка для следующей записи
        }
    }

    /**
     * Удаляет строку из файла. Так как удалять из середины файла нельзя,
     * мы перезаписываем ВЕСЬ файл без этой строки.
     */
    private void deleteRecordFromFile(int selectedRow) throws IOException {
        int modelRow = table1.convertRowIndexToModel(selectedRow);
        String nVal = (String) tableModel.getValueAt(modelRow, 0);
        String timeVal = (String) tableModel.getValueAt(modelRow, 1);
        String fibVal = (String) tableModel.getValueAt(modelRow, 2);

        File file = new File(DB_FILE_NAME);

        // Читаем все строки из файла в список
        List<String> lines = Files.readAllLines(Paths.get(DB_FILE_NAME));

        // Формируем строку для поиска и удаления
        String targetLine = nVal + ";" + timeVal + ";" + fibVal;

        // Удаляем строку из списка (если она там есть)
        lines.remove(targetLine);

        // Перезаписываем файл оставшимися строками
        Files.write(Paths.get(DB_FILE_NAME), lines);
    }

    /**
     * Очищает содержимое строки в файле. Работает через полную перезапись файла.
     */
    private void clearRecordInFile(int selectedRow) throws IOException {
        int modelRow = table1.convertRowIndexToModel(selectedRow);
        String nVal = (String) tableModel.getValueAt(modelRow, 0);
        String timeVal = (String) tableModel.getValueAt(modelRow, 1);
        String fibVal = (String) tableModel.getValueAt(modelRow, 2);

        File file = new File(DB_FILE_NAME);

        List<String> lines = Files.readAllLines(Paths.get(DB_FILE_NAME));

        String targetLine = nVal + ";" + timeVal + ";" + fibVal;
        String replacementLine = ";;"; // Пустая строка с разделителями

        // Заменяем старую строку на пустую
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).equals(targetLine)) {
                lines.set(i, replacementLine);
                break;
            }
        }

        Files.write(Paths.get(DB_FILE_NAME), lines);
    }


// --- Вспомогательные методы ---

    private void addComponent(Container container, Component component,
                              GridBagConstraints gbc, int x, int y) {
        gbc.gridx = x;
        gbc.gridy = y;
        container.add(component, gbc);
    }

    private void addRecord(JTextField nField, JTextField timeField, JTextField fibField) {
        String nStr = nField.getText().trim();
        String timeStr = timeField.getText().trim();
        String fibStr = fibStr = fibField.getText().trim();

        if (nStr.isEmpty() || timeStr.isEmpty() || fibStr.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Все поля должны быть заполнены.", "Ошибка", JOptionPane.ERROR_MESSAGE);
            return;
        }

        try {
            double timeValue = Double.parseDouble(timeStr);
            if (timeValue < 0) {
                throw new NumberFormatException("Отрицательное число");
            }

            // Записываем в файл и в таблицу
            addRecordToFile(nStr, timeStr, fibStr);
            tableModel.addRow(new Object[]{nStr, timeStr, fibStr});

            // Очищаем поля ввода после успешного добавления
            nField.setText("");
            timeField.setText("");
            fibField.setText("");

        } catch (NumberFormatException ex) {
            showError("Поле 'Время' должно содержать положительное число.");
        } catch (IOException ex) {
            showError("Ошибка записи в файл: " + ex.getMessage());
        }
    }


    private void setupKeyBindings(JTextField nField, JTextField timeField, JTextField fibField) {
        // Реакция на Delete (Удалить)
        table1.getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, 0), "deleteAction");
        table1.getActionMap().put("deleteAction", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                int selectedRow = table1.getSelectedRow();
                if (selectedRow != -1) {
                    try {
                        deleteRecordFromFile(selectedRow);
                        tableModel.removeRow(selectedRow);
                    } catch (IOException ex) {
                        showError("Ошибка удаления: " + ex.getMessage());
                    }
                }
            }
        });

        // Реакция на Backspace (Очистить)
        table1.getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_BACK_SPACE, 0), "backspaceAction");
        table1.getActionMap().put("backspaceAction", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                int selectedRow = table1.getSelectedRow();
                if (selectedRow != -1) {
                    try {
                        clearRecordInFile(selectedRow);
                        for (int i = 0; i < tableModel.getColumnCount(); i++) {
                            tableModel.setValueAt("", selectedRow, i);
                        }
                    } catch (IOException ex) {
                        showError("Ошибка очистки: " + ex.getMessage());
                    }
                }
            }
        });


        // Реакция на Ctrl+N (Добавить)
        InputMap im = panel1.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_N, InputEvent.CTRL_DOWN_MASK), "ctrlNAction");

        panel1.getActionMap().put("ctrlNAction", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                addRecord(nField, timeField, fibField);
            }
        });
    }


    private void showError(String message) {
        JOptionPane.showMessageDialog(this,
                message,
                "Ошибка",
                JOptionPane.ERROR_MESSAGE);
    }


    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            MainFrame frame = new MainFrame();
            frame.setVisible(true);
        });
    }
}