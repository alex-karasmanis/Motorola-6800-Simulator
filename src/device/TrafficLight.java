package device;

public class TrafficLight implements Device {
    private int state = 0b000;
    DisplayListener listener;

    //Val will be 3 bits, LSB = Red, bit 2 = yellow, GSB = green

    @Override
    public int read(int addr) {
        return state;
    }

    @Override
    public void write(int addr, int value) {
        state = value & 0b111;
        if (listener != null){
            listener.displayUpdated();
        }
    }

    public void reset(){
        state = 0b000;
        if (listener != null){
            listener.displayUpdated();
        }
    }

    public int getState(){
        return state;
    }


    public void setListener(DisplayListener listener) {
        this.listener = listener;
    }
}
