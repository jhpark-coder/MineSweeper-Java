import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

// GameRecord 클래스가 동일 패키지 또는 import 가능해야 함
// 예: import com.yourgame.records.GameRecord;

public class WorldRanking {

    // --- DB 연결 정보 (실제 환경에 맞게 수정하세요) ---
    // MySQL JDBC URL 형식: jdbc:mysql://[host1][:port1][,[host2][:port2]]...[/[database]] »
    // [?propertyName1=propertyValue1[&propertyName2=propertyValue2]...]
    // serverTimezone=Asia/Seoul 또는 UTC 등을 명시하는 것이 좋습니다.
    private static final String DB_URL = "jdbc:mysql://localhost:3306/mine_sweeper_db?serverTimezone=Asia/Seoul"; // <<= DB URL 수정!
    private static final String DB_USER = "minesweeper_user";      // <<= DB 사용자 이름 수정! (애플리케이션용 공용 계정)
    private static final String DB_PASSWORD = "123123";  // <<= DB 비밀번호 수정!

    // 테이블 이름 상수
    private static final String TABLE_PLAYER_BEST_SCORES = "player_best_scores";
    private static final String TABLE_ADMIN_USERS = "admin_users";

    private static HikariDataSource dataSource; // 커넥션 풀 데이터 소스

    /**
     * 생성자.
     * 애플리케이션 로드 시 한 번 호출되어 커넥션 풀을 초기화합니다.
     * (또는 static 초기화 블록을 사용할 수도 있습니다)
     */
    public WorldRanking() {
        if (dataSource == null) {
            System.out.println("HikariCP 커넥션 풀을 초기화합니다...");
            HikariConfig config = new HikariConfig();
            config.setJdbcUrl(DB_URL);
            config.setUsername(DB_USER);
            config.setPassword(DB_PASSWORD);

            // --- HikariCP 권장 설정 (튜닝 가능) ---
            config.setMaximumPoolSize(10); // 풀의 최대 활성 연결 수
            config.setMinimumIdle(5);    // 풀에서 유지할 최소 유휴 연결 수
            config.setConnectionTimeout(30000); // 연결 시도 타임아웃 (30초)
            config.setIdleTimeout(600000);   // 유휴 연결 최대 유지 시간 (10분)
            config.setMaxLifetime(1800000);  // 연결 최대 수명 (30분)

            // MySQL 드라이버 사용 시 권장되는 추가 속성 (성능 향상)
            config.addDataSourceProperty("cachePrepStmts", "true"); // Prepared Statement 캐싱 활성화
            config.addDataSourceProperty("prepStmtCacheSize", "250"); // 캐시할 Prepared Statement 수
            config.addDataSourceProperty("prepStmtCacheSqlLimit", "2048"); // 캐시할 SQL의 최대 길이
            config.addDataSourceProperty("useServerPrepStmts", "true"); // 서버 측 Prepared Statement 사용
            config.addDataSourceProperty("useLocalSessionState", "true");
            config.addDataSourceProperty("rewriteBatchedStatements", "true");
            config.addDataSourceProperty("cacheResultSetMetadata", "true");
            config.addDataSourceProperty("cacheServerConfiguration", "true");
            config.addDataSourceProperty("elideSetAutoCommits", "true");
            config.addDataSourceProperty("maintainTimeStats", "false");

            // JDBC 드라이버 클래스 이름 (선택 사항, HikariCP가 보통 URL로 유추함)
            // config.setDriverClassName("com.mysql.cj.jdbc.Driver");

            try {
                dataSource = new HikariDataSource(config);
                System.out.println("HikariCP 커넥션 풀 초기화 완료.");
            } catch (Exception e) {
                System.err.println("HikariCP 커넥션 풀 초기화 실패: " + e.getMessage());
                // 실제 애플리케이션에서는 이 경우 심각한 오류로 처리해야 함
                throw new RuntimeException("데이터베이스 커넥션 풀을 초기화할 수 없습니다.", e);
            }
        }
    }

    // DB 연결을 풀에서 가져오는 private 헬퍼 메소드
    private Connection getConnection() throws SQLException {
        if (dataSource == null) {
            // 이 경우는 생성자가 호출되지 않았거나 초기화에 실패한 경우
            // 실제로는 발생하면 안 됨. 방어적으로 예외 처리.
            System.err.println("에러: DataSource가 초기화되지 않았습니다. WorldRanking 객체를 먼저 생성해야 합니다.");
            throw new SQLException("DataSource is not initialized.");
        }
        return dataSource.getConnection(); // 풀에서 연결을 가져옴
    }

    /**
     * 특정 플레이어의 최고 기록을 조회합니다.
     *
     * @param playerName 조회할 플레이어 이름
     * @return GameRecord 객체 (서버 기록 시간 포함), 기록이 없으면 null
     */
    public GameRecord getPlayerBestScore(String playerName) {
        String sql = "SELECT score, elapsed_time_millis, achieved_timestamp, difficulty_level, server_recorded_at " +
                "FROM " + TABLE_PLAYER_BEST_SCORES + " WHERE player_name = ?";

        try (Connection conn = getConnection(); // 풀에서 연결 가져오기
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, playerName);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    double score = rs.getDouble("score");
                    long elapsedTimeMillis = rs.getLong("elapsed_time_millis");
                    LocalDateTime achievedTimestamp = rs.getTimestamp("achieved_timestamp").toLocalDateTime();
                    int difficultyLevel = rs.getInt("difficulty_level");
                    Timestamp serverRecordedAtTs = rs.getTimestamp("server_recorded_at");
                    LocalDateTime serverRecordedAt = (serverRecordedAtTs != null) ? serverRecordedAtTs.toLocalDateTime() : null;

                    return new GameRecord(playerName, score, elapsedTimeMillis, achievedTimestamp, difficultyLevel, serverRecordedAt);
                }
            }
        } catch (SQLException e) {
            System.err.println("플레이어 최고 기록 조회 오류 (" + playerName + "): " + e.getMessage());
        }
        return null;
    }

    /**
     * 새로운 게임 기록을 저장하거나, 기존 최고 기록보다 좋으면 업데이트합니다.
     *
     * @param newRecordToSave 저장 또는 업데이트할 GameRecord 객체
     */
    public void saveOrUpdatePlayerBestScore(GameRecord newRecordToSave) {

        System.out.println("[DEBUG] saveOrUpdatePlayerBestScore 호출됨. newRecord: " + newRecordToSave);
        GameRecord existingRecord = getPlayerBestScore(newRecordToSave.getPlayerName());
        System.out.println("[DEBUG] existingRecord: " + existingRecord);
        LocalDateTime serverTimeNow = LocalDateTime.now();
        newRecordToSave.setServerRecordedAt(serverTimeNow); // 중요!
        System.out.println("[DEBUG] newRecord (serverTimeNow 설정 후): " + newRecordToSave);

        if (existingRecord == null) {
            String sqlInsert = "INSERT INTO " + TABLE_PLAYER_BEST_SCORES +
                    " (player_name, score, elapsed_time_millis, achieved_timestamp, difficulty_level, server_recorded_at) " +
                    "VALUES (?, ?, ?, ?, ?, ?)";
            try (Connection conn = getConnection();
                 PreparedStatement pstmt = conn.prepareStatement(sqlInsert)) {
                pstmt.setString(1, newRecordToSave.getPlayerName());
                pstmt.setDouble(2, newRecordToSave.getScore());
                pstmt.setLong(3, newRecordToSave.getElapsedTimeMillis());
                pstmt.setTimestamp(4, Timestamp.valueOf(newRecordToSave.getTimestamp()));
                pstmt.setInt(5, newRecordToSave.getDifficultyLevel());
                pstmt.setTimestamp(6, Timestamp.valueOf(serverTimeNow));
                pstmt.executeUpdate();
                System.out.println(newRecordToSave.getPlayerName() + "님의 새 최고 기록 저장 완료.");
            } catch (SQLException e) {
                System.err.println("새 최고 기록 삽입 오류 ("+ newRecordToSave.getPlayerName() +"): " + e.getMessage());
            }
        } else {
            if (newRecordToSave.compareTo(existingRecord) < 0) {
                String sqlUpdate = "UPDATE " + TABLE_PLAYER_BEST_SCORES + " SET score = ?, " +
                        "elapsed_time_millis = ?, achieved_timestamp = ?, difficulty_level = ?, " +
                        "server_recorded_at = ? " +
                        "WHERE player_name = ?";
                try (Connection conn = getConnection();
                     PreparedStatement pstmt = conn.prepareStatement(sqlUpdate)) {
                    pstmt.setDouble(1, newRecordToSave.getScore());
                    pstmt.setLong(2, newRecordToSave.getElapsedTimeMillis());
                    pstmt.setTimestamp(3, Timestamp.valueOf(newRecordToSave.getTimestamp()));
                    pstmt.setInt(4, newRecordToSave.getDifficultyLevel());
                    pstmt.setTimestamp(5, Timestamp.valueOf(serverTimeNow));
                    pstmt.setString(6, newRecordToSave.getPlayerName());
                    pstmt.executeUpdate();
                    System.out.println(newRecordToSave.getPlayerName() + "님의 최고 기록 갱신 완료.");
                } catch (SQLException e) {
                    System.err.println("최고 기록 갱신 오류 ("+ newRecordToSave.getPlayerName() +"): " + e.getMessage());
                }
            } else {
                System.out.println(newRecordToSave.getPlayerName() + "님, 기존 최고 기록을 갱신하지 못했습니다.");
            }
        }
    }

    /**
     * 상위 랭킹 기록을 가져옵니다.
     *
     * @param limit 가져올 랭킹 수
     * @return GameRecord 객체 리스트
     */
    public List<GameRecord> getTopRankings(int limit) {
        List<GameRecord> rankings = new ArrayList<>();
        String sql = "SELECT player_name, score, elapsed_time_millis, achieved_timestamp, difficulty_level, server_recorded_at " +
                "FROM " + TABLE_PLAYER_BEST_SCORES + " " +
                "ORDER BY score DESC, server_recorded_at ASC LIMIT ?";

        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, limit);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    String playerName = rs.getString("player_name");
                    double score = rs.getDouble("score");
                    long elapsedTimeMillis = rs.getLong("elapsed_time_millis");
                    LocalDateTime achievedTimestamp = rs.getTimestamp("achieved_timestamp").toLocalDateTime();
                    int difficultyLevel = rs.getInt("difficulty_level");
                    Timestamp serverRecordedAtTs = rs.getTimestamp("server_recorded_at");
                    LocalDateTime serverRecordedAt = (serverRecordedAtTs != null) ? serverRecordedAtTs.toLocalDateTime() : null;

                    rankings.add(new GameRecord(playerName, score, elapsedTimeMillis, achievedTimestamp, difficultyLevel, serverRecordedAt));
                }
            }
        } catch (SQLException e) {
            System.err.println("상위 랭킹 조회 오류: " + e.getMessage());
        }
        return rankings;
    }

    /**
     * 해당 사용자가 관리자인지 확인합니다.
     *
     * @param username 확인할 사용자 이름
     * @return 관리자이면 true, 아니면 false
     */
    public boolean isAdmin(String username) {
        if (username == null || username.trim().isEmpty()) {
            return false;
        }
        String sql = "SELECT 1 FROM " + TABLE_ADMIN_USERS + " WHERE username = ?";
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, username);
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            System.err.println("관리자 확인 오류 (" + username + "): " + e.getMessage());
        }
        return false;
    }

    /**
     * (관리자 기능) 특정 플레이어의 기록을 삭제합니다.
     *
     * @param playerName 삭제할 플레이어 이름
     * @return 삭제 성공 시 true, 실패 시 false
     */
    public boolean deletePlayerRecord(String playerName) {
        if (playerName == null || playerName.trim().isEmpty()) {
            return false;
        }
        String sql = "DELETE FROM " + TABLE_PLAYER_BEST_SCORES + " WHERE player_name = ?";
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, playerName);
            int affectedRows = pstmt.executeUpdate();
            if (affectedRows > 0) {
                System.out.println(playerName + "님의 기록 삭제 완료.");
                return true;
            } else {
                System.out.println(playerName + "님의 기록을 찾을 수 없어 삭제하지 못했습니다.");
                return false;
            }
        } catch (SQLException e) {
            System.err.println("플레이어 기록 삭제 오류 (" + playerName + "): " + e.getMessage());
            return false;
        }
    }

    /**
     * (관리자 기능) 새로운 관리자 사용자를 추가합니다.
     *
     * @param username 추가할 관리자 이름
     * @return 추가 성공 또는 이미 존재하면 true, 실패 시 false
     */
    public boolean addAdminUser(String username) {
        if (username == null || username.trim().isEmpty()) {
            System.err.println("관리자 이름은 비어 있을 수 없습니다.");
            return false;
        }
        if (isAdmin(username)) {
            System.out.println(username + "님은 이미 관리자입니다.");
            return true;
        }
        String sql = "INSERT INTO " + TABLE_ADMIN_USERS + " (username) VALUES (?)";
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, username);
            pstmt.executeUpdate();
            System.out.println(username + "님을 관리자로 추가했습니다.");
            return true;
        } catch (SQLException e) {
            System.err.println("관리자 추가 오류 (" + username + "): " + e.getMessage());
            return false;
        }
    }

    /**
     * (관리자 기능) 관리자 사용자를 삭제합니다.
     *
     * @param username 삭제할 관리자 이름
     * @return 삭제 성공 시 true, 실패 시 false
     */
    public boolean removeAdminUser(String username) {
        if (username == null || username.trim().isEmpty()) {
            System.err.println("삭제할 관리자 이름은 비어 있을 수 없습니다.");
            return false;
        }
        String sql = "DELETE FROM " + TABLE_ADMIN_USERS + " WHERE username = ?";
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, username);
            int affectedRows = pstmt.executeUpdate();
            if (affectedRows > 0) {
                System.out.println(username + "님의 관리자 권한을 삭제했습니다.");
                return true;
            } else {
                System.out.println(username + "님은 관리자가 아니거나 존재하지 않는 사용자입니다.");
                return false;
            }
        } catch (SQLException e) {
            System.err.println("관리자 삭제 오류 (" + username + "): " + e.getMessage());
            return false;
        }
    }

    /**
     * 애플리케이션 종료 시 커넥션 풀을 닫습니다.
     * 웹 애플리케이션의 경우 ServletContextListener 등에서 호출할 수 있습니다.
     * 독립 실행형 애플리케이션의 경우 main 메서드 종료 전에 호출합니다.
     */
    public void shutdown() {
        if (dataSource != null && !dataSource.isClosed()) {
            System.out.println("HikariCP 커넥션 풀을 종료합니다...");
            dataSource.close();
            System.out.println("HikariCP 커넥션 풀 종료 완료.");
        }
    }

    // --- 테스트용 main 메소드 ---
    public static void main(String[] args) {
        // WorldRanking 인스턴스 생성 시 커넥션 풀 초기화
        WorldRanking rankingManager = new WorldRanking();

        // DB 및 테이블이 생성되어 있고, DB 연결 정보가 올바르게 설정되어 있어야 합니다.
        // (DB_URL, DB_USER, DB_PASSWORD)

        System.out.println("--- 관리자 테스트 ---");
        rankingManager.addAdminUser("MasterAdmin");
        System.out.println("MasterAdmin은 관리자인가? " + rankingManager.isAdmin("MasterAdmin"));

        System.out.println("\n--- 랭킹 기록 테스트 ---");
        GameRecord rec1 = new GameRecord("HeroPlayer", 200.0, 15000L, LocalDateTime.now().minusDays(1), 2);
        rankingManager.saveOrUpdatePlayerBestScore(rec1);

        try { Thread.sleep(100); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }

        GameRecord rec2 = new GameRecord("SpeedyGonzales", 200.0, 14000L, LocalDateTime.now().minusHours(10), 2); // 점수 같음
        rankingManager.saveOrUpdatePlayerBestScore(rec2); // serverRecordedAt이 rec1보다 나중이므로, rec1이 더 높은 순위

        try { Thread.sleep(100); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }

        GameRecord rec3_updateHero = new GameRecord("HeroPlayer", 210.0, 13000L, LocalDateTime.now().minusHours(5), 2); // HeroPlayer 점수 갱신
        rankingManager.saveOrUpdatePlayerBestScore(rec3_updateHero);


        System.out.println("\n--- 현재 상위 랭킹 (최대 5명) ---");
        List<GameRecord> topRankings = rankingManager.getTopRankings(5);
        if (topRankings.isEmpty()) {
            System.out.println("랭킹 기록이 없습니다.");
        } else {
            for (int i = 0; i < topRankings.size(); i++) {
                System.out.printf("%d. %s\n", i + 1, topRankings.get(i));
            }
        }

        // 애플리케이션 종료 전 커넥션 풀 닫기 (main 메서드에서 테스트 시)
        rankingManager.shutdown();
    }
}