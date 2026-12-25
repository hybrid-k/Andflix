package com.termux.x11;

public class LorieView extends android.view.View {
    public LorieView(android.content.Context context) { super(context); }
    public boolean sendKeyEvent(int scanCode, int keyCode, boolean down) { return false; }
    public void sendMouseEvent(float x, float y, int button, boolean down, boolean relative) { }
    public void setKeyboardVisible(boolean visible) { }
}
