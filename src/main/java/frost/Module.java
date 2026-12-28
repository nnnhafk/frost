package frost;

public enum Module {
    FULLBRIGHT("Fullbright", 0, "Светло в темноте."),
    ZOOM("Zoom (C)", 0, "Приближение, пока держишь C.", "x2", "x4", "x8"),
    NIGHT("Time Changer", 0, "Время суток только у тебя.", "Ночь", "День", "Закат", "Рассвет"),
    HIT_SOUND("Hit Sound", 0, "Звук при ударе.", "Опыт", "Звон", "Стрела"),
    HIT_BUBBLE("Hit Bubble", 0, "Растущая сфера при ударе.", "Сфера", "Двойная"),
    HIT_WAVE("Hit Wave", 0, "Волна под целью при ударе.", "Одна", "Три"),
    SHAPES("World Shapes", 0, "Фигуры парят вокруг тебя.", "Кристаллы", "Кубики"),
    TARGET_ESP("Target ESP", 0, "Метка на цели. Сквозь стены не видно.", "Уголки", "Кольцо", "Орбита", "Рамка"),
    WATERMARK("Watermark", 1, "Плашка с пингом и FPS.", "Полная", "Только FPS"),
    ARMOR("Armor HUD", 1, "Броня и её прочность.", "Справа", "Снизу"),
    EFFECTS("Effects HUD", 1, "Действующие эффекты."),
    SATURATION("Saturation HUD", 1, "Голод и сытость."),
    COOLDOWNS("Cooldowns HUD", 1, "Перезарядка предметов."),
    TARGET_HUD("Target HUD", 1, "Имя и здоровье цели.", "Полоса", "Цифры"),
    HOTKEYS("Hotkeys", 1, "Клавиши мода."),
    CROSSHAIR("Crosshair", 1, "Свой прицел.", "Крест", "Точка", "Круг", "Т-образный"),
    CHINA_HAT("China Hat", 2, "Шляпа. Видно через F5.", "Конус", "Широкая", "Высокая"),
    JUMP_CIRCLES("Jump Circles", 2, "Круг при прыжке.", "Кольцо", "Двойное", "Диск"),
    NIMBUS("Nimbus", 2, "Нимб. Видно через F5.", "Тонкий", "Толстый", "Двойной"),
    PHRASES("Quick Phrases", 3, "G пишет gg, H пишет Привет."),
    FPS_BOOST("FPS Boost", 3, "Меньше дальность, без теней.");

    public final String title, info;
    public final int tab;
    public final String[] styles;
    public boolean on;
    public int style;
    float anim;

    Module(String title, int tab, String info, String... styles) {
        this.title = title;
        this.tab = tab;
        this.info = info;
        this.styles = styles;
    }
}
