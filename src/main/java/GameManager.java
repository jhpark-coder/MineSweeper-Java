import com.formdev.flatlaf.FlatDarculaLaf;
import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatIntelliJLaf;
import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.*;
import java.awt.event.*;
import java.time.LocalDateTime;
import java.util.*;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

public class GameManager {

    // 난이도 초급 중급 고급 커스텀 중에 고르게 함

    // 초급은 9x9/10
    // 중급은 16x16/40
    // 고급은 30x16/99
    // 커스텀은 가로x세로/지뢰갯수 입력받음

    //부가기능으로 저장기능 랭킹기능 힌트기능 종료기능중에 최대한 많이 지원할 수 있도록 할 예정

    private Cell[][] cells;


    private int gameLevel;
    private JFrame jFrame;
    private ButtonsPanel buttonsPanel;
    private StatusPanel statusPanel;
    private GameTimer gameTimer;
    private int thisGameRow;
    private int thisGameColumn;
    private int thisGameMines;
    private int nowOpenedCellsCount;
    private int thisGameMinesCount;
    private Random r;
    private String playerName;
    private boolean firstClick;
    private WorldRanking worldRankingManager;

    private ActionListener actionListener;
    private MouseListener mouseListener;

    private Preferences prefs; // Preferences 객체

    // Preferences 노드 경로 및 키 이름 (애플리케이션에 맞게 고유하게 설정)
    private static final String PREF_NODE_PATH = "com/saved/minesweeper";
    private static final String PREF_KEY_THEME = "selectedTheme";
    private static final String DEFAULT_THEME_NAME = "Light"; // 기본 테마 이름

    private Map<String, LookAndFeel> lafMap = new HashMap<>(); // 테마 이름과 LookAndFeel 매핑
    private Map<String, JRadioButtonMenuItem> themeMenuItems = new HashMap<>(); // 테마 이름과 메뉴 아이템 매핑
    private ButtonGroup themeGroup; // 테마 라디오 버튼 그룹

    GameManager(){

        prefs = Preferences.userRoot().node(PREF_NODE_PATH);

        // 테마 이름과 LookAndFeel 객체 매핑 초기화
        initializeLafMap(); // 이 메소드는 아래에 정의

        // 1. 저장된 테마 이름 불러오기, 없으면 기본 테마 이름 사용
        String savedThemeName = prefs.get(PREF_KEY_THEME, DEFAULT_THEME_NAME);
        LookAndFeel selectedLaf = lafMap.get(savedThemeName);

        // 만약 저장된 테마 이름이 유효하지 않거나 lafMap에 없다면 기본 테마로 설정
        if (selectedLaf == null) {
            System.err.println("저장된 테마 '" + savedThemeName + "'를 찾을 수 없습니다. 기본 테마 '" + DEFAULT_THEME_NAME + "'를 사용합니다.");
            selectedLaf = lafMap.get(DEFAULT_THEME_NAME);
            savedThemeName = DEFAULT_THEME_NAME; // 현재 적용된 테마 이름도 기본값으로 업데이트
        }

        // 2. LookAndFeel 설정
        try {
            if (selectedLaf != null) {
                UIManager.setLookAndFeel(selectedLaf);
            } else {
                // 이것도 실패하면 정말 최후의 수단으로 Metal L&F
                System.err.println("기본 테마 '" + DEFAULT_THEME_NAME + "'도 찾을 수 없습니다. Metal 테마를 사용합니다.");
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            }
        } catch (Exception e) {
            e.printStackTrace();
            // LookAndFeel 설정 실패 시 예외 처리 (예: 기본 Metal 테마 사용)
            try {
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            } catch (Exception ex) {
                ex.printStackTrace(); // 이것마저 실패하면 심각한 문제
            }
        }

        try {
            this.worldRankingManager = new WorldRanking();
        } catch (Exception e) {
            // WorldRanking 생성자에서 RuntimeException을 던질 수 있으므로 처리
            System.err.println("WorldRanking 초기화 중 심각한 오류 발생: " + e.getMessage());
            e.printStackTrace();
            JOptionPane.showMessageDialog(null,
                    "데이터베이스 연결에 실패하여 프로그램을 시작할 수 없습니다.\n" + e.getMessage(),
                    "DB 연결 오류", JOptionPane.ERROR_MESSAGE);
            System.exit(1); // 프로그램 종료
        }

        UIManager.put("TitlePane.menuBarEmbedded", false);

        actionListener = createActionListener();
        mouseListener = createMouseListener();
        jFrame = new JFrame();
        JMenuBar menuBar = new JMenuBar(); // 메뉴바 생성 및 세팅
        setMenuBar(menuBar,savedThemeName);
        jFrame.setJMenuBar(menuBar); // JFRAME에 달아줌
        jFrame.setTitle("💣 지뢰 찾기");
        gameTimer = new GameTimer();
        r = new Random();
         JDialog setupDialog = new JDialog(jFrame, "게임 설정", true); // mainFrame이 GameManager의 JFrame
         InitSetPanel panel = new InitSetPanel(setupDialog, this);
         setupDialog.setContentPane(panel);
         setupDialog.pack();
         setupDialog.setLocationRelativeTo(jFrame);


        setupDialog.setVisible(true);
    }

    public void startGame(int level, int row, int col, int mines){

        nowOpenedCellsCount = 0;
        thisGameMinesCount = 0;
        gameLevel = level;
        thisGameRow = row;
        thisGameColumn = col;
        thisGameMines = mines;
        firstClick = true;
        setCells();
        initMines(thisGameMines);
        initAdjacentMineCount();
        printInitGame();
        if(this.buttonsPanel != null){
            jFrame.remove(this.buttonsPanel);
        }
        if(this.statusPanel != null){
            jFrame.remove(this.statusPanel);
        }

        buttonsPanel = new ButtonsPanel(actionListener, mouseListener, thisGameRow,thisGameColumn,cells);
        statusPanel = new StatusPanel(actionListener, mouseListener, mines);
        statusPanel.updateFlagDisplay();
        jFrame.add("South",buttonsPanel);
        jFrame.add("North",statusPanel);


        jFrame.pack(); // 각 요소별 크기 존중
        jFrame.setLocationRelativeTo(null);
        jFrame.setResizable(false);
        jFrame.setVisible(true);
        gameTimer.resetAndStart(statusPanel);
    }


    // 좌클릭 처리용
    private ActionListener createActionListener() {
        return new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                //새 게임 시작
                if(e.getActionCommand().equals("RESET_BUTTON_CLICKED")){
                    startGame(gameLevel, thisGameRow, thisGameColumn, thisGameMines);
                //새 게임 시작
                }else if(e.getActionCommand().equals("NEW_GAME_CLICKED")){
                    startGame(gameLevel, thisGameRow, thisGameColumn, thisGameMines);
                //힌트 위치 알려줌(일부러 순차탐색이 아니라 랜덤탐색으로 찾아서 알려줌)
                }else if(e.getActionCommand().equals("HINT_CLICKED")){
                    showHint(r);
                }else if(e.getActionCommand().equals("MY_RANKING_CLICKED")){
                    System.out.println("클릭된건 확인했음");
                    new MyRanking(playerName);

                }
                else if (e.getActionCommand().equals("WORLD_RANKING_CLICKED")) { // <<<< 월드 랭킹 처리 추가 >>>>
                    System.out.println("월드 랭킹 메뉴 클릭됨");
                    if (worldRankingManager == null) {
                        // 이 경우는 생성자에서 초기화 실패 후 여기까지 온 경우 (이론상 발생 안해야 함)
                        JOptionPane.showMessageDialog(jFrame, "월드 랭킹 시스템을 사용할 수 없습니다 (초기화 실패).", "오류", JOptionPane.ERROR_MESSAGE);
                        return;
                    }
                    // WorldRankingGUI 생성 및 표시
                    new WorldRankingGUI(worldRankingManager, jFrame); // jFrame을 부모로 전달
                }
                else if(e.getActionCommand().equals("INFO_CLICKED")){

                //프로그램 종료
                }else if(e.getActionCommand().equals("EXIT_CLICKED")){
                    int choice = JOptionPane.showConfirmDialog(
                            jFrame, // 부모 프레임 (메시지 다이얼로그가 중앙에 오도록)
                            "게임을 종료하시겠습니까?", // 메시지
                            "종료 확인", // 타이틀
                            JOptionPane.YES_NO_OPTION, // 버튼 종류 (예/아니오)
                            JOptionPane.QUESTION_MESSAGE // 아이콘 종류
                    );

                    if (choice == JOptionPane.YES_OPTION) {
                        // 사용자가 "예"를 선택한 경우 프로그램 종료
                        System.out.println("프로그램을 종료합니다.");
                        System.exit(0); // 정상 종료 상태 코드 0
                    } else {
                        // 사용자가 "아니오" 또는 창을 닫은 경우 아무것도 하지 않음
                        System.out.println("종료가 취소되었습니다.");
                    }
                //일반 버튼 좌클릭
                }else if(e.getActionCommand().equals("BUTTON_CLICKED")){
                    System.out.println("BUTTON_CLICKED");
                    if(e.getSource() instanceof MineButton) {
                        System.out.println("여기 진입");
                        MineButton mb = (MineButton) e.getSource();
                        openCellAndExpand(mb.getRow(),mb.getCol());
                    }

                }else{

                }

            }
        };
    }

    // 우클릭 처리용
    private MouseListener createMouseListener() {
        return new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {

                if(SwingUtilities.isRightMouseButton(e)){
                    Object sourceComponent = e.getComponent();
                    if(sourceComponent instanceof MineButton){
                        MineButton clickedButton = (MineButton) sourceComponent;
                        int row = clickedButton.getRow();
                        int col = clickedButton.getCol();

                        System.out.println("우클릭(Clicked)된 셀: (" + row + ", " + col + ")");
                        Cell clickedCell = cells[row][col];

                        if(clickedCell.isOpened()){
                            System.out.println("열린 셀이라 변화 없음");
                            return;
                        }

                        if(clickedCell.isFlagged()){
                            clickedCell.setFlagged(false);
                            System.out.println("깃발 회수된 셀: (" + row + ", " + col + ")");

                        statusPanel.setRemainningFlagsCount(statusPanel.getRemainningFlagsCount()+1);
                        statusPanel.updateFlagDisplay();
                        buttonsPanel.setShapeOfButton(clickedButton);
                        }else{
                            clickedCell.setFlagged(true);
                            System.out.println("깃발 꼽은 셀: (" + row + ", " + col + ")");

                            statusPanel.setRemainningFlagsCount(statusPanel.getRemainningFlagsCount()-1);
                            statusPanel.updateFlagDisplay();
                            buttonsPanel.setShapeOfButton(clickedButton);
                        }


                    }
                }


            }


        };
    }

    private void setCells(){
        cells = new Cell[thisGameRow][thisGameColumn];
        for (int i = 0; i < thisGameRow; i++) {
            for (int j = 0; j < thisGameColumn; j++) {
                cells[i][j] = new Cell(i,j);
            }
        }
    }

    // 상단 메뉴바 작성
    private void setMenuBar(JMenuBar menuBar, String currentThemeName){
        JMenu menu = new JMenu("메뉴");

        JMenuItem newGameMenu = new JMenuItem("새 게임");
        newGameMenu.addActionListener(actionListener);
        newGameMenu.setActionCommand("NEW_GAME_CLICKED");
        menu.add(newGameMenu);

        JMenuItem hintMenu = new JMenuItem("힌트");
        hintMenu.addActionListener(actionListener);
        hintMenu.setActionCommand("HINT_CLICKED");
        menu.add(hintMenu);

        JMenu ranking = new JMenu("랭킹");

        JMenuItem rankingMenu = new JMenuItem("내 랭킹");
        rankingMenu.addActionListener(actionListener);
        rankingMenu.setActionCommand("MY_RANKING_CLICKED");
        ranking.add(rankingMenu);

        JMenuItem worldRankingMenu = new JMenuItem("월드 랭킹");
        worldRankingMenu.addActionListener(actionListener);
        worldRankingMenu.setActionCommand("WORLD_RANKING_CLICKED");
        ranking.add(worldRankingMenu);

        menu.add(ranking);

        // 테마 메뉴 생성
        JMenu themeMenu = new JMenu("테마 (Theme)");
        menu.add(themeMenu);

        // 라디오 버튼 그룹 (하나만 선택되도록)
        themeGroup = new ButtonGroup();

        // FlatLaf 테마 옵션들 - lafMap에 정의된 순서대로 또는 원하는 순서대로 생성
        // createThemeMenuItem 호출 시, currentThemeName과 일치하는지 확인하여 selected 값 결정
        themeMenuItems.put("Light", createThemeMenuItem("Light", lafMap.get("Light"), themeGroup, "Light".equals(currentThemeName)));
        themeMenuItems.put("Dark", createThemeMenuItem("Dark", lafMap.get("Dark"), themeGroup, "Dark".equals(currentThemeName)));
        themeMenuItems.put("IntelliJ", createThemeMenuItem("IntelliJ", lafMap.get("IntelliJ"), themeGroup, "IntelliJ".equals(currentThemeName)));
        themeMenuItems.put("Darcula", createThemeMenuItem("Darcula", lafMap.get("Darcula"), themeGroup, "Darcula".equals(currentThemeName)));


        // 생성된 JRadioButtonMenuItem들을 themeMenu에 추가
        themeMenu.add(themeMenuItems.get("Light"));
        themeMenu.add(themeMenuItems.get("Dark"));
        themeMenu.add(themeMenuItems.get("IntelliJ"));
        themeMenu.add(themeMenuItems.get("Darcula"));

        JMenuItem exitMenu = new JMenuItem("종료");
        exitMenu.addActionListener(actionListener);
        exitMenu.setActionCommand("EXIT_CLICKED");
        menu.add(exitMenu);


        JMenu help = new JMenu("헬프");

        JMenuItem infoMenu = new JMenuItem("정보");
        infoMenu.addActionListener(actionListener);
        infoMenu.setActionCommand("INFO_CLICKED");
        help.add(infoMenu);

        menuBar.add(menu);
        menuBar.add(help);
    }

    //지뢰 처음에 초기화
    private void initMines(int mines){

        Random r = new Random();
            while(thisGameMinesCount < mines){
                int r1 = r.nextInt(thisGameRow);
                int r2 = r.nextInt(thisGameColumn);
                if(!cells[r1][r2].isMine()){
                    cells[r1][r2].setMine(true);
                    thisGameMinesCount++;
                }
            }
    }

    //주위에 있는 지뢰 갯수 세기
    private void initAdjacentMineCount(){
        // 검사하는 애를 5라고 했을 때
        int[] dr = {-1, -1, -1, 0, 0, 1, 1, 1};
        int[] dc = {-1, 0, 1, -1, 1, -1, 0, 1};
        for(int i = 0 ; i < thisGameRow ; i++){
            for(int j = 0 ; j < thisGameColumn ; j++) {
                int adjacentMines = 0;
                if (cells[i][j].isMine()) {
                    continue;
                } else {
                    for (int k = 0; k < 8; k++) {
                        int checkCellRowIndex = i + dr[k];
                        int checkCellColumnIndex = j + dc[k];

                        if (checkCellRowIndex >= 0 && checkCellRowIndex < thisGameRow
                                && checkCellColumnIndex >= 0 && checkCellColumnIndex < thisGameColumn) {
                            if (cells[checkCellRowIndex][checkCellColumnIndex].isMine()) {
                                adjacentMines++;
                            }
                        }
                    }
                    cells[i][j].setAdjacentMines(adjacentMines);
                }
            }
        }
    }


    private void printInitGame() {
        for(Cell[] c1 : cells){
            for(Cell c : c1){
                if(c.isMine()){
                    System.out.print("💣\t");
                }else if(c.getAdjacentMines()!=0){
                    System.out.print(c.getAdjacentMines()+"\t");
                }
                else{
                    System.out.print("⬜\t");
                }
            }
            System.out.println();
        }
    }

    public void openCellAndExpand(int row, int col) {

        if (firstClick) {
            ensureFirstClickIsSafe(row, col); // 첫 클릭 안전 보장 로직 호출
            firstClick = false; // 플래그 변경
        }

        Cell cell = cells[row][col];
        MineButton button = buttonsPanel.getMineButtons()[row][col]; // 버튼 가져오기
        System.out.println("오픈메소드진입");

        // 1. 이미 처리된 셀인지 확인
        if (cell.isOpened() || cell.isFlagged()) {
            return;
        }

        // 2. 셀을 열고 기본 UI 업데이트 (일단 '열렸다'는 표시)
        cell.setOpened(true);
        //button.setVisualToOpenedBasic(); // 예: 회색 배경 등으로 변경 (선택적)
        buttonsPanel.setShapeOfButton(button);
        nowOpenedCellsCount++;

        // 3. 지뢰인지 아닌지 판단
        if (cell.isMine()) {
            // --- 게임 오버 ---
            button.getCell().setOpened(true);
            gameTimer.stopTimer();
            revealAllMinesAndIncorrectFlags();

            disableAllMineButtons();
            JOptionPane.showMessageDialog(jFrame, "지뢰를 밟았습니다! 게임 오버.", "게임 오버", JOptionPane.ERROR_MESSAGE);
        } else {
            // --- 지뢰가 아닐 때 ---
            System.out.println("지뢰가 아닐 때 진입");
            int adjacentMines = cell.getAdjacentMines();
            if (adjacentMines > 0){
                buttonsPanel.setShapeOfButton(buttonsPanel.getMineButtons()[row][col]);
            }
            else{
                // --- 주변 지뢰 0개: BFS 확장 시작 ---
                // (이전에 보여드린 BFS 수도코드/로직 호출)
                // 이 BFS 로직 내에서도 각 셀을 열 때마다 UI 업데이트가 필요합니다.
                performBFSExpansion(button);
            }
            // (지뢰가 아니므로) 승리 조건 확인
            checkGameWin();
        }

    }

    private void revealAllMinesAndIncorrectFlags() {
        for(int i = 0 ; i < cells.length ; i++){
            for(int j = 0 ; j < cells[i].length ; j++){
                if(!cells[i][j].isOpened() && cells[i][j].isMine()){
                    cells[i][j].setOpened(true);
                    buttonsPanel.setShapeOfButton(buttonsPanel.getMineButtons()[i][j]);
                }
            }
        }
    }

    /**
     * BFS(너비 우선 탐색)를 사용하여 지뢰 주변에 인접한 지뢰가 없는 빈 셀을 자동으로 확장합니다.
     * 클릭된 빈 셀로부터 시작하여 주변의 빈 셀들을 연쇄적으로 열어주는 기능을 구현합니다.
     *
     * @param button 클릭된 MineButton 객체. 이 버튼에 해당하는 셀부터 탐색을 시작합니다.
     */
    private void performBFSExpansion(MineButton button) {
        // BFS 탐색을 위한 큐 생성.
        Queue<Cell> queue = new LinkedList<>();
        // 초기 클릭된 셀을 큐에 추가.
        queue.offer(button.getCell());

        // 8방향 이웃 탐색을 위한 행/열 변화량.
        int[] dr = {-1, -1, -1,  0,  0,  1,  1,  1};
        int[] dc = {-1,  0,  1, -1,  1, -1,  0,  1};

        // 큐가 비어있지 않은 동안 BFS 탐색 진행.
        while (!queue.isEmpty()) {
            Cell currentCell = queue.poll(); // 큐에서 현재 셀을 가져옴.
            int r = currentCell.getCellRow();
            int c = currentCell.getCellCol();

            // 현재 셀의 8방향 이웃 셀들을 순회.
            for (int i = 0; i < 8; i++) {
                int nr = r + dr[i];
                int nc = c + dc[i];

                // 유효한 보드 범위 내의 셀인지 확인.
                if (nr >= 0 && nr < thisGameRow && nc >= 0 && nc < thisGameColumn) {
                    Cell neighborCell = cells[nr][nc];
                    // 열리지 않았고 깃발이 없는 이웃 셀만 처리.
                    if (!neighborCell.isOpened() && !neighborCell.isFlagged()) {
                        neighborCell.setOpened(true);
                        buttonsPanel.setShapeOfButton(buttonsPanel.getMineButtons()[nr][nc]); // 셀 UI를 열린 상태로 업데이트.
                        nowOpenedCellsCount++;

                        // 인접 지뢰가 없는 빈 셀이면 큐에 추가하여 연쇄 확장.
                        if (neighborCell.getAdjacentMines() == 0) {
                            queue.offer(cells[nr][nc]);
                        }
                    }
                }
            }
        }
    }

    private void checkGameWin(){
        if(thisGameRow * thisGameColumn - nowOpenedCellsCount == thisGameMines){
            gameTimer.stopTimer();
            disableAllMineButtons();

            // 1. GameRecord 생성에 필요한 정보 수집
            String currentPlayerName = getPlayerName();
            if (currentPlayerName == null || currentPlayerName.trim().isEmpty()) {
                // 만약의 경우: 플레이어 이름이 설정되지 않았다면 기본값 또는 오류 처리
                System.err.println("플레이어 이름이 설정되지 않아 기록을 저장할 수 없습니다.");
                JOptionPane.showMessageDialog(jFrame, "플레이어 이름이 없어 기록을 저장할 수 없습니다.", "기록 저장 오류", JOptionPane.ERROR_MESSAGE);
                return;
            }
            long elapsedTime = (long) gameTimer.getMiliSeconds();
            double score = calculatePoint();
            LocalDateTime clientTimestamp = LocalDateTime.now(); // 클라이언트 PC의 달성 시각
            int difficulty = gameLevel; // 현재 게임 난이도

            // 2. GameRecord 객체 생성 (serverRecordedAt이 없는 편의 생성자 사용)
            GameRecord newRecord = new GameRecord(currentPlayerName, score, elapsedTime, clientTimestamp, difficulty);

            // 3. 개인 랭킹 처리 (기존 로직)
            PersonalRecordIO recordIO = new PersonalRecordIO(currentPlayerName);
            List<GameRecord> personalRankingList = recordIO.loadUserRanking();
            personalRankingList.add(newRecord); // 개인 랭킹에는 serverRecordedAt이 null인 상태로 추가됨
            Collections.sort(personalRankingList); // GameRecord의 compareTo에 의해 정렬 (serverRecordedAt이 null이면 나중으로 밀릴 수 있음)

            int maxPersonalRankingSize = 10;
            if (personalRankingList.size() > maxPersonalRankingSize) {
                personalRankingList = personalRankingList.subList(0, maxPersonalRankingSize);
            }
            recordIO.saveUserRanking(personalRankingList);
            System.out.println(currentPlayerName + "님의 개인 랭킹이 저장/업데이트되었습니다.");

            // 월드 랭킹 처리
            if (worldRankingManager != null) {
                try {
                    // newRecord 객체는 serverRecordedAt이 null인 상태로 전달됩니다.
                    // saveOrUpdatePlayerBestScore 내부에서 serverRecordedAt을 현재 서버 시간으로 설정하고 DB에 저장합니다.
                    worldRankingManager.saveOrUpdatePlayerBestScore(newRecord);
                    System.out.println(currentPlayerName + "님의 기록을 월드 랭킹에 저장/업데이트 시도했습니다.");
                } catch (Exception e) {
                    System.err.println("월드 랭킹 저장 중 오류 발생: " + e.getMessage());
                    e.printStackTrace();
                }
            } else {
                System.err.println("worldRankingManager가 null이어서 월드 랭킹을 처리할 수 없습니다.");
            }

            // 5. 승리 메시지 표시
            String winMessage = String.format("축하합니다. %s님 승리!\n점수: %.2f\n시간: %.2f초",
                    currentPlayerName, score, elapsedTime / 1000.0);
            JOptionPane.showMessageDialog(jFrame, winMessage, "게임 승리", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void ensureFirstClickIsSafe(int clickedRow, int clickedCol) {
        // 1. 만약 첫 클릭한 곳이 지뢰라면
        if (cells[clickedRow][clickedCol].isMine()) {
            // 1a. 해당 위치의 지뢰를 제거
            cells[clickedRow][clickedCol].setMine(false);

            // 1b. 다른 랜덤한 빈 칸을 찾아 지뢰를 새로 배치
            Random r = new Random();
            int newMineRow, newMineCol;
            while (true) {
                newMineRow = r.nextInt(thisGameRow);
                newMineCol = r.nextInt(thisGameColumn);
                // 새로 선택된 위치가 (원래 클릭된 위치이거나 또는 이미 지뢰가 있는 곳)이 아니라면
                if (!(newMineRow == clickedRow && newMineCol == clickedCol) && !cells[newMineRow][newMineCol].isMine()) {
                    cells[newMineRow][newMineCol].setMine(true);
                    break; // 새로운 위치에 지뢰 배치 완료
                }
            }
            // 1c. 지뢰 위치가 변경되었으므로, 모든 셀의 주변 지뢰 수를 다시 계산
            initAdjacentMineCount();
            System.out.println("첫 클릭이 지뢰여서 위치를 (" + newMineRow + ", " + newMineCol + ")(으)로 옮기고 주변 지뢰 수를 재계산했습니다.");
        }
        // 만약 첫 클릭한 곳이 지뢰가 아니었다면 아무것도 할 필요 없음
    }

    private Double calculatePoint(){
        double tmp = (thisGameRow * thisGameColumn * 10) -  (gameTimer.getMiliSeconds()/1000.0);
                tmp = Math.round(tmp * 100) / 100.0;
                return tmp;
    }

    private void showHint(Random r){
        while(true) {
            int i = r.nextInt(thisGameRow);
            int j = r.nextInt(thisGameColumn);
            if(!cells[i][j].isMine() && !cells[i][j].isOpened()) {
                String prompt = (i + 1) + " 행" + (j + 1) + " 열 위치를 열어보세요";
                JOptionPane.showMessageDialog(jFrame, prompt, "힌트", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
        }
    }

    public String getPlayerName() {
        return playerName;
    }

    public void setPlayerName(String playerName) {
        this.playerName = playerName;
    }

    private void disableAllMineButtons() {
        if (buttonsPanel != null && buttonsPanel.getMineButtons() != null) {
            for (MineButton[] rowButtons : buttonsPanel.getMineButtons()) {
                for (MineButton button : rowButtons) {
                    if (button != null) {
                        button.setEnabled(false);
                    }
                }
            }
        }
    }

    private JRadioButtonMenuItem createThemeMenuItem(String itemName, LookAndFeel laf, ButtonGroup group, boolean selected) {
        JRadioButtonMenuItem menuItem = new JRadioButtonMenuItem(itemName, selected);
        menuItem.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (menuItem.isSelected()) {
                    try {
                        UIManager.setLookAndFeel(laf);
                        SwingUtilities.updateComponentTreeUI(jFrame); // 전체 프레임 UI 업데이트

                        // 테마 변경 시 Preferences에 현재 선택된 테마 이름(itemName) 저장
                        prefs.put(PREF_KEY_THEME, itemName);
                        try {
                            prefs.flush(); // 변경사항 즉시 반영 (선택 사항, JVM 종료 시 자동 flush)
                            System.out.println("테마 저장: " + itemName);
                        } catch (BackingStoreException bse) {
                            System.err.println("테마 저장 실패: " + bse.getMessage());
                            bse.printStackTrace();
                        }

                    } catch (UnsupportedLookAndFeelException ex) {
                        ex.printStackTrace();
                        JOptionPane.showMessageDialog(jFrame,
                                "테마를 변경하는 중 오류가 발생했습니다: " + ex.getMessage(),
                                "테마 변경 오류", JOptionPane.ERROR_MESSAGE);
                    }
                }
            }
        });
        group.add(menuItem);
        return menuItem;
    }

    private void initializeLafMap() {
        lafMap.put("Light", new FlatLightLaf());
        lafMap.put("Dark", new FlatDarkLaf());
        lafMap.put("IntelliJ", new FlatIntelliJLaf());
        lafMap.put("Darcula", new FlatDarculaLaf());
    }
}
