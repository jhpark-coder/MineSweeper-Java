// InitSetPanel.java (UI 구성 담당)
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

public class InitSetPanel extends JPanel {
    private JTextField nameTextField;
    private JPanel customInputPanel; // 커스텀 입력 필드를 담을 패널
    private JTextField rowTextField;
    private JTextField colTextField;
    private JTextField minesTextField;
    private JButton startGameButton;

    private String selectedPlayerName;
    private int selectedDifficulty = -1; // GameManager.EASY_LEVEL 등으로 초기화 가능
    private int gameRow = 0;
    private int gameCol = 0;
    private int gameMines = 0;

    private final int[][] ROW_COLUMN = {{9,9},{16,16},{16,30}}; // 초급, 중급, 상급의 행열 갯수
    private final int ROW_INDEX = 0; // row_column변수에서 row는 앞에꺼(추후 코드에서 숫자대신 상수변수 사용목적)
    private final int COLUMN_INDEX = 1; // row_column 변수에서 comumn은 뒤에꺼(위와 동일목적)
    private final int[] baseMineNumber = {10, 40, 99};

    private final static int EASY_LEVEL = 0; // 초급 난이도
    private final int NORMAL_LEVEL = 1; // 중급 난이도
    private final int HARD_LEVEL = 2; // 상급 난이도
    private final int CUSTOM_LEVEL = 3; // 커스텀 난이도

    private JDialog parentDialog; // 자신을 담고 있는 다이얼로그 참조 (닫기 위해)
    private GameManager gameManager; // GameManager 참조

    public InitSetPanel(JDialog parentDialog, GameManager gameManager) {
        this.parentDialog = parentDialog;
        this.gameManager = gameManager;
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // 1. 이름 입력 패널
        JPanel namePanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        namePanel.add(new JLabel("플레이어 이름:"));
        nameTextField = new JTextField(15);
        namePanel.add(nameTextField);
        add(namePanel, BorderLayout.NORTH);

        // 2. 난이도 선택 및 커스텀 입력 패널 (하나의 패널로 통합)
        JPanel centerPanel = new JPanel(new BorderLayout(0, 10));

        JPanel difficultySelectionPanel = new JPanel(new GridLayout(1, 4, 10, 0));
        difficultySelectionPanel.setBorder(BorderFactory.createTitledBorder("난이도 선택"));

        // 난이도 버튼 그룹 (JRadioButton 사용 예시)
        JRadioButton easyRadio = new JRadioButton("초급");
        easyRadio.setActionCommand(String.valueOf(EASY_LEVEL)); // 상수 사용
        JRadioButton normalRadio = new JRadioButton("중급");
        normalRadio.setActionCommand(String.valueOf(NORMAL_LEVEL));
        JRadioButton hardRadio = new JRadioButton("고급");
        hardRadio.setActionCommand(String.valueOf(HARD_LEVEL));
        JRadioButton customRadio = new JRadioButton("사용자 설정");
        customRadio.setActionCommand(String.valueOf(CUSTOM_LEVEL));

        ButtonGroup difficultyGroup = new ButtonGroup();
        difficultyGroup.add(easyRadio);
        difficultyGroup.add(normalRadio);
        difficultyGroup.add(hardRadio);
        difficultyGroup.add(customRadio);

        difficultySelectionPanel.add(easyRadio);
        difficultySelectionPanel.add(normalRadio);
        difficultySelectionPanel.add(hardRadio);
        difficultySelectionPanel.add(customRadio);
        centerPanel.add(difficultySelectionPanel, BorderLayout.NORTH);

        // 커스텀 입력 패널 (처음엔 숨김)
        customInputPanel = new JPanel(new GridLayout(3, 2, 5, 5));
        customInputPanel.setBorder(BorderFactory.createTitledBorder("사용자 설정 값"));
        customInputPanel.add(new JLabel("가로 길이 :"));
        rowTextField = new JTextField(5);
        customInputPanel.add(rowTextField);
        customInputPanel.add(new JLabel("세로 길이 :"));
        colTextField = new JTextField(5);
        customInputPanel.add(colTextField);
        customInputPanel.add(new JLabel("지뢰 수:"));
        minesTextField = new JTextField(5);
        customInputPanel.add(minesTextField);
        customInputPanel.setVisible(false); // 초기에는 숨김
        centerPanel.add(customInputPanel, BorderLayout.CENTER);

        add(centerPanel, BorderLayout.CENTER);

        // 난이도 라디오 버튼 리스너
        ActionListener difficultyListener = e -> {
            selectedDifficulty = Integer.parseInt(e.getActionCommand());
            customInputPanel.setVisible(selectedDifficulty == CUSTOM_LEVEL);
            if (parentDialog != null) parentDialog.pack(); // 다이얼로그 크기 재조정
        };
        easyRadio.addActionListener(difficultyListener);
        normalRadio.addActionListener(difficultyListener);
        hardRadio.addActionListener(difficultyListener);
        customRadio.addActionListener(difficultyListener);
        easyRadio.setSelected(true); // 기본 선택
        selectedDifficulty = EASY_LEVEL; // 초기 선택된 난이도 설정


        // 3. 게임 시작 버튼
        startGameButton = new JButton("게임 시작");
        startGameButton.addActionListener(e -> processGameStart());
        add(startGameButton, BorderLayout.SOUTH);
    }

    private void processGameStart() {
        selectedPlayerName = nameTextField.getText().trim();
        if (selectedPlayerName.isEmpty()) {
            JOptionPane.showMessageDialog(this, "플레이어 이름을 입력해주세요.", "입력 오류", JOptionPane.ERROR_MESSAGE);
            nameTextField.requestFocus();
            return;
        }

        if (selectedDifficulty == -1) { // 아무것도 선택 안 된 경우 (라디오 버튼이면 항상 하나는 선택됨)
            JOptionPane.showMessageDialog(this, "난이도를 선택해주세요.", "선택 오류", JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (selectedDifficulty == CUSTOM_LEVEL) {
            try {
                gameRow = Integer.parseInt(rowTextField.getText().trim());
                gameCol = Integer.parseInt(colTextField.getText().trim());
                gameMines = Integer.parseInt(minesTextField.getText().trim());
                // TODO: customSize와 customMines에 대한 유효성 검사 (예: 0보다 큰지, 지뢰 수가 너무 많지 않은지)
                if ( gameRow < 5 || gameRow > 50 || gameCol < 5 || gameCol > 50 || gameMines < 1 || gameMines >= gameRow * gameCol) {
                    JOptionPane.showMessageDialog(this, "사용자 설정 값이 유효하지 않습니다.", "입력 오류", JOptionPane.ERROR_MESSAGE);
                    return;
                }
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "크기와 지뢰 수는 숫자로 입력해야 합니다.", "입력 오류", JOptionPane.ERROR_MESSAGE);
                return;
            }
        }else{
            gameRow = ROW_COLUMN[selectedDifficulty][ROW_INDEX];
            gameCol = ROW_COLUMN[selectedDifficulty][COLUMN_INDEX];
            gameMines = baseMineNumber[selectedDifficulty];
        }

        gameManager.setPlayerName(selectedPlayerName);
        gameManager.startGame(selectedDifficulty,gameRow,gameCol,gameMines);
        if (parentDialog != null) {
            parentDialog.dispose(); // 다이얼로그 닫기
        }
    }
}
