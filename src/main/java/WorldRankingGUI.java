import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.List;
// GameRecord와 WorldRanking 클래스가 같은 패키지에 있거나 import 되어야 합니다.
// 예: import com.yourgame.GameRecord;
// 예: import com.yourgame.WorldRanking;

public class WorldRankingGUI {
    private JFrame frame;
    private JTable rankingTable;
    private DefaultTableModel tableModel;
    private WorldRanking worldRankingManager; // DB 작업을 위한 WorldRanking 클래스 인스턴스

    // 난이도 문자열 매핑 (GameManager의 상수와 일치시킴)
    private final String[] DIFFICULTY_STRINGS = {"초급", "중급", "고급", "커스텀"};

    public WorldRankingGUI(WorldRanking worldRankingManager, JFrame parentFrame) {
        this.worldRankingManager = worldRankingManager;

        frame = new JFrame("월드 랭킹");
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE); // 현재 창만 닫기
        frame.setSize(750, 400); // 창 크기 조절

        // 테이블 모델 생성 (편집 불가)
        String[] columnNames = {"순위", "이름", "점수", "클리어 시간(초)", "달성 시각(PC)", "난이도", "서버 기록 시각"};
        tableModel = new DefaultTableModel(columnNames, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false; // 모든 셀 편집 불가
            }
        };
        rankingTable = new JTable(tableModel);
        rankingTable.setFillsViewportHeight(true); // 테이블이 스크롤 패널의 전체 높이를 사용하도록 설정
        rankingTable.setAutoCreateRowSorter(true); // 테이블 헤더 클릭 시 정렬 기능 활성화

        // 테이블 컬럼 너비 설정 (선택 사항)
        rankingTable.getColumnModel().getColumn(0).setPreferredWidth(40);  // 순위
        rankingTable.getColumnModel().getColumn(1).setPreferredWidth(120); // 이름
        rankingTable.getColumnModel().getColumn(2).setPreferredWidth(80);  // 점수
        rankingTable.getColumnModel().getColumn(3).setPreferredWidth(100); // 클리어 시간
        rankingTable.getColumnModel().getColumn(4).setPreferredWidth(120); // 달성 시각(PC)
        rankingTable.getColumnModel().getColumn(5).setPreferredWidth(70);  // 난이도
        rankingTable.getColumnModel().getColumn(6).setPreferredWidth(120); // 서버 기록 시각

        JScrollPane scrollPane = new JScrollPane(rankingTable);
        frame.add(scrollPane, BorderLayout.CENTER);

        loadAndDisplayRankings(); // 랭킹 데이터 로드 및 표시

        frame.setLocationRelativeTo(parentFrame); // 부모 프레임(게임 창) 기준으로 위치 설정
        frame.setVisible(true);
    }

    private void loadAndDisplayRankings() {
        tableModel.setRowCount(0); // 기존 테이블 내용 초기화

        // WorldRanking 클래스를 통해 DB에서 상위 랭킹 가져오기 (예: 상위 20개)
        List<GameRecord> topRankings = worldRankingManager.getTopRankings(20);

        if (topRankings.isEmpty()) {
            // 랭킹 데이터가 없을 경우 처리 (예: 메시지 표시)
            // 여기서는 간단히 테이블을 비워둡니다. 또는 JLabel 등으로 메시지를 표시할 수 있습니다.
            System.out.println("월드 랭킹 데이터가 없습니다.");
            // 예: tableModel.addRow(new Object[]{"", "랭킹 데이터가 없습니다.", "", "", "", "", ""});
        } else {
            DateTimeFormatter pcTimeFormatter = DateTimeFormatter.ofPattern("yy-MM-dd HH:mm");
            DateTimeFormatter serverTimeFormatter = DateTimeFormatter.ofPattern("yy-MM-dd HH:mm:ss");

            for (int i = 0; i < topRankings.size(); i++) {
                GameRecord record = topRankings.get(i);
                String difficultyStr = "알 수 없음";
                int level = record.getDifficultyLevel();
                if (level >= 0 && level < DIFFICULTY_STRINGS.length) {
                    difficultyStr = DIFFICULTY_STRINGS[level];
                }

                Object[] rowData = {
                        i + 1, // 순위
                        record.getPlayerName(),
                        String.format("%.2f", record.getScore()),
                        String.format("%.3f", record.getElapsedTimeMillis() / 1000.0),
                        record.getTimestamp() != null ? record.getTimestamp().format(pcTimeFormatter) : "N/A",
                        difficultyStr,
                        record.getServerRecordedAt() != null ? record.getServerRecordedAt().format(serverTimeFormatter) : "N/A"
                };
                tableModel.addRow(rowData);
            }
        }
    }

}