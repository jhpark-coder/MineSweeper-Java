import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.Objects;

public class GameRecord implements Comparable<GameRecord> {
    private String playerName;
    private double score;
    private long elapsedTimeMillis;
    private LocalDateTime timestamp;    // 달성 시각 (클라이언트 PC 시간)
    private int difficultyLevel;
    private final static String DELEMITER="#"; // 파일 저장/로드 시 사용
    private final String[] levelStr= {"EASY_LEVEL", "NORMAL_LEVEL", "HARD_LEVEL", "CUSTOM_LEVEL"};
    private LocalDateTime serverRecordedAt; // 서버에 기록된 시각

    private static final DateTimeFormatter FILE_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE_TIME; // fromFileString, toFileString에 사용

    // 생성자 1: 모든 필드를 받는 생성자 (주로 DB에서 로드 시 사용)
    public GameRecord(String playerName, double score, long elapsedTimeMillis, LocalDateTime timestamp, int difficultyLevel, LocalDateTime serverRecordedAt) {
        this.playerName = playerName;
        this.score = score;
        this.elapsedTimeMillis = elapsedTimeMillis;
        this.timestamp = timestamp;
        this.difficultyLevel = difficultyLevel;
        this.serverRecordedAt = serverRecordedAt;
    }

    // 생성자 2: serverRecordedAt 없이 생성 (클라이언트에서 새 기록 생성 또는 로컬 파일 로드 시 사용)
    // <<<< 중요: 이 생성자가 GameManager와 PersonalRecordIO에 필요합니다! >>>>
    public GameRecord(String playerName, double score, long elapsedTimeMillis, LocalDateTime timestamp, int difficultyLevel) {
        this(playerName, score, elapsedTimeMillis, timestamp, difficultyLevel, null); // serverRecordedAt을 null로 초기화
    }

    // Getters
    public String getPlayerName() { return playerName; }
    public double getScore() { return score; }
    public long getElapsedTimeMillis() { return elapsedTimeMillis; }
    public LocalDateTime getTimestamp() { return timestamp; } // 클라이언트 PC 달성 시각
    public int getDifficultyLevel() { return difficultyLevel; }
    public LocalDateTime getServerRecordedAt() { return serverRecordedAt; }

    // Setter
    public void setServerRecordedAt(LocalDateTime serverRecordedAt) {
        this.serverRecordedAt = serverRecordedAt;
    }

    // toFileString: 로컬 파일 저장용 (serverRecordedAt 미포함)
    public String toFileString() {
        return String.join(DELEMITER,
                playerName,
                String.valueOf(score),
                String.valueOf(elapsedTimeMillis),
                timestamp.format(FILE_FORMATTER),
                String.valueOf(difficultyLevel)
        );
    }

    // 로컬 파일 로드용 (serverRecordedAt은 null로 설정)
    public static GameRecord fromFileString(String line) {
        try {
            String[] parts = line.split(DELEMITER, 5); // 파싱할 부분 5개
            if (parts.length < 5) {
                System.err.println("랭킹 데이터 형식 오류 (필드 부족): " + line);
                return null;
            }
            String name = parts[0];
            double scr = Double.parseDouble(parts[1]);
            long time = Long.parseLong(parts[2]);
            LocalDateTime ts = LocalDateTime.parse(parts[3], FILE_FORMATTER);
            int level = Integer.parseInt(parts[4]);
            return new GameRecord(name, scr, time, ts, level);
        } catch (Exception e) {
            System.err.println("랭킹 데이터 파싱 오류: " + line + " - " + e.getMessage());
            return null;
        }
    }

    @Override
    public String toString() {
        double seconds = elapsedTimeMillis / 1000.0;
        String difficultyStr = (difficultyLevel >= 0 && difficultyLevel < levelStr.length) ? levelStr[difficultyLevel] : "UNKNOWN_LEVEL";
        String clientTimeStr = (timestamp != null) ? timestamp.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) : "N/A";
        String serverTimeStr = (serverRecordedAt != null) ? serverRecordedAt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) : "N/A";

        return String.format("이름: %s, 점수: %.2f, 시간: %.3f초, 달성시각(PC): %s, 난이도: %s, 서버기록시각: %s",
                playerName, score, seconds, clientTimeStr, difficultyStr, serverTimeStr);
    }

    @Override
    public int compareTo(GameRecord other) {
        if (other == null) return -1;
        int scoreCompare = Double.compare(other.score, this.score);
        if (scoreCompare != 0) {
            return scoreCompare;
        }
        return Objects.compare(this.serverRecordedAt, other.serverRecordedAt,
                Comparator.nullsLast(LocalDateTime::compareTo));
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        GameRecord that = (GameRecord) o;
        return Double.compare(that.score, score) == 0 &&
                elapsedTimeMillis == that.elapsedTimeMillis &&
                difficultyLevel == that.difficultyLevel &&
                Objects.equals(playerName, that.playerName) &&
                Objects.equals(timestamp, that.timestamp) &&
                Objects.equals(serverRecordedAt, that.serverRecordedAt);
    }

    @Override
    public int hashCode() {
        return Objects.hash(playerName, score, elapsedTimeMillis, timestamp, difficultyLevel, serverRecordedAt);
    }
}