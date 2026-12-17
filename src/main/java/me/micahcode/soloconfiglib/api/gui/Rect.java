package me.micahcode.soloconfiglib.api.gui;

public record Rect(int x, int y, int width, int height) {
    public static final Rect EMPTY = new Rect(0, 0, 0, 0);

    public int right() {
        return x + width;
    }

    public int bottom() {
        return y + height;
    }

    public int centerX() {
        return x + width / 2;
    }

    public int centerY() {
        return y + height / 2;
    }

    public boolean contains(double px, double py) {
        return px >= x && px < right() && py >= y && py < bottom();
    }

    public boolean isEmpty() {
        return width <= 0 || height <= 0;
    }

    public Rect inset(int amount) {
        return new Rect(x + amount, y + amount, width - 2 * amount, height - 2 * amount);
    }

    public Rect grow(int amount) {
        return inset(-amount);
    }

    public Rect withX(int newX) {
        return new Rect(newX, y, width, height);
    }

    public Rect withY(int newY) {
        return new Rect(x, newY, width, height);
    }

    public Rect withWidth(int newWidth) {
        return new Rect(x, y, newWidth, height);
    }

    public Rect withHeight(int newHeight) {
        return new Rect(x, y, width, newHeight);
    }

    public Rect offset(int dx, int dy) {
        return new Rect(x + dx, y + dy, width, height);
    }
}
