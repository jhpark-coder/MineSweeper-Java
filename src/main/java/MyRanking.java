import javax.swing.*;
import java.util.List;

public class MyRanking extends PersonalRecordIO {
    //상단에는 내 1~10위 기록
    //하단에는 가장 직전 기록(없으면 안보여주고) 있으면 어떤 기록이었는지 보여줌
    //기존에 있던 사용자의 데이터를 받아옴
    //이쁘게 꾸밀 GUI 고민해봐야할듯.
    //        순번 이름 점수 달성시기 난이도 이렇게 보여줄거임(파일에 저장된대로)
    // 아래에는 1   AAA 35000 2025-05-30-11:30:45 EASY_LEVEL 의 식으로 표기
    // 배경에 무언가 이미지가 들어가면 좋을거같고
    // 1~3 쪽에는 금메달, 은메달, 동메달 등의 표시가 있으면 더 좋을듯
    // 이게 호출되면 새창으로 열림 호출하는 버튼은 메뉴 - 랭킹 - 내 랭킹

    JFrame frame;
    JPanel panel;
    List<GameRecord> grList;
    JTextArea jta;

    public MyRanking(String playerName) {
        super(playerName);
        panel = new JPanel();
        jta = new JTextArea();
        StringBuilder tmpStr=new StringBuilder();

        frame = new JFrame();
        frame.add(panel);
        grList = super.loadUserRanking();
        if(grList.isEmpty()){
            System.out.println("grList는 null");
        }
        for(GameRecord gr : grList){
            System.out.println(gr.toString());
            tmpStr.append(gr.toString()+'\n');
        }
        jta.setText(tmpStr.toString());
        panel.add(jta);
        frame.setSize(500,500);
        frame.setLocationRelativeTo(null);
        frame.setTitle("내 랭킹");
        frame.setVisible(true);

    }
}
