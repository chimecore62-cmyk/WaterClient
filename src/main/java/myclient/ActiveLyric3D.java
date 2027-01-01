package myclient;

/** Одна парящая строка. Объекты переиспользуются. */
final class ActiveLyric3D {
    String text = "";
    double x, y, z;
    float halfWidth;
    long born;
    boolean alive;

    void spawn(String text, float width, double x, double y, double z, long now) {
        this.text = text;
        this.halfWidth = width / 2f;
        this.x = x;
        this.y = y;
        this.z = z;
        this.born = now;
        this.alive = true;
    }
}
