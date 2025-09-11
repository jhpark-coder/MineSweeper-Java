import javax.swing.Timer;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

/*
기본적으로 시간을 전담하는 클래스
 */
public class GameTimer {

    private Timer timer;
    private double miliseconds;
    private StatusPanel statusPanel;
    private boolean isRunning;

    public GameTimer(){
        this.miliseconds = 0;
        this.isRunning = false;

        this.timer = new Timer(10, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                miliseconds+=10;
                if(statusPanel != null){
                    statusPanel.updateTimeDisplay(miliseconds);
                }
            }
        });
    }

    public void startTimer(){
        if (!isRunning){
            timer.start();
            isRunning = true;
        }
    }

    public void stopTimer(){
        if (isRunning){
            timer.stop();
            isRunning = false;
        }
    }

    public void resetAndStart(StatusPanel statusPanel){
        stopTimer();
        miliseconds = 0;
        this.statusPanel = statusPanel;
        if(this.statusPanel != null){
            this.statusPanel.updateTimeDisplay(miliseconds);
        }
        startTimer();
    }

    public double getMiliSeconds() {
        return miliseconds;
    }

    public boolean isRunning() {
        return isRunning;
    }
}
