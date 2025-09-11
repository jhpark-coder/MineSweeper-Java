import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;

/*
상단에 위치한 상태창패널
좌측은 현재 남은 깃발 갯수(깃발을 사용하면 갯수가 줄어들고, 반대로 치우면 갯수가 늘어남)
가운데는 재시작버튼(좌클릭에만 반응)
우측은 현재 진행 시간(자바 시간메소드 이용)
 */

public class StatusPanel extends JPanel {

    private int remainingFlagsCount;
    private JLabel flagLabel;
    private JLabel timeLabel;
    private ImageIcon smileIcon;
    private ImageIcon pressedSmileIcon;


    StatusPanel(ActionListener actionListener, MouseListener mouseListener, int remainingFlagsCount){
        super();
        this.remainingFlagsCount = remainingFlagsCount;
        setLayout(new GridLayout(1,3));
        JPanel jPanel1 = new JPanel(new BorderLayout());
        flagLabel = new JLabel();

        flagLabel.setHorizontalAlignment(SwingConstants.CENTER); // 레이블 내 텍스트 수평 중앙 정렬
        flagLabel.setVerticalAlignment(SwingConstants.CENTER);   // 레이블 내 텍스트 수직 중앙 정렬
        JPanel jPanel2 = new JPanel();
        JPanel jPanel3 = new JPanel(new BorderLayout());
        JButton mb = new JButton();
        mb.addActionListener(actionListener);
        mb.setActionCommand("RESET_BUTTON_CLICKED");
        setResetButtonGUI(mb);
        jPanel2.setLayout(new FlowLayout(FlowLayout.CENTER));
        jPanel2.add(mb, BorderLayout.CENTER);
        add(jPanel1);
        add(jPanel2);

        Font flagFont = new Font("굴림", Font.BOLD, 22);
        Font timeFont = null;

        timeLabel = new JLabel();
        timeLabel.setHorizontalAlignment(SwingConstants.CENTER); // 레이블 내 텍스트 수평 중앙 정렬
        timeLabel.setVerticalAlignment(SwingConstants.CENTER);   // 레이블 내 텍스트 수직 중앙 정렬
        try (InputStream fontStream = StatusPanel.class.getResourceAsStream("/fonts/7 Segment.ttf")) { // InputStream 자동 닫힘
            if (fontStream != null) {
                timeFont = Font.createFont(Font.TRUETYPE_FONT, fontStream).deriveFont(24f);
                flagLabel.setFont(flagFont);
                timeLabel.setFont(timeFont);
            } else {
                System.err.println("폰트 파일을 찾을 수 없습니다");
            }
        } catch (FontFormatException e) {
            throw new RuntimeException(e);
        }
        catch (IOException e) {
            System.err.println("폰트 파일 IO 오류: " + e.getMessage());
        }
        jPanel1.add(flagLabel);
        jPanel3.add(timeLabel);
        add(jPanel3);
    }

    public int getRemainningFlagsCount() {
        return remainingFlagsCount;
    }

    public void setRemainningFlagsCount(int remainningFlagsCount) {
        this.remainingFlagsCount = remainningFlagsCount;
    }


    public void updateFlagDisplay(){
        if(flagLabel != null){
            flagLabel.setText("Flag: "+ remainingFlagsCount);
        }
    }

    public void updateTimeDisplay(double seconds){
        if( timeLabel != null){
            timeLabel.setText(String.format("Time: %.2f", seconds/ 1000.0));
        }
    }

    private void setResetButtonGUI(JButton b){
        URL smileUrl = StatusPanel.class.getResource("/images/smile.png");
     if (smileUrl != null) {
         smileIcon = new ImageIcon(smileUrl);
     } else {
         System.err.println("smile.png를 찾을 수 없습니다.");
     }
        URL pressedSmileUrl = StatusPanel.class.getResource("/images/pressedSmile.png");
     if (pressedSmileUrl != null) {
            pressedSmileIcon = new ImageIcon(pressedSmileUrl);
     } else {
            System.err.println("pressed_smile.png를 찾을 수 없습니다.");
     }


     if(smileIcon != null && pressedSmileIcon != null){
         b.setIcon(smileIcon);
         b.addMouseListener(new MouseAdapter() {
             private boolean mousePressedOnButton = false;
             @Override
             public void mousePressed(MouseEvent e) {
                 if (b.isEnabled() && pressedSmileIcon != null) {
                     b.setIcon(pressedSmileIcon); // 작은 아이콘으로 직접 교체
                     mousePressedOnButton = true;
                 }
             }
             @Override
             public void mouseReleased(MouseEvent e) {
                 if (mousePressedOnButton) {
                     if (smileIcon != null) b.setIcon(smileIcon);
                     mousePressedOnButton = false;
                 }
             }
         });

         b.setHorizontalAlignment(SwingConstants.CENTER);
         b.setVerticalAlignment(SwingConstants.CENTER);

         b.setMargin(new Insets(0,0,0,0));
         b.setBorderPainted(false);
         b.setContentAreaFilled(false);
         b.setFocusPainted(false);
     }
        if (smileIcon != null) {
            b.setPreferredSize(new Dimension(smileIcon.getIconWidth(), smileIcon.getIconHeight()));
        }

    }


}
