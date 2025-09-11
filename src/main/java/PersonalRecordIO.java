import java.io.*;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

public class PersonalRecordIO {
    // 파일 입출력하기
    // 프로그램 키면 텍스트 파일 있으면 기록 읽어오기(읽어오기가 먼저)
    // 기록 없으면 파일 만들기
    // 매 판이 끝날때 점수를 받아오기
    // 내 기록보다 좋으면 알려주기
    // 정리하면
    // 1. 파일 읽기
    // 2. 파일 읽은 값 리스트등에 저장해두기
    // 3. 게임 종료 후 점수 받기
    // 4-1. 점수가 기존 랭킹의 가장 낮은 점수보다 낮다면(상위 10개만 저장) 나의 랭킹과 이번 점수만 보여주고 넘어감
    // 4-2. 만약 점수가 내 기존 랭킹 점수 순위권이면(5등보다 크다면) 저장함
    // 5-1. 내 기록이 월드 레코드가 없다면(아예 한번도 등록 안한 경우) 월드레코드에 등록할거냐고 물어봄
    // 5-2. 이후 내 기록이 월드 레코드에 저장된 내 기록보다 높다면 월드 레코드에 기록하겠냐고 물어봄
    // 5-3. 월드 레코드에 기록하고 월드 랭킹 알려줌
    // 나눠서 일단 파일 입출력 / 내 개인 기록에 저장 / 월드 레코드 관련
    // 이런식으로 진행할 예정. 월드 레코드는 DB및 서버 이용 필요.


    //파일 저장하고 읽어올 자료를 뭘 할지 고민해보면
    // 1. 사용자 이름(처음 파일 킬때 입력, 대소문자 구분, 파일명은 사용자 닉네임으로)
    // 2-1. 해당 파일명이 없다면 저장된 사용자가 없습니다. 새로 파일을 생성합니다.
    // 2-2. 해당 파일명이 있다면 어서오십시오 XXX님
    // 3-1. 텍스트파일에 기록된 내용은 (닉네임은 불필요 파일명이 곧 닉네임이므로) 점수, 현재 시간(같은 점수면 빠를수록 앞선 기록으로 계산할 예정)
    // 그럼 불러오고 저장하는 String타입 리스트에는 1. 닉네임(이건 나중에 체크용) 2. 점수(String값이므로 비교할땐 정수형으로 형변환) 3. 시간(Data타입), 4. 난이도 등이 포함


    protected String playerName;
    protected String rankingFilePath; // 파일 경로를 멤버 변수로 가질 수 있음

    public PersonalRecordIO(String playerName) {
        this.playerName = playerName;
        // 파일명에 사용할 수 없는 문자 제거/변경 (선택적이지만 권장)
        String sanitizedPlayerName = playerName.replaceAll("[^a-zA-Z0-9_.-]", "_");
        this.rankingFilePath = "./rankings/" + sanitizedPlayerName + "_ranking.txt"; // 하위 폴더에 저장 권장
    }

    // 반환 타입을 List<GameRecord>로 변경하여 읽어온 데이터를 반환하도록 함
    public List<GameRecord> loadUserRanking() { // 메소드 이름 변경 (input -> load)
        List<GameRecord> rankingList = new ArrayList<>();
        File rankingFile = new File(rankingFilePath);

        // 1. 파일이 존재하지 않으면 빈 파일 생성 시도
        if (!rankingFile.exists()) {
            System.out.println("랭킹 파일이 존재하지 않습니다: " + rankingFilePath);
            try {
                // 상위 디렉토리 생성 (./rankings/ 폴더가 없다면)
                File parentDir = rankingFile.getParentFile();
                if (parentDir != null && !parentDir.exists()) {
                    if (parentDir.mkdirs()) {
                        System.out.println("랭킹 디렉토리 생성: " + parentDir.getAbsolutePath());
                    } else {
                        System.err.println("랭킹 디렉토리 생성 실패: " + parentDir.getAbsolutePath());
                        // 디렉토리 생성 실패 시 더 이상 진행하기 어려울 수 있음
                        return rankingList; // 빈 리스트 반환
                    }
                }

                // 빈 파일 생성
                if (rankingFile.createNewFile()) {
                    System.out.println("새로운 랭킹 파일 생성: " + rankingFile.getAbsolutePath());
                }
                // 파일이 성공적으로 생성되었거나, 이미 존재했더라도 (경쟁 조건 등으로)
                // 이 시점에서는 파일이 있어야 함. 하지만 내용은 비어있을 것임.
                // 따라서 바로 아래의 FileReader로 진행해도 FileNotFoundException은 발생하지 않아야 함.
                // (단, createNewFile() 실패 시에는 여전히 발생 가능)
            } catch (IOException e) {
                System.err.println("랭킹 파일 생성 중 오류 발생: " + e.getMessage());
                // 파일 생성에 실패하면 빈 리스트를 반환하거나,
                // 사용자에게 알리고 프로그램을 종료하는 등의 처리가 필요할 수 있음.
                return rankingList; // 빈 리스트 반환
            }
        }

        // 2. 파일 읽기
        // try-with-resources 구문을 사용하면 reader.close()를 명시적으로 호출할 필요 없음
        try (BufferedReader br = new BufferedReader(new FileReader(rankingFile))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty()) { // 빈 줄은 건너뛰기
                    continue;
                }
                String[] tempArr = line.split("#"); // 구분자 '#' 사용
                if (tempArr.length == 5) { // GameRecord 생성에 필요한 필드 수 확인
                    try {
                        GameRecord gr = GameRecord.fromFileString(line);
                        if(gr != null) {
                            rankingList.add(gr);
                        }
                    } catch (NumberFormatException | DateTimeParseException e) {
                        System.err.println("랭킹 데이터 파싱 오류 (잘못된 형식): " + line + " - " + e.getMessage());
                        // 잘못된 형식의 라인은 건너뛰거나, 오류 처리
                    } catch (ArrayIndexOutOfBoundsException e) {
                        System.err.println("랭킹 데이터 파싱 오류 (필드 부족): " + line + " - " + e.getMessage());
                    }
                } else {
                    System.err.println("랭킹 데이터 형식 오류 (필드 개수 불일치): " + line);
                }
            }
        } catch (FileNotFoundException e) {
            // 이 예외는 위에서 파일을 생성했으므로 이론적으로는 발생하지 않아야 함.
            // 하지만 파일 생성에 실패했거나, 생성 직후 다른 프로세스에 의해 삭제되는 등의
            // 매우 드문 경우를 대비하여 로깅.
            System.err.println("랭킹 파일을 찾을 수 없습니다 (읽기 시도 중 - 예상치 못한 상황): " + rankingFilePath + " - " + e.getMessage());
        } catch (IOException e) {
            System.err.println("랭킹 파일 읽기 중 오류 발생: " + e.getMessage());
        }

        return rankingList; // 읽어온 (또는 빈) 랭킹 리스트 반환
    }

    // 랭킹 저장 메소드 (예시)
    public void saveUserRanking(List<GameRecord> rankingList) {
        File rankingFile = new File(rankingFilePath);
        // 상위 디렉토리 생성 (파일 쓰기 전에도 확인)
        try {
            File parentDir = rankingFile.getParentFile();
            if (parentDir != null && !parentDir.exists()) {
                if (!parentDir.mkdirs()) {
                    System.err.println("랭킹 저장 디렉토리 생성 실패: " + parentDir.getAbsolutePath());
                    return; // 저장 실패
                }
            }
        } catch (Exception e) {
            System.err.println("랭킹 저장 디렉토리 확인 중 오류: " + e.getMessage());
            return;
        }


        try (BufferedWriter bw = new BufferedWriter(new FileWriter(rankingFile, false))) { // false: 덮어쓰기
            for (GameRecord record : rankingList) {
                bw.write(record.toFileString()); // GameRecord에 toFileString() 메소드가 있다고 가정
                bw.newLine();
            }
            System.out.println("랭킹 저장 완료: " + rankingFile.getAbsolutePath());
        } catch (IOException e) {
            System.err.println("랭킹 파일 쓰기 오류: " + e.getMessage());
        }
    }
}
